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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import org.apache.tuweni.bytes.Bytes;
import org.apache.tuweni.bytes.Bytes32;
import org.apache.tuweni.bytes.MutableBytes;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import tech.pegasys.teku.infrastructure.unsigned.UInt64;

/** Checks the VRF tree and verifier against the spec's values in {@code vrf_kat.json}. */
class VrfTreeTest {

  // A tree this small derives at once. Its leaves and the nodes over them are the full tree's
  private static final long SLOTS = 64;

  private static JsonNode kat;
  private static Bytes32 seed;
  private static VrfTree tree;

  @BeforeAll
  static void loadKnownAnswers() throws Exception {
    try (InputStream in = VrfTreeTest.class.getResourceAsStream("vrf_kat.json")) {
      kat = new ObjectMapper().readTree(in);
    }
    seed = Bytes32.fromHexString(kat.get("derived").get("seed").asText());
    tree = VrfTree.derive(seed, 0, SLOTS);
  }

  @AfterAll
  static void closeTree() {
    tree.close();
  }

  @Test
  void shouldVerifyTheSpecHelpersProof() {
    final JsonNode helper = kat.get("helper_tree");
    final Bytes32 root = Bytes32.fromHexString(helper.get("root").asText());
    final UInt64 slot = UInt64.valueOf(helper.get("slot").asLong());
    final List<Bytes32> proof = bytes32List(helper.get("proof"));

    assertThat(proof).hasSize(Vrf.PROOF_LENGTH);
    assertThat(Vrf.verify(root, slot, proof)).isTrue();
    assertThat(Vrf.verify(root, slot.plus(1), proof)).isFalse();
    assertThat(Vrf.verify(flipBit(root), slot, proof)).isFalse();
    for (int i = 0; i < proof.size(); i++) {
      final List<Bytes32> tampered = new ArrayList<>(proof);
      tampered.set(i, flipBit(proof.get(i)));
      assertThat(Vrf.verify(root, slot, tampered)).isFalse();
    }
  }

  @Test
  void secretAndLowestSiblingsAreTheOnesTheSpecDerives() {
    // A slot near each end of the full tree, the last one being its last slot
    final JsonNode slots = kat.get("derived").get("slots");
    assertThat(slots.get(slots.size() - 1).get("slot").asLong())
        .isEqualTo((1L << Vrf.TREE_DEPTH) - 1);

    for (final JsonNode derived : slots) {
      final UInt64 slot = UInt64.valueOf(derived.get("slot").asLong());
      final List<Bytes32> siblings = bytes32List(derived.get("siblings"));
      // The siblings that cover only slots of a small tree around the slot
      assertThat(1L << siblings.size()).isEqualTo(SLOTS);
      final long firstSlot = slot.longValue() - slot.longValue() % SLOTS;

      try (VrfTree around = VrfTree.derive(seed, firstSlot, firstSlot + SLOTS)) {
        final List<Bytes32> proof = around.computeProof(slot);

        assertThat(proof).hasSize(Vrf.PROOF_LENGTH);
        assertThat(proof.getFirst())
            .isEqualTo(Bytes32.fromHexString(derived.get("secret").asText()));
        assertThat(proof.subList(1, 1 + siblings.size())).isEqualTo(siblings);
        assertThat(Vrf.verify(around.getRoot(), slot, proof)).isTrue();
      }
    }
  }

  @Test
  void proofOpensOnlyItsSlotUnderTheRoot() {
    for (final long slot : new long[] {0, 5, SLOTS - 1}) {
      final List<Bytes32> proof = tree.computeProof(UInt64.valueOf(slot));
      assertThat(Vrf.verify(tree.getRoot(), UInt64.valueOf(slot), proof)).isTrue();
      assertThat(Vrf.verify(tree.getRoot(), UInt64.valueOf(slot ^ 1), proof)).isFalse();
    }
  }

  @Test
  void verifyRejectsAProofOfAnotherLengthOrASlotBeyondTheTree() {
    final List<Bytes32> proof = tree.computeProof(UInt64.valueOf(5));

    assertThat(Vrf.verify(tree.getRoot(), UInt64.valueOf(5), proof.subList(0, proof.size() - 1)))
        .isFalse();
    assertThat(Vrf.verify(tree.getRoot(), UInt64.valueOf(5), List.of())).isFalse();
    assertThat(Vrf.verify(tree.getRoot(), UInt64.valueOf(5 + (1L << Vrf.TREE_DEPTH)), proof))
        .isFalse();
    assertThat(Vrf.verify(tree.getRoot(), UInt64.MAX_VALUE, proof)).isFalse();
  }

  @Test
  void treeHasNoProofForASlotWithoutALeaf() {
    assertThatThrownBy(() -> tree.computeProof(UInt64.valueOf(SLOTS)))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> tree.computeProof(UInt64.MAX_VALUE))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void treeLoadedFromItsCacheGivesTheSameProofs() {
    final Bytes cache = tree.cacheToBytes();

    try (VrfTree loaded = VrfTree.fromCache(seed, tree.getRoot(), cache).orElseThrow()) {
      assertThat(loaded.getRoot()).isEqualTo(tree.getRoot());
      assertThat(loaded.computeProof(UInt64.valueOf(5)))
          .isEqualTo(tree.computeProof(UInt64.valueOf(5)));
      assertThat(loaded.cacheToBytes()).isEqualTo(cache);
    }
  }

  @Test
  void cacheOnlyLoadsForItsSeedAndRoot() {
    final Bytes cache = tree.cacheToBytes();

    assertThat(VrfTree.fromCache(flipBit(seed), tree.getRoot(), cache)).isEmpty();
    assertThat(VrfTree.fromCache(seed, flipBit(tree.getRoot()), cache)).isEmpty();
    assertThat(VrfTree.fromCache(seed, tree.getRoot(), flipLastBit(cache))).isEmpty();
    assertThat(VrfTree.fromCache(seed, tree.getRoot(), cache.slice(0, cache.size() - 1))).isEmpty();
    assertThat(VrfTree.fromCache(seed, tree.getRoot(), Bytes.EMPTY)).isEmpty();
  }

  @Test
  void rootDependsOnTheSlotsWithALeaf() {
    // Why a validator's tree must cover every slot: fewer leaves give another root
    try (VrfTree smaller = VrfTree.derive(seed, 0, SLOTS / 2)) {
      assertThat(smaller.getRoot()).isNotEqualTo(tree.getRoot());
      assertThat(smaller.computeProof(UInt64.valueOf(5)).getFirst())
          .isEqualTo(tree.computeProof(UInt64.valueOf(5)).getFirst());
    }
  }

  private static List<Bytes32> bytes32List(final JsonNode array) {
    final List<Bytes32> values = new ArrayList<>();
    array.forEach(value -> values.add(Bytes32.fromHexString(value.asText())));
    return values;
  }

  private static Bytes32 flipBit(final Bytes32 bytes) {
    return Bytes32.wrap(flipLastBit(bytes));
  }

  private static Bytes flipLastBit(final Bytes bytes) {
    final MutableBytes flipped = bytes.mutableCopy();
    final int last = bytes.size() - 1;
    flipped.set(last, (byte) (flipped.get(last) ^ 1));
    return flipped;
  }
}
