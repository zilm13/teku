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
import org.apache.tuweni.bytes.Bytes;
import org.apache.tuweni.bytes.Bytes32;
import org.ethereum.leanpq.LeanPq;
import org.ethereum.leanpq.LeanPqException;
import tech.pegasys.teku.infrastructure.unsigned.UInt64;

/** The spec's VRF proofs, checked by leanVM through the lean-pq bindings. */
public final class Vrf {

  // The spec's VRF_TREE_DEPTH: a tree has a leaf for each of 2^31 slots
  public static final int TREE_DEPTH = 31;

  // A proof is the slot's secret, then the sibling at each level
  public static final int PROOF_LENGTH = TREE_DEPTH + 1;

  private Vrf() {}

  /**
   * The check of the spec's is_valid_vrf_proof: whether {@code proof} reveals the secret that the
   * leaf for {@code slot} commits to in the tree under {@code root}.
   */
  public static boolean verify(final Bytes32 root, final UInt64 slot, final List<Bytes32> proof) {
    try {
      return LeanPq.vrfVerify(
          root.toArrayUnsafe(),
          slot.longValue(),
          Bytes.wrap(proof.toArray(Bytes[]::new)).toArrayUnsafe());
    } catch (final LeanPqException e) {
      return false;
    }
  }
}
