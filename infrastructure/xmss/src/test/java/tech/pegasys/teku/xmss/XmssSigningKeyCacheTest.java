/*
 * Copyright (c) 2026 Consensys Incorporated. All rights reserved.
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except in compliance with
 * the License. You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the License is distributed on
 * an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the
 * specific language governing permissions and limitations under the License.
 */

package tech.pegasys.teku.xmss;

import static org.assertj.core.api.Assertions.assertThat;
import static tech.pegasys.teku.xmss.XmssSigningKey.CACHE_BOTTOM_TREE_SIZE;
import static tech.pegasys.teku.xmss.XmssSigningKey.CACHE_TOP_TREE_SIZE;
import static tech.pegasys.teku.xmss.XmssSigningKey.MAX_CACHED_BOTTOM_TREES;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.apache.tuweni.bytes.Bytes;
import org.apache.tuweni.bytes.Bytes32;
import org.apache.tuweni.bytes.MutableBytes;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import tech.pegasys.teku.infrastructure.unsigned.UInt64;

class XmssSigningKeyCacheTest {

  private static final XmssSecretKey SECRET_KEY =
      XmssSecretKey.fromBytes(Bytes32.fromHexString("0x" + "07".repeat(32)));
  private static final UInt64 LEAF_IN_TREE_0 = UInt64.valueOf(40_000);
  private static final UInt64 LEAF_IN_TREE_3 = XmssSigningKey.firstLeafOfBottomTree(3).plus(5);
  private static final Bytes32 MESSAGE = Bytes32.fromHexString("0x" + "ab".repeat(32));

  // Built once: building a key and a bottom tree takes about a second each
  private static XmssSigningKey builtKey;
  private static XmssPublicKey publicKey;
  private static Bytes cache;

  @BeforeAll
  static void buildKey() {
    builtKey = Xmss.loadSigningKey(SECRET_KEY);
    publicKey = builtKey.getPublicKey();
    builtKey.prepare(LEAF_IN_TREE_0);
    cache = builtKey.cacheToBytes();
  }

  @AfterAll
  static void closeKey() {
    builtKey.close();
  }

  @Test
  void cacheHoldsTheTopTreeAndTheBottomTreesUsed() {
    assertThat(cache.size()).isEqualTo(CACHE_TOP_TREE_SIZE + CACHE_BOTTOM_TREE_SIZE);
    assertThat(XmssSigningKey.cachedBottomTrees(cache)).contains(List.of(0));
  }

  @Test
  void keyLoadedFromItsCacheSignsAsTheBuiltKey() {
    try (XmssSigningKey loaded = loadFrom(cache)) {
      assertThat(loaded.getPublicKey()).isEqualTo(publicKey);
      final XmssSignature signature = loaded.sign(LEAF_IN_TREE_0, MESSAGE);
      assertThat(signature).isEqualTo(builtKey.sign(LEAF_IN_TREE_0, MESSAGE));
      assertThat(Xmss.verify(publicKey, LEAF_IN_TREE_0, MESSAGE, signature)).isTrue();
      assertThat(loaded.cacheToBytes()).isEqualTo(cache);
    }
  }

  @Test
  void cacheOnlyLoadsForItsPublicKeyAndSeed() {
    final XmssPublicKey otherPublicKey = XmssPublicKey.fromBytes(flipBit(publicKey.toBytes(), 0));
    assertThat(Xmss.loadSigningKey(SECRET_KEY, otherPublicKey, cache)).isEmpty();
    final XmssSecretKey otherSecretKey =
        XmssSecretKey.fromBytes(Bytes32.fromHexString("0x" + "08".repeat(32)));
    assertThat(Xmss.loadSigningKey(otherSecretKey, publicKey, cache)).isEmpty();
  }

  @Test
  void tamperedCachesDoNotLoad() {
    // In the top tree, in the bottom tree's signature by the top tree, and in the bottom tree
    for (final int offset : new int[] {0, CACHE_TOP_TREE_SIZE + 4, cache.size() - 1}) {
      final Bytes tampered = flipBit(cache, offset);
      // Still well formed, so it is the check against the public key that refuses it
      assertThat(XmssSigningKey.cachedBottomTrees(tampered)).contains(List.of(0));
      assertThat(Xmss.loadSigningKey(SECRET_KEY, publicKey, tampered)).isEmpty();
    }
  }

  @Test
  void malformedCachesDoNotLoad() {
    final Bytes topTree = cache.slice(0, CACHE_TOP_TREE_SIZE);
    final Bytes bottomTree = cache.slice(CACHE_TOP_TREE_SIZE);
    final List<Bytes> malformed =
        List.of(
            cache.slice(0, 100),
            Bytes.concatenate(cache, Bytes.of(0)),
            // A bottom tree index out of range
            Bytes.concatenate(topTree, Bytes.fromHexString("0x00000100"), bottomTree.slice(4)),
            // The same bottom tree twice
            Bytes.concatenate(cache, bottomTree),
            // More bottom trees than a key holds
            Bytes.concatenate(
                topTree,
                Bytes.concatenate(Collections.nCopies(MAX_CACHED_BOTTOM_TREES + 1, bottomTree))));
    for (final Bytes bytes : malformed) {
      assertThat(XmssSigningKey.cachedBottomTrees(bytes)).isEmpty();
      assertThat(Xmss.loadSigningKey(SECRET_KEY, publicKey, bytes)).isEmpty();
    }
  }

  @Test
  void reportsEachNewBottomTreeOnce() {
    try (XmssSigningKey loaded = loadFrom(cache)) {
      final AtomicInteger built = new AtomicInteger();
      loaded.onBottomTreeBuilt(built::incrementAndGet);

      // Tree 0 came with the cache
      assertThat(loaded.prepare(LEAF_IN_TREE_0)).isFalse();
      loaded.sign(LEAF_IN_TREE_0, MESSAGE);
      assertThat(built).hasValue(0);

      assertThat(loaded.prepare(LEAF_IN_TREE_3)).isTrue();
      assertThat(loaded.prepare(LEAF_IN_TREE_3.plus(1))).isFalse();
      loaded.sign(LEAF_IN_TREE_3, MESSAGE);
      assertThat(built).hasValue(1);
      assertThat(XmssSigningKey.cachedBottomTrees(loaded.cacheToBytes())).contains(List.of(0, 3));
    }
  }

  @Test
  void signingInANewBottomTreeReportsIt() {
    try (XmssSigningKey loaded = loadFrom(cache.slice(0, CACHE_TOP_TREE_SIZE))) {
      final AtomicInteger built = new AtomicInteger();
      loaded.onBottomTreeBuilt(built::incrementAndGet);

      final XmssSignature signature = loaded.sign(LEAF_IN_TREE_0, MESSAGE);

      assertThat(built).hasValue(1);
      assertThat(signature).isEqualTo(builtKey.sign(LEAF_IN_TREE_0, MESSAGE));
      assertThat(loaded.cacheToBytes()).isEqualTo(cache);
    }
  }

  @Test
  void cacheKeepsOnlyTheLastBottomTreesUsed() {
    try (XmssSigningKey loaded = loadFrom(cache)) {
      // Tree 0 came with the cache; four more push it out
      for (long bottomTree = 1; bottomTree <= MAX_CACHED_BOTTOM_TREES; bottomTree++) {
        loaded.prepare(XmssSigningKey.firstLeafOfBottomTree(bottomTree));
      }
      final Bytes trees = loaded.cacheToBytes();
      assertThat(trees.size()).isEqualTo(XmssSigningKey.MAX_CACHE_SIZE);
      assertThat(XmssSigningKey.cachedBottomTrees(trees)).contains(List.of(1, 2, 3, 4));
      try (XmssSigningKey reloaded = loadFrom(trees)) {
        assertThat(reloaded.getPublicKey()).isEqualTo(publicKey);
      }
    }
  }

  private static XmssSigningKey loadFrom(final Bytes trees) {
    return Xmss.loadSigningKey(SECRET_KEY, publicKey, trees).orElseThrow();
  }

  private static Bytes flipBit(final Bytes bytes, final int offset) {
    final MutableBytes flipped = bytes.mutableCopy();
    flipped.set(offset, (byte) (flipped.get(offset) ^ 1));
    return flipped;
  }
}
