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

import java.util.Objects;
import java.util.Optional;
import tech.pegasys.teku.spec.SpecMilestone;

public class SpecConfigPqdcImpl extends DelegatingSpecConfigHeze implements SpecConfigPqdc {

  private final int ptcSizePq;
  private final int maxStarkProofSize;
  private final int maxAttestationsPq;
  private final int maxValidatorPreregistrationRequestsPerPayload;
  private final int maxBuilderPreregistrationRequestsPerPayload;
  private final int preregistrationsLimit;
  private final int preregistrationExpiryEpochs;
  private final int maxVoluntaryExitRequestsPerPayload;
  private final int maxValidatorPqRegistrationRequestsPerPayload;
  private final int maxBuilderPqRegistrationRequestsPerPayload;
  private final int maxSignedExecutionPayloadBidSizePq;
  private final int aggregatorDelayBps;
  private final int attestationSubnetCountPq;
  private final int pendingFinalityWindow;
  private final int deepFgSourceSlots;
  private final int slotsPerRound;
  private final int attestationCommitteesPerRound;
  private final int maxValidatorsPerAggregate;
  private final int headVoteCommitteeSize;
  private final int headVoteSeatsPerDynasty;
  private final int headVoteFastLockThreshold;
  private final int headVoteUnlockThreshold;
  private final int headVotePaymentTarget;
  private final int roundRewardFactor;
  private final int minRoundsToInactivityLeak;
  private final int ejectionInactivityScore;
  private final int maxHeadVotes;
  private final int maxAttesterSlashingSizeEip8453;
  private final int maxSignedAggregateAndProofSizeEip8453;
  private final int maxSignedHeadVoteAggregateAndProofSize;
  private final int headVoteDueBps;
  private final int supportCutoffBps;
  private final int viewFreezeBps;
  private final int headVoteAggregationCutoffBps;
  private final int headVoteAggregateDueBps;
  private final int aggregationCutoffBpsEip8453;
  private final int aggregateDueBpsEip8453;
  private final int fgAttesterPenaltyWeight;
  private final int fgProposerPenaltyWeight;

  public SpecConfigPqdcImpl(
      final SpecConfigHeze specConfig,
      final int ptcSizePq,
      final int maxStarkProofSize,
      final int maxAttestationsPq,
      final int maxValidatorPreregistrationRequestsPerPayload,
      final int maxBuilderPreregistrationRequestsPerPayload,
      final int preregistrationsLimit,
      final int preregistrationExpiryEpochs,
      final int maxVoluntaryExitRequestsPerPayload,
      final int maxValidatorPqRegistrationRequestsPerPayload,
      final int maxBuilderPqRegistrationRequestsPerPayload,
      final int maxSignedExecutionPayloadBidSizePq,
      final int aggregatorDelayBps,
      final int attestationSubnetCountPq,
      final int pendingFinalityWindow,
      final int deepFgSourceSlots,
      final int slotsPerRound,
      final int attestationCommitteesPerRound,
      final int maxValidatorsPerAggregate,
      final int headVoteCommitteeSize,
      final int headVoteSeatsPerDynasty,
      final int headVoteFastLockThreshold,
      final int headVoteUnlockThreshold,
      final int headVotePaymentTarget,
      final int roundRewardFactor,
      final int minRoundsToInactivityLeak,
      final int ejectionInactivityScore,
      final int maxHeadVotes,
      final int maxAttesterSlashingSizeEip8453,
      final int maxSignedAggregateAndProofSizeEip8453,
      final int maxSignedHeadVoteAggregateAndProofSize,
      final int headVoteDueBps,
      final int supportCutoffBps,
      final int viewFreezeBps,
      final int headVoteAggregationCutoffBps,
      final int headVoteAggregateDueBps,
      final int aggregationCutoffBpsEip8453,
      final int aggregateDueBpsEip8453,
      final int fgAttesterPenaltyWeight,
      final int fgProposerPenaltyWeight) {
    super(specConfig);
    this.ptcSizePq = ptcSizePq;
    this.maxStarkProofSize = maxStarkProofSize;
    this.maxAttestationsPq = maxAttestationsPq;
    this.maxValidatorPreregistrationRequestsPerPayload =
        maxValidatorPreregistrationRequestsPerPayload;
    this.maxBuilderPreregistrationRequestsPerPayload = maxBuilderPreregistrationRequestsPerPayload;
    this.preregistrationsLimit = preregistrationsLimit;
    this.preregistrationExpiryEpochs = preregistrationExpiryEpochs;
    this.maxVoluntaryExitRequestsPerPayload = maxVoluntaryExitRequestsPerPayload;
    this.maxValidatorPqRegistrationRequestsPerPayload =
        maxValidatorPqRegistrationRequestsPerPayload;
    this.maxBuilderPqRegistrationRequestsPerPayload = maxBuilderPqRegistrationRequestsPerPayload;
    this.maxSignedExecutionPayloadBidSizePq = maxSignedExecutionPayloadBidSizePq;
    this.aggregatorDelayBps = aggregatorDelayBps;
    this.attestationSubnetCountPq = attestationSubnetCountPq;
    this.pendingFinalityWindow = pendingFinalityWindow;
    this.deepFgSourceSlots = deepFgSourceSlots;
    this.slotsPerRound = slotsPerRound;
    this.attestationCommitteesPerRound = attestationCommitteesPerRound;
    this.maxValidatorsPerAggregate = maxValidatorsPerAggregate;
    this.headVoteCommitteeSize = headVoteCommitteeSize;
    this.headVoteSeatsPerDynasty = headVoteSeatsPerDynasty;
    this.headVoteFastLockThreshold = headVoteFastLockThreshold;
    this.headVoteUnlockThreshold = headVoteUnlockThreshold;
    this.headVotePaymentTarget = headVotePaymentTarget;
    this.roundRewardFactor = roundRewardFactor;
    this.minRoundsToInactivityLeak = minRoundsToInactivityLeak;
    this.ejectionInactivityScore = ejectionInactivityScore;
    this.maxHeadVotes = maxHeadVotes;
    this.maxAttesterSlashingSizeEip8453 = maxAttesterSlashingSizeEip8453;
    this.maxSignedAggregateAndProofSizeEip8453 = maxSignedAggregateAndProofSizeEip8453;
    this.maxSignedHeadVoteAggregateAndProofSize = maxSignedHeadVoteAggregateAndProofSize;
    this.headVoteDueBps = headVoteDueBps;
    this.supportCutoffBps = supportCutoffBps;
    this.viewFreezeBps = viewFreezeBps;
    this.headVoteAggregationCutoffBps = headVoteAggregationCutoffBps;
    this.headVoteAggregateDueBps = headVoteAggregateDueBps;
    this.aggregationCutoffBpsEip8453 = aggregationCutoffBpsEip8453;
    this.aggregateDueBpsEip8453 = aggregateDueBpsEip8453;
    this.fgAttesterPenaltyWeight = fgAttesterPenaltyWeight;
    this.fgProposerPenaltyWeight = fgProposerPenaltyWeight;
  }

  @Override
  public SpecMilestone getMilestone() {
    return SpecMilestone.PQDC;
  }

  @Override
  public int getPtcSizePq() {
    return ptcSizePq;
  }

  @Override
  public int getMaxStarkProofSize() {
    return maxStarkProofSize;
  }

  @Override
  public int getMaxAttestationsPq() {
    return maxAttestationsPq;
  }

  @Override
  public int getMaxValidatorPreregistrationRequestsPerPayload() {
    return maxValidatorPreregistrationRequestsPerPayload;
  }

  @Override
  public int getMaxBuilderPreregistrationRequestsPerPayload() {
    return maxBuilderPreregistrationRequestsPerPayload;
  }

  @Override
  public int getPreregistrationsLimit() {
    return preregistrationsLimit;
  }

  @Override
  public int getPreregistrationExpiryEpochs() {
    return preregistrationExpiryEpochs;
  }

  @Override
  public int getMaxVoluntaryExitRequestsPerPayload() {
    return maxVoluntaryExitRequestsPerPayload;
  }

  @Override
  public int getMaxValidatorPqRegistrationRequestsPerPayload() {
    return maxValidatorPqRegistrationRequestsPerPayload;
  }

  @Override
  public int getMaxBuilderPqRegistrationRequestsPerPayload() {
    return maxBuilderPqRegistrationRequestsPerPayload;
  }

  @Override
  public int getMaxSignedExecutionPayloadBidSizePq() {
    return maxSignedExecutionPayloadBidSizePq;
  }

  @Override
  public int getAggregatorDelayBps() {
    return aggregatorDelayBps;
  }

  @Override
  public int getAttestationSubnetCountPq() {
    return attestationSubnetCountPq;
  }

  @Override
  public int getPendingFinalityWindow() {
    return pendingFinalityWindow;
  }

  @Override
  public int getDeepFgSourceSlots() {
    return deepFgSourceSlots;
  }

  @Override
  public int getSlotsPerRound() {
    return slotsPerRound;
  }

  @Override
  public int getAttestationCommitteesPerRound() {
    return attestationCommitteesPerRound;
  }

  @Override
  public int getMaxValidatorsPerAggregate() {
    return maxValidatorsPerAggregate;
  }

  @Override
  public int getHeadVoteCommitteeSize() {
    return headVoteCommitteeSize;
  }

  @Override
  public int getHeadVoteSeatsPerDynasty() {
    return headVoteSeatsPerDynasty;
  }

  @Override
  public int getHeadVoteFastLockThreshold() {
    return headVoteFastLockThreshold;
  }

  @Override
  public int getHeadVoteUnlockThreshold() {
    return headVoteUnlockThreshold;
  }

  @Override
  public int getHeadVotePaymentTarget() {
    return headVotePaymentTarget;
  }

  @Override
  public int getRoundRewardFactor() {
    return roundRewardFactor;
  }

  @Override
  public int getMinRoundsToInactivityLeak() {
    return minRoundsToInactivityLeak;
  }

  @Override
  public int getEjectionInactivityScore() {
    return ejectionInactivityScore;
  }

  @Override
  public int getMaxHeadVotes() {
    return maxHeadVotes;
  }

  @Override
  public int getMaxAttesterSlashingSizeEip8453() {
    return maxAttesterSlashingSizeEip8453;
  }

  @Override
  public int getMaxSignedAggregateAndProofSizeEip8453() {
    return maxSignedAggregateAndProofSizeEip8453;
  }

  @Override
  public int getMaxSignedHeadVoteAggregateAndProofSize() {
    return maxSignedHeadVoteAggregateAndProofSize;
  }

  @Override
  public int getHeadVoteDueBps() {
    return headVoteDueBps;
  }

  @Override
  public int getSupportCutoffBps() {
    return supportCutoffBps;
  }

  @Override
  public int getViewFreezeBps() {
    return viewFreezeBps;
  }

  @Override
  public int getHeadVoteAggregationCutoffBps() {
    return headVoteAggregationCutoffBps;
  }

  @Override
  public int getHeadVoteAggregateDueBps() {
    return headVoteAggregateDueBps;
  }

  @Override
  public int getAggregationCutoffBpsEip8453() {
    return aggregationCutoffBpsEip8453;
  }

  @Override
  public int getAggregateDueBpsEip8453() {
    return aggregateDueBpsEip8453;
  }

  @Override
  public int getFgAttesterPenaltyWeight() {
    return fgAttesterPenaltyWeight;
  }

  @Override
  public int getFgProposerPenaltyWeight() {
    return fgProposerPenaltyWeight;
  }

  @Override
  public Optional<SpecConfigPqdc> toVersionPqdc() {
    return Optional.of(this);
  }

  @Override
  public boolean equals(final Object o) {
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    if (!super.equals(o)) {
      return false;
    }
    final SpecConfigPqdcImpl that = (SpecConfigPqdcImpl) o;
    return ptcSizePq == that.ptcSizePq
        && maxStarkProofSize == that.maxStarkProofSize
        && maxAttestationsPq == that.maxAttestationsPq
        && maxValidatorPreregistrationRequestsPerPayload
            == that.maxValidatorPreregistrationRequestsPerPayload
        && maxBuilderPreregistrationRequestsPerPayload
            == that.maxBuilderPreregistrationRequestsPerPayload
        && preregistrationsLimit == that.preregistrationsLimit
        && preregistrationExpiryEpochs == that.preregistrationExpiryEpochs
        && maxVoluntaryExitRequestsPerPayload == that.maxVoluntaryExitRequestsPerPayload
        && maxValidatorPqRegistrationRequestsPerPayload
            == that.maxValidatorPqRegistrationRequestsPerPayload
        && maxBuilderPqRegistrationRequestsPerPayload
            == that.maxBuilderPqRegistrationRequestsPerPayload
        && maxSignedExecutionPayloadBidSizePq == that.maxSignedExecutionPayloadBidSizePq
        && aggregatorDelayBps == that.aggregatorDelayBps
        && attestationSubnetCountPq == that.attestationSubnetCountPq
        && pendingFinalityWindow == that.pendingFinalityWindow
        && deepFgSourceSlots == that.deepFgSourceSlots
        && slotsPerRound == that.slotsPerRound
        && attestationCommitteesPerRound == that.attestationCommitteesPerRound
        && maxValidatorsPerAggregate == that.maxValidatorsPerAggregate
        && headVoteCommitteeSize == that.headVoteCommitteeSize
        && headVoteSeatsPerDynasty == that.headVoteSeatsPerDynasty
        && headVoteFastLockThreshold == that.headVoteFastLockThreshold
        && headVoteUnlockThreshold == that.headVoteUnlockThreshold
        && headVotePaymentTarget == that.headVotePaymentTarget
        && roundRewardFactor == that.roundRewardFactor
        && minRoundsToInactivityLeak == that.minRoundsToInactivityLeak
        && ejectionInactivityScore == that.ejectionInactivityScore
        && maxHeadVotes == that.maxHeadVotes
        && maxAttesterSlashingSizeEip8453 == that.maxAttesterSlashingSizeEip8453
        && maxSignedAggregateAndProofSizeEip8453 == that.maxSignedAggregateAndProofSizeEip8453
        && maxSignedHeadVoteAggregateAndProofSize == that.maxSignedHeadVoteAggregateAndProofSize
        && headVoteDueBps == that.headVoteDueBps
        && supportCutoffBps == that.supportCutoffBps
        && viewFreezeBps == that.viewFreezeBps
        && headVoteAggregationCutoffBps == that.headVoteAggregationCutoffBps
        && headVoteAggregateDueBps == that.headVoteAggregateDueBps
        && aggregationCutoffBpsEip8453 == that.aggregationCutoffBpsEip8453
        && aggregateDueBpsEip8453 == that.aggregateDueBpsEip8453
        && fgAttesterPenaltyWeight == that.fgAttesterPenaltyWeight
        && fgProposerPenaltyWeight == that.fgProposerPenaltyWeight;
  }

  @Override
  public int hashCode() {
    return Objects.hash(
        super.hashCode(),
        ptcSizePq,
        maxStarkProofSize,
        maxAttestationsPq,
        maxValidatorPreregistrationRequestsPerPayload,
        maxBuilderPreregistrationRequestsPerPayload,
        preregistrationsLimit,
        preregistrationExpiryEpochs,
        maxVoluntaryExitRequestsPerPayload,
        maxValidatorPqRegistrationRequestsPerPayload,
        maxBuilderPqRegistrationRequestsPerPayload,
        maxSignedExecutionPayloadBidSizePq,
        aggregatorDelayBps,
        attestationSubnetCountPq,
        pendingFinalityWindow,
        deepFgSourceSlots,
        slotsPerRound,
        attestationCommitteesPerRound,
        maxValidatorsPerAggregate,
        headVoteCommitteeSize,
        headVoteSeatsPerDynasty,
        headVoteFastLockThreshold,
        headVoteUnlockThreshold,
        headVotePaymentTarget,
        roundRewardFactor,
        minRoundsToInactivityLeak,
        ejectionInactivityScore,
        maxHeadVotes,
        maxAttesterSlashingSizeEip8453,
        maxSignedAggregateAndProofSizeEip8453,
        maxSignedHeadVoteAggregateAndProofSize,
        headVoteDueBps,
        supportCutoffBps,
        viewFreezeBps,
        headVoteAggregationCutoffBps,
        headVoteAggregateDueBps,
        aggregationCutoffBpsEip8453,
        aggregateDueBpsEip8453,
        fgAttesterPenaltyWeight,
        fgProposerPenaltyWeight);
  }
}
