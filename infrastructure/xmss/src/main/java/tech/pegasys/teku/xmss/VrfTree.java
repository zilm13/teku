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

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import org.apache.tuweni.bytes.Bytes;
import org.apache.tuweni.bytes.Bytes32;
import org.ethereum.leanpq.LeanPqException;
import org.ethereum.leanpq.VrfKey;
import tech.pegasys.teku.infrastructure.unsigned.UInt64;

/**
 * A validator's VRF tree, which the spec derives from a secret seed: a Merkle tree with a leaf for
 * each slot, committing to the seed's secret for that slot. Its root is the validator's VRF root,
 * and its proof for a slot is the validator's RANDAO reveal there.
 *
 * <p>Deriving a tree hashes every slot on one thread, which takes many minutes. Its cache holds no
 * secret and loads in milliseconds. Close the tree when done.
 */
public final class VrfTree implements AutoCloseable {

  private static final long SLOTS = 1L << Vrf.TREE_DEPTH;

  private final VrfKey key;
  private final Bytes32 root;

  private VrfTree(final VrfKey key) {
    this.key = key;
    this.root = Bytes32.wrap(key.root());
  }

  /**
   * The tree of the spec's compute_vrf_root. Anyone who learns {@code seed} can make its proofs.
   */
  public static VrfTree derive(final Bytes32 seed) {
    return derive(seed, 0, SLOTS);
  }

  // A tree with leaves for some of the slots only. Its root is not compute_vrf_root's
  static VrfTree derive(final Bytes32 seed, final long firstSlot, final long endSlot) {
    return new VrfTree(VrfKey.fromSeed(seed.toArray(), firstSlot, endSlot));
  }

  /**
   * Loads a tree from its cache ({@link #cacheToBytes()}), hashing no slot. Empty unless the cache
   * is of this seed and leads to {@code root}.
   */
  public static Optional<VrfTree> fromCache(
      final Bytes32 seed, final Bytes32 root, final Bytes cache) {
    try {
      return Optional.of(
          new VrfTree(
              VrfKey.fromCacheBytes(seed.toArray(), root.toArray(), cache.toArrayUnsafe())));
    } catch (final LeanPqException e) {
      return Optional.empty();
    }
  }

  public Bytes32 getRoot() {
    return root;
  }

  /** The spec's compute_vrf_proof: the secret for {@code slot}, then its leaf's Merkle branch. */
  public List<Bytes32> computeProof(final UInt64 slot) {
    final Bytes proof;
    try {
      proof = Bytes.wrap(key.proof(slot.longValue()));
    } catch (final LeanPqException e) {
      throw new IllegalArgumentException(
          "No VRF proof for slot " + slot + ": " + e.getMessage(), e);
    }
    return IntStream.range(0, Vrf.PROOF_LENGTH)
        .mapToObj(i -> Bytes32.wrap(proof.slice(i * Bytes32.SIZE, Bytes32.SIZE)))
        .toList();
  }

  /** The tree's cache, to load it from later. */
  public Bytes cacheToBytes() {
    return Bytes.wrap(key.cacheToBytes());
  }

  @Override
  public void close() {
    key.close();
  }
}
