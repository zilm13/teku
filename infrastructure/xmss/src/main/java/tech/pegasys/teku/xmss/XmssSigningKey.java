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

import static com.google.common.base.Preconditions.checkArgument;

import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.apache.tuweni.bytes.Bytes;
import org.apache.tuweni.bytes.Bytes32;
import org.ethereum.leanpq.LeanPqException;
import tech.pegasys.teku.infrastructure.unsigned.UInt64;

/**
 * A leanXMSS key loaded into the native library, ready to sign. Loading builds the key's top tree,
 * and signing builds the bottom tree of its leaf unless the key still holds it. Both are slow, so
 * keep one open per key and close it when done.
 *
 * <p>The trees hold no secret. {@link #cacheToBytes()} saves the ones the key holds, and a key
 * loaded from them builds none.
 *
 * <p>It signs at whatever leaf it is given. Two different messages signed at one leaf let anyone
 * forge there, so the caller must record a leaf as used before publishing its signature.
 *
 * <p>Safe to share between threads: calls do not wait for each other.
 */
public final class XmssSigningKey implements AutoCloseable {

  // A key's 2^32 leaves are split into 2^16 bottom trees
  public static final long BOTTOM_TREE_LEAVES = 1L << 16;
  private static final long BOTTOM_TREES =
      (XmssConstants.MAX_LEAF_INDEX.longValue() + 1) / BOTTOM_TREE_LEAVES;

  // A cache is the top tree, then each bottom tree the key holds, led by its index
  public static final int CACHE_TOP_TREE_SIZE = 4096;
  public static final int CACHE_BOTTOM_TREE_SIZE = 5300;

  // How many bottom trees a key keeps, the ones used last. lean-pq's default is 8
  public static final int MAX_CACHED_BOTTOM_TREES = 4;

  public static final int MAX_CACHE_SIZE =
      CACHE_TOP_TREE_SIZE + MAX_CACHED_BOTTOM_TREES * CACHE_BOTTOM_TREE_SIZE;

  private final org.ethereum.leanpq.XmssSecretKey key;
  private final XmssPublicKey publicKey;
  // The bottom trees this key has built or loaded, so that a new one can be reported
  private final Set<Long> bottomTrees = ConcurrentHashMap.newKeySet();
  private volatile Runnable onBottomTreeBuilt = () -> {};

  XmssSigningKey(final XmssSecretKey secretKey) {
    this(org.ethereum.leanpq.XmssSecretKey.fromSeed(secretKey.toBytes().toArray()), List.of());
  }

  private XmssSigningKey(
      final org.ethereum.leanpq.XmssSecretKey key, final List<Integer> cachedBottomTrees) {
    this.key = key;
    key.setBottomTreeCacheSize(MAX_CACHED_BOTTOM_TREES);
    this.publicKey = XmssPublicKey.fromBytes(Bytes.wrap(key.publicKey()));
    cachedBottomTrees.forEach(bottomTree -> bottomTrees.add(bottomTree.longValue()));
  }

  // Empty if the cache is malformed, or isn't of this seed and public key
  static Optional<XmssSigningKey> fromCache(
      final XmssSecretKey secretKey, final XmssPublicKey publicKey, final Bytes cache) {
    final Optional<List<Integer>> cachedBottomTrees = cachedBottomTrees(cache);
    if (cachedBottomTrees.isEmpty()) {
      return Optional.empty();
    }
    try {
      return Optional.of(
          new XmssSigningKey(
              org.ethereum.leanpq.XmssSecretKey.fromCacheBytes(
                  secretKey.toBytes().toArray(),
                  publicKey.toBytes().toArray(),
                  cache.toArrayUnsafe()),
              cachedBottomTrees.get()));
    } catch (final LeanPqException e) {
      return Optional.empty();
    }
  }

  /** The bottom trees in a cache, sorted. Empty if the cache is not well formed. */
  public static Optional<List<Integer>> cachedBottomTrees(final Bytes cache) {
    if (cache.size() < CACHE_TOP_TREE_SIZE
        || cache.size() > MAX_CACHE_SIZE
        || (cache.size() - CACHE_TOP_TREE_SIZE) % CACHE_BOTTOM_TREE_SIZE != 0) {
      return Optional.empty();
    }
    final List<Integer> indices = new ArrayList<>();
    for (int offset = CACHE_TOP_TREE_SIZE;
        offset < cache.size();
        offset += CACHE_BOTTOM_TREE_SIZE) {
      final int index = cache.slice(offset, Integer.BYTES).toInt(ByteOrder.LITTLE_ENDIAN);
      if (Integer.toUnsignedLong(index) >= BOTTOM_TREES || indices.contains(index)) {
        return Optional.empty();
      }
      indices.add(index);
    }
    return Optional.of(indices.stream().sorted().toList());
  }

  public static long bottomTreeOf(final UInt64 leafIndex) {
    return leafIndex.longValue() / BOTTOM_TREE_LEAVES;
  }

  public static UInt64 firstLeafOfBottomTree(final long bottomTree) {
    return UInt64.valueOf(bottomTree * BOTTOM_TREE_LEAVES);
  }

  public XmssPublicKey getPublicKey() {
    return publicKey;
  }

  /** The top tree and the bottom trees the key holds, to load it from later. */
  public Bytes cacheToBytes() {
    return Bytes.wrap(key.cacheToBytes());
  }

  /**
   * Runs {@code listener}, on the signing thread, whenever {@link #sign} or {@link #prepare} leaves
   * the key with a bottom tree it had not built or loaded before: the moment to save the cache.
   */
  public void onBottomTreeBuilt(final Runnable listener) {
    this.onBottomTreeBuilt = listener;
  }

  /**
   * Builds the bottom tree of {@code leafIndex} now, so a later {@link #sign} in it is fast.
   *
   * @return whether this key had not built or loaded that tree before
   */
  public boolean prepare(final UInt64 leafIndex) {
    key.prepare(checkedLeafIndex(leafIndex));
    return recordBottomTree(leafIndex);
  }

  public XmssSignature sign(final UInt64 leafIndex, final Bytes32 message) {
    final long leaf = checkedLeafIndex(leafIndex);
    final XmssSignature signature =
        XmssSignature.fromBytes(Bytes.wrap(key.sign(message.toArray(), leaf)));
    recordBottomTree(leafIndex);
    return signature;
  }

  @Override
  public void close() {
    key.close();
  }

  private boolean recordBottomTree(final UInt64 leafIndex) {
    final boolean built = bottomTrees.add(bottomTreeOf(leafIndex));
    if (built) {
      onBottomTreeBuilt.run();
    }
    return built;
  }

  // A leaf index is a uint32
  private static long checkedLeafIndex(final UInt64 leafIndex) {
    checkArgument(
        leafIndex.isLessThanOrEqualTo(XmssConstants.MAX_LEAF_INDEX),
        "XMSS leaf index %s is above %s",
        leafIndex,
        XmssConstants.MAX_LEAF_INDEX);
    return leafIndex.longValue();
  }
}
