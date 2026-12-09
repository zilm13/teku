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

package tech.pegasys.teku.spec.config;

import java.util.Optional;

public interface SpecConfigPqdc extends SpecConfigHeze, NetworkingSpecConfigPqdc {

  static SpecConfigPqdc required(final SpecConfig specConfig) {
    return specConfig
        .toVersionPqdc()
        .orElseThrow(
            () ->
                new IllegalArgumentException(
                    "Expected Pqdc spec config but got: " + specConfig.getClass().getSimpleName()));
  }

  int getPtcSizePq();

  int getMaxStarkProofSize();

  int getMaxAttestationsPq();

  int getMaxValidatorPreregistrationRequestsPerPayload();

  int getMaxBuilderPreregistrationRequestsPerPayload();

  int getPreregistrationsLimit();

  int getPreregistrationExpiryEpochs();

  int getMaxVoluntaryExitRequestsPerPayload();

  int getMaxValidatorPqRegistrationRequestsPerPayload();

  int getMaxBuilderPqRegistrationRequestsPerPayload();

  int getAggregatorDelayBps();

  int getPendingFinalityWindow();

  int getDeepFgSourceSlots();

  int getSlotsPerRound();

  int getAttestationCommitteesPerRound();

  int getMaxValidatorsPerAggregate();

  int getHeadVoteCommitteeSize();

  int getHeadVoteSeatsPerDynasty();

  int getHeadVoteFastLockThreshold();

  int getHeadVoteUnlockThreshold();

  int getHeadVotePaymentTarget();

  int getRoundRewardFactor();

  int getMinRoundsToInactivityLeak();

  int getEjectionInactivityScore();

  int getMaxHeadVotes();

  // TIMEOUT_DELAY_SLOTS
  default int getTimeoutDelaySlots() {
    return getSlotsPerRound();
  }

  // AC_SNAPSHOT_CYCLE_LENGTH
  default int getAcSnapshotCycleLength() {
    return getHeadVoteCommitteeSize() / getHeadVoteSeatsPerDynasty();
  }

  int getHeadVoteDueBps();

  int getSupportCutoffBps();

  int getViewFreezeBps();

  int getHeadVoteAggregationCutoffBps();

  int getHeadVoteAggregateDueBps();

  int getAggregationCutoffBpsEip8453();

  int getAggregateDueBpsEip8453();

  int getFgAttesterPenaltyWeight();

  int getFgProposerPenaltyWeight();

  // Limit of HeadVoteCredentials, also the most a block carries
  default int getMaxHeadVoteCredentials() {
    return 2 * getHeadVoteCommitteeSize();
  }

  // The most head vote declarations in a block
  default int getMaxHeadVoteDeclarations() {
    return 4 * getHeadVoteCommitteeSize();
  }

  @Override
  default Optional<SpecConfigPqdc> toVersionPqdc() {
    return Optional.of(this);
  }
}
