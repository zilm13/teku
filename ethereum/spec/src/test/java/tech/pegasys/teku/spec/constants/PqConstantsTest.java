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

package tech.pegasys.teku.spec.constants;

import static org.assertj.core.api.Assertions.assertThat;
import static tech.pegasys.teku.spec.constants.ParticipationFlags.TIMELY_HEAD_FLAG_INDEX;
import static tech.pegasys.teku.spec.constants.ParticipationFlags.TIMELY_SOURCE_FLAG_INDEX;
import static tech.pegasys.teku.spec.constants.ParticipationFlags.TIMELY_TARGET_FLAG_INDEX;

import org.apache.tuweni.bytes.Bytes;
import org.junit.jupiter.api.Test;
import tech.pegasys.teku.bls.BLSConstants;
import tech.pegasys.teku.infrastructure.bytes.Bytes4;
import tech.pegasys.teku.infrastructure.unsigned.UInt64;

// Values of consensus-specs pq-orbit, specs/_features/pq/beacon-chain.md and validator.md
class PqConstantsTest {

  @Test
  void beaconChainConstantsAreTheSpecs() {
    assertThat(PqConstants.XMSS_SIGNATURE_SIZE).isEqualTo(1894);
    assertThat(Domain.ORBIT).isEqualTo(Bytes4.fromHexString("0x12000000"));
    assertThat(PqConstants.VRF_TREE_DEPTH).isEqualTo(32);
    assertThat(PqConstants.VRF_LEAF_DOMAIN).isEqualTo(Bytes.fromHexString("0x5652465f4c454146"));
    assertThat(PqConstants.XMSS_DEPOSIT_PREFIX).isEqualTo(Bytes.wrap(new byte[12]));
    assertThat(PqConstants.LEGACY_XMSS_PUBKEY_DOMAIN).isEqualTo(Bytes.fromHexString("0x00"));
    assertThat(PqConstants.LEGACY_VRF_ROOT_DOMAIN).isEqualTo(Bytes.fromHexString("0x01"));
  }

  @Test
  void validatorConstantsAreTheSpecs() {
    assertThat(PqConstants.VRF_SECRET_DOMAIN)
        .isEqualTo(Bytes.fromHexString("0x5652465f534543524554"));
    assertThat(PqConstants.VRF_SECRET_BATCH_SIZE).isEqualTo(1024);
    assertThat(PqConstants.XMSS_KEY_LEAVES).isEqualTo(UInt64.valueOf(4_294_967_296L));
  }

  @Test
  void keysAndVrfNodesAreBytes36() {
    assertThat(PqConstants.XMSS_PUBKEY_SIZE).isEqualTo(36);
    assertThat(PqConstants.VRF_NODE_SIZE).isEqualTo(36);
  }

  @Test
  void depositPrefixAndKeyFillTheDepositPubkeyField() {
    assertThat(PqConstants.XMSS_DEPOSIT_PREFIX.size() + PqConstants.XMSS_PUBKEY_SIZE)
        .isEqualTo(BLSConstants.BLS_PUBKEY_SIZE);
  }

  @Test
  void weightsAreTheSpecs() {
    assertThat(PqConstants.TIMELY_SOURCE_WEIGHT).isEqualTo(UInt64.valueOf(15));
    assertThat(PqConstants.TIMELY_TARGET_WEIGHT).isEqualTo(UInt64.valueOf(26));
    assertThat(PqConstants.TIMELY_HEAD_WEIGHT).isEqualTo(UInt64.valueOf(15));
    assertThat(PqConstants.SYNC_REWARD_WEIGHT).isEqualTo(UInt64.ZERO);
    assertThat(PqConstants.PROPOSER_WEIGHT).isEqualTo(UInt64.valueOf(8));
    assertThat(IncentivizationWeights.WEIGHT_DENOMINATOR).isEqualTo(UInt64.valueOf(64));
  }

  @Test
  void participationFlagWeightsAreIndexedByFlag() {
    assertThat(PqConstants.PARTICIPATION_FLAG_WEIGHTS.get(TIMELY_SOURCE_FLAG_INDEX))
        .isEqualTo(PqConstants.TIMELY_SOURCE_WEIGHT);
    assertThat(PqConstants.PARTICIPATION_FLAG_WEIGHTS.get(TIMELY_TARGET_FLAG_INDEX))
        .isEqualTo(PqConstants.TIMELY_TARGET_WEIGHT);
    assertThat(PqConstants.PARTICIPATION_FLAG_WEIGHTS.get(TIMELY_HEAD_FLAG_INDEX))
        .isEqualTo(PqConstants.TIMELY_HEAD_WEIGHT);
    assertThat(PqConstants.PARTICIPATION_FLAG_WEIGHTS).hasSize(3);
  }

  @Test
  void weightsSumToTheDenominator() {
    assertThat(
            PqConstants.TIMELY_SOURCE_WEIGHT
                .plus(PqConstants.TIMELY_TARGET_WEIGHT)
                .plus(PqConstants.TIMELY_HEAD_WEIGHT)
                .plus(PqConstants.SYNC_REWARD_WEIGHT)
                .plus(PqConstants.PROPOSER_WEIGHT))
        .isEqualTo(IncentivizationWeights.WEIGHT_DENOMINATOR);
  }

  @Test
  void proposerRewardDenominatorIsUnchanged() {
    // (WEIGHT_DENOMINATOR - PROPOSER_WEIGHT) * WEIGHT_DENOMINATOR // PROPOSER_WEIGHT
    final UInt64 denominator = IncentivizationWeights.WEIGHT_DENOMINATOR;
    assertThat(
            denominator
                .minus(PqConstants.PROPOSER_WEIGHT)
                .times(denominator)
                .dividedBy(PqConstants.PROPOSER_WEIGHT))
        .isEqualTo(UInt64.valueOf(448));
    assertThat(PqConstants.PROPOSER_WEIGHT).isEqualTo(IncentivizationWeights.PROPOSER_WEIGHT);
  }
}
