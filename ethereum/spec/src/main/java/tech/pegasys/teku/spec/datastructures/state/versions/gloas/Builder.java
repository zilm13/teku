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

package tech.pegasys.teku.spec.datastructures.state.versions.gloas;

import tech.pegasys.teku.bls.BLSPublicKey;
import tech.pegasys.teku.ethereum.execution.types.Eth1Address;
import tech.pegasys.teku.infrastructure.ssz.SszContainer;
import tech.pegasys.teku.infrastructure.unsigned.UInt64;

/**
 * An execution payload (MEV) builder: an entry in the beacon state's builder registry ({@code
 * state.builders}), added in Gloas by EIP-7732 (enshrined proposer-builder separation). Builders
 * are staked parties, separate from validators, that bid to build a slot's execution payload. A
 * builder joins with a builder deposit request, pays the proposer its winning bids out of its
 * balance, and leaves with a builder exit request.
 *
 * <p>These are the MEV builders that, before Gloas, reach proposers only off-chain through
 * MEV-Boost relays and the Builder API. Gloas brings them into the protocol: their stake is in the
 * beacon state, and the proposer's block carries the winning bid.
 *
 * <p>This is the spec's {@code Builder} container, not a builder in the Java builder-pattern sense.
 *
 * <p>{@link BuilderGloas} is the Gloas and Heze entry, keyed by a BLS public key. PQ (EIP-8530)
 * keeps the same fields but keys the builder by a leanXMSS public key, so it has no BLS key.
 */
public interface Builder extends SszContainer {

  /**
   * The builder's BLS public key, which identifies it in the registry and signs its bids.
   *
   * @throws UnsupportedOperationException for a PQ builder, which has no BLS key
   */
  BLSPublicKey getPublicKey();

  /**
   * The builder's kind. Only a payload builder ({@code PAYLOAD_BUILDER_VERSION}, 0) may bid, and it
   * is the only kind a deposit creates.
   */
  int getVersion();

  /** The execution-layer address the builder's balance is withdrawn to. */
  Eth1Address getExecutionAddress();

  /** The builder's stake in Gwei, out of which its bids are paid. */
  UInt64 getBalance();

  /**
   * The epoch the builder joined the registry. The builder is active once this epoch is finalized.
   */
  UInt64 getDepositEpoch();

  /**
   * {@code FAR_FUTURE_EPOCH} while the builder is active. Once it exits, the epoch from which its
   * balance is withdrawn.
   */
  UInt64 getWithdrawableEpoch();

  Builder copyWithNewWithdrawableEpoch(UInt64 withdrawableEpoch);

  Builder copyWithNewBalance(UInt64 balance);
}
