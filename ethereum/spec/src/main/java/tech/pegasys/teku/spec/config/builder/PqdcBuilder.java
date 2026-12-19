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

package tech.pegasys.teku.spec.config.builder;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static tech.pegasys.teku.spec.config.SpecConfig.FAR_FUTURE_EPOCH;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import tech.pegasys.teku.spec.config.SpecConfigAndParent;
import tech.pegasys.teku.spec.config.SpecConfigHeze;
import tech.pegasys.teku.spec.config.SpecConfigPqdc;
import tech.pegasys.teku.spec.config.SpecConfigPqdcImpl;

public class PqdcBuilder extends BaseForkBuilder
    implements ForkConfigBuilder<SpecConfigHeze, SpecConfigPqdc> {

  private Integer ptcSizePq;
  private Integer maxStarkProofSize;
  private Integer maxAttestationsPq;
  private Integer maxValidatorPreregistrationRequestsPerPayload;
  private Integer maxBuilderPreregistrationRequestsPerPayload;
  private Integer preregistrationsLimit;
  private Integer preregistrationExpiryEpochs;
  private Integer maxVoluntaryExitRequestsPerPayload;
  private Integer maxValidatorPqRegistrationRequestsPerPayload;
  private Integer maxBuilderPqRegistrationRequestsPerPayload;
  private Integer maxSignedExecutionPayloadBidSizePq;
  private Integer aggregatorDelayBps;
  private Integer attestationSubnetCountPq;
  private Integer pendingFinalityWindow;
  private Integer deepFgSourceSlots;
  private Integer slotsPerRound;
  private Integer attestationCommitteesPerRound;
  private Integer maxValidatorsPerAggregate;
  private Integer headVoteCommitteeSize;
  private Integer headVoteSeatsPerDynasty;
  private Integer headVoteFastLockThreshold;
  private Integer headVoteUnlockThreshold;
  private Integer headVotePaymentTarget;
  private Integer roundRewardFactor;
  private Integer minRoundsToInactivityLeak;
  private Integer ejectionInactivityScore;
  private Integer maxHeadVotes;
  private Integer maxAttesterSlashingSizeEip8453;
  private Integer maxSignedAggregateAndProofSizeEip8453;
  private Integer maxSignedHeadVoteAggregateAndProofSize;
  private Integer headVoteDueBps;
  private Integer supportCutoffBps;
  private Integer viewFreezeBps;
  private Integer headVoteAggregationCutoffBps;
  private Integer headVoteAggregateDueBps;
  private Integer aggregationCutoffBpsEip8453;
  private Integer aggregateDueBpsEip8453;
  private Integer fgAttesterPenaltyWeight;
  private Integer fgProposerPenaltyWeight;

  PqdcBuilder() {}

  @Override
  public SpecConfigAndParent<SpecConfigPqdc> build(
      final SpecConfigAndParent<SpecConfigHeze> specConfigAndParent) {
    checkArgument(
        fgAttesterPenaltyWeight != 0 || fgProposerPenaltyWeight == 0,
        "FG_PROPOSER_PENALTY_WEIGHT must be zero if FG_ATTESTER_PENALTY_WEIGHT is");
    // An unscheduled Pqdc may have no presets at all
    if (!getForkEpoch().equals(FAR_FUTURE_EPOCH)) {
      checkPresetRules(specConfigAndParent.specConfig().getSlotsPerEpoch());
    }
    return SpecConfigAndParent.of(
        new SpecConfigPqdcImpl(
            specConfigAndParent.specConfig(),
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
            fgProposerPenaltyWeight),
        specConfigAndParent);
  }

  public PqdcBuilder ptcSizePq(final Integer ptcSizePq) {
    checkNotNull(ptcSizePq);
    this.ptcSizePq = ptcSizePq;
    return this;
  }

  public PqdcBuilder maxStarkProofSize(final Integer maxStarkProofSize) {
    checkNotNull(maxStarkProofSize);
    this.maxStarkProofSize = maxStarkProofSize;
    return this;
  }

  public PqdcBuilder maxAttestationsPq(final Integer maxAttestationsPq) {
    checkNotNull(maxAttestationsPq);
    this.maxAttestationsPq = maxAttestationsPq;
    return this;
  }

  public PqdcBuilder maxValidatorPreregistrationRequestsPerPayload(
      final Integer maxValidatorPreregistrationRequestsPerPayload) {
    checkNotNull(maxValidatorPreregistrationRequestsPerPayload);
    this.maxValidatorPreregistrationRequestsPerPayload =
        maxValidatorPreregistrationRequestsPerPayload;
    return this;
  }

  public PqdcBuilder maxBuilderPreregistrationRequestsPerPayload(
      final Integer maxBuilderPreregistrationRequestsPerPayload) {
    checkNotNull(maxBuilderPreregistrationRequestsPerPayload);
    this.maxBuilderPreregistrationRequestsPerPayload = maxBuilderPreregistrationRequestsPerPayload;
    return this;
  }

  public PqdcBuilder preregistrationsLimit(final Integer preregistrationsLimit) {
    checkNotNull(preregistrationsLimit);
    this.preregistrationsLimit = preregistrationsLimit;
    return this;
  }

  public PqdcBuilder preregistrationExpiryEpochs(final Integer preregistrationExpiryEpochs) {
    checkNotNull(preregistrationExpiryEpochs);
    this.preregistrationExpiryEpochs = preregistrationExpiryEpochs;
    return this;
  }

  public PqdcBuilder maxVoluntaryExitRequestsPerPayload(
      final Integer maxVoluntaryExitRequestsPerPayload) {
    checkNotNull(maxVoluntaryExitRequestsPerPayload);
    this.maxVoluntaryExitRequestsPerPayload = maxVoluntaryExitRequestsPerPayload;
    return this;
  }

  public PqdcBuilder maxValidatorPqRegistrationRequestsPerPayload(
      final Integer maxValidatorPqRegistrationRequestsPerPayload) {
    checkNotNull(maxValidatorPqRegistrationRequestsPerPayload);
    this.maxValidatorPqRegistrationRequestsPerPayload =
        maxValidatorPqRegistrationRequestsPerPayload;
    return this;
  }

  public PqdcBuilder maxBuilderPqRegistrationRequestsPerPayload(
      final Integer maxBuilderPqRegistrationRequestsPerPayload) {
    checkNotNull(maxBuilderPqRegistrationRequestsPerPayload);
    this.maxBuilderPqRegistrationRequestsPerPayload = maxBuilderPqRegistrationRequestsPerPayload;
    return this;
  }

  public PqdcBuilder maxSignedExecutionPayloadBidSizePq(
      final Integer maxSignedExecutionPayloadBidSizePq) {
    checkNotNull(maxSignedExecutionPayloadBidSizePq);
    this.maxSignedExecutionPayloadBidSizePq = maxSignedExecutionPayloadBidSizePq;
    return this;
  }

  public PqdcBuilder aggregatorDelayBps(final Integer aggregatorDelayBps) {
    checkNotNull(aggregatorDelayBps);
    this.aggregatorDelayBps = aggregatorDelayBps;
    return this;
  }

  public PqdcBuilder attestationSubnetCountPq(final Integer attestationSubnetCountPq) {
    checkNotNull(attestationSubnetCountPq);
    this.attestationSubnetCountPq = attestationSubnetCountPq;
    return this;
  }

  public PqdcBuilder pendingFinalityWindow(final Integer pendingFinalityWindow) {
    checkNotNull(pendingFinalityWindow);
    this.pendingFinalityWindow = pendingFinalityWindow;
    return this;
  }

  public PqdcBuilder deepFgSourceSlots(final Integer deepFgSourceSlots) {
    checkNotNull(deepFgSourceSlots);
    this.deepFgSourceSlots = deepFgSourceSlots;
    return this;
  }

  public PqdcBuilder slotsPerRound(final Integer slotsPerRound) {
    checkNotNull(slotsPerRound);
    this.slotsPerRound = slotsPerRound;
    return this;
  }

  public PqdcBuilder attestationCommitteesPerRound(final Integer attestationCommitteesPerRound) {
    checkNotNull(attestationCommitteesPerRound);
    this.attestationCommitteesPerRound = attestationCommitteesPerRound;
    return this;
  }

  public PqdcBuilder maxValidatorsPerAggregate(final Integer maxValidatorsPerAggregate) {
    checkNotNull(maxValidatorsPerAggregate);
    this.maxValidatorsPerAggregate = maxValidatorsPerAggregate;
    return this;
  }

  public PqdcBuilder headVoteCommitteeSize(final Integer headVoteCommitteeSize) {
    checkNotNull(headVoteCommitteeSize);
    this.headVoteCommitteeSize = headVoteCommitteeSize;
    return this;
  }

  public PqdcBuilder headVoteSeatsPerDynasty(final Integer headVoteSeatsPerDynasty) {
    checkNotNull(headVoteSeatsPerDynasty);
    this.headVoteSeatsPerDynasty = headVoteSeatsPerDynasty;
    return this;
  }

  public PqdcBuilder headVoteFastLockThreshold(final Integer headVoteFastLockThreshold) {
    checkNotNull(headVoteFastLockThreshold);
    this.headVoteFastLockThreshold = headVoteFastLockThreshold;
    return this;
  }

  public PqdcBuilder headVoteUnlockThreshold(final Integer headVoteUnlockThreshold) {
    checkNotNull(headVoteUnlockThreshold);
    this.headVoteUnlockThreshold = headVoteUnlockThreshold;
    return this;
  }

  public PqdcBuilder headVotePaymentTarget(final Integer headVotePaymentTarget) {
    checkNotNull(headVotePaymentTarget);
    this.headVotePaymentTarget = headVotePaymentTarget;
    return this;
  }

  public PqdcBuilder roundRewardFactor(final Integer roundRewardFactor) {
    checkNotNull(roundRewardFactor);
    this.roundRewardFactor = roundRewardFactor;
    return this;
  }

  public PqdcBuilder minRoundsToInactivityLeak(final Integer minRoundsToInactivityLeak) {
    checkNotNull(minRoundsToInactivityLeak);
    this.minRoundsToInactivityLeak = minRoundsToInactivityLeak;
    return this;
  }

  public PqdcBuilder ejectionInactivityScore(final Integer ejectionInactivityScore) {
    checkNotNull(ejectionInactivityScore);
    this.ejectionInactivityScore = ejectionInactivityScore;
    return this;
  }

  public PqdcBuilder maxHeadVotes(final Integer maxHeadVotes) {
    checkNotNull(maxHeadVotes);
    this.maxHeadVotes = maxHeadVotes;
    return this;
  }

  public PqdcBuilder maxAttesterSlashingSizeEip8453(final Integer maxAttesterSlashingSizeEip8453) {
    checkNotNull(maxAttesterSlashingSizeEip8453);
    this.maxAttesterSlashingSizeEip8453 = maxAttesterSlashingSizeEip8453;
    return this;
  }

  public PqdcBuilder maxSignedAggregateAndProofSizeEip8453(
      final Integer maxSignedAggregateAndProofSizeEip8453) {
    checkNotNull(maxSignedAggregateAndProofSizeEip8453);
    this.maxSignedAggregateAndProofSizeEip8453 = maxSignedAggregateAndProofSizeEip8453;
    return this;
  }

  public PqdcBuilder maxSignedHeadVoteAggregateAndProofSize(
      final Integer maxSignedHeadVoteAggregateAndProofSize) {
    checkNotNull(maxSignedHeadVoteAggregateAndProofSize);
    this.maxSignedHeadVoteAggregateAndProofSize = maxSignedHeadVoteAggregateAndProofSize;
    return this;
  }

  // The rules EIP-8453 sets for its presets
  private void checkPresetRules(final int slotsPerEpoch) {
    checkArgument(
        slotsPerRound > 0 && slotsPerEpoch % slotsPerRound == 0,
        "SLOTS_PER_EPOCH must be a multiple of SLOTS_PER_ROUND");
    checkArgument(
        attestationCommitteesPerRound % slotsPerRound == 0,
        "ATTESTATION_COMMITTEES_PER_ROUND must be a multiple of SLOTS_PER_ROUND");
    checkArgument(
        Integer.bitCount(headVoteCommitteeSize) == 1,
        "HEAD_VOTE_COMMITTEE_SIZE must be a power of two");
    checkArgument(
        headVoteSeatsPerDynasty > 0
            && headVoteCommitteeSize % headVoteSeatsPerDynasty == 0
            && headVoteSeatsPerDynasty <= headVoteCommitteeSize / 2,
        "HEAD_VOTE_SEATS_PER_DYNASTY must divide HEAD_VOTE_COMMITTEE_SIZE and be at most half of it");
    checkArgument(pendingFinalityWindow >= 2, "PENDING_FINALITY_WINDOW must be at least 2");
  }

  public PqdcBuilder headVoteDueBps(final Integer headVoteDueBps) {
    checkNotNull(headVoteDueBps);
    this.headVoteDueBps = headVoteDueBps;
    return this;
  }

  public PqdcBuilder supportCutoffBps(final Integer supportCutoffBps) {
    checkNotNull(supportCutoffBps);
    this.supportCutoffBps = supportCutoffBps;
    return this;
  }

  public PqdcBuilder viewFreezeBps(final Integer viewFreezeBps) {
    checkNotNull(viewFreezeBps);
    this.viewFreezeBps = viewFreezeBps;
    return this;
  }

  public PqdcBuilder headVoteAggregationCutoffBps(final Integer headVoteAggregationCutoffBps) {
    checkNotNull(headVoteAggregationCutoffBps);
    this.headVoteAggregationCutoffBps = headVoteAggregationCutoffBps;
    return this;
  }

  public PqdcBuilder headVoteAggregateDueBps(final Integer headVoteAggregateDueBps) {
    checkNotNull(headVoteAggregateDueBps);
    this.headVoteAggregateDueBps = headVoteAggregateDueBps;
    return this;
  }

  public PqdcBuilder aggregationCutoffBpsEip8453(final Integer aggregationCutoffBpsEip8453) {
    checkNotNull(aggregationCutoffBpsEip8453);
    this.aggregationCutoffBpsEip8453 = aggregationCutoffBpsEip8453;
    return this;
  }

  public PqdcBuilder aggregateDueBpsEip8453(final Integer aggregateDueBpsEip8453) {
    checkNotNull(aggregateDueBpsEip8453);
    this.aggregateDueBpsEip8453 = aggregateDueBpsEip8453;
    return this;
  }

  public PqdcBuilder fgAttesterPenaltyWeight(final Integer fgAttesterPenaltyWeight) {
    checkNotNull(fgAttesterPenaltyWeight);
    this.fgAttesterPenaltyWeight = fgAttesterPenaltyWeight;
    return this;
  }

  public PqdcBuilder fgProposerPenaltyWeight(final Integer fgProposerPenaltyWeight) {
    checkNotNull(fgProposerPenaltyWeight);
    this.fgProposerPenaltyWeight = fgProposerPenaltyWeight;
    return this;
  }

  @Override
  public void validate() {
    defaultValuesIfRequired(this);
    validateConstants();
  }

  @Override
  public Map<String, Object> getValidationMap() {
    final Map<String, Object> constants = new HashMap<>();
    constants.put("ptcSizePq", ptcSizePq);
    constants.put("maxStarkProofSize", maxStarkProofSize);
    constants.put("maxAttestationsPq", maxAttestationsPq);
    constants.put(
        "maxValidatorPreregistrationRequestsPerPayload",
        maxValidatorPreregistrationRequestsPerPayload);
    constants.put(
        "maxBuilderPreregistrationRequestsPerPayload", maxBuilderPreregistrationRequestsPerPayload);
    constants.put("preregistrationsLimit", preregistrationsLimit);
    constants.put("preregistrationExpiryEpochs", preregistrationExpiryEpochs);
    constants.put("maxVoluntaryExitRequestsPerPayload", maxVoluntaryExitRequestsPerPayload);
    constants.put(
        "maxValidatorPqRegistrationRequestsPerPayload",
        maxValidatorPqRegistrationRequestsPerPayload);
    constants.put(
        "maxBuilderPqRegistrationRequestsPerPayload", maxBuilderPqRegistrationRequestsPerPayload);
    constants.put("maxSignedExecutionPayloadBidSizePq", maxSignedExecutionPayloadBidSizePq);
    constants.put("aggregatorDelayBps", aggregatorDelayBps);
    constants.put("attestationSubnetCountPq", attestationSubnetCountPq);
    constants.put("pendingFinalityWindow", pendingFinalityWindow);
    constants.put("deepFgSourceSlots", deepFgSourceSlots);
    constants.put("slotsPerRound", slotsPerRound);
    constants.put("attestationCommitteesPerRound", attestationCommitteesPerRound);
    constants.put("maxValidatorsPerAggregate", maxValidatorsPerAggregate);
    constants.put("headVoteCommitteeSize", headVoteCommitteeSize);
    constants.put("headVoteSeatsPerDynasty", headVoteSeatsPerDynasty);
    constants.put("headVoteFastLockThreshold", headVoteFastLockThreshold);
    constants.put("headVoteUnlockThreshold", headVoteUnlockThreshold);
    constants.put("headVotePaymentTarget", headVotePaymentTarget);
    constants.put("roundRewardFactor", roundRewardFactor);
    constants.put("minRoundsToInactivityLeak", minRoundsToInactivityLeak);
    constants.put("ejectionInactivityScore", ejectionInactivityScore);
    constants.put("maxHeadVotes", maxHeadVotes);
    constants.put("maxAttesterSlashingSizeEip8453", maxAttesterSlashingSizeEip8453);
    constants.put("maxSignedAggregateAndProofSizeEip8453", maxSignedAggregateAndProofSizeEip8453);
    constants.put("maxSignedHeadVoteAggregateAndProofSize", maxSignedHeadVoteAggregateAndProofSize);
    constants.put("headVoteDueBps", headVoteDueBps);
    constants.put("supportCutoffBps", supportCutoffBps);
    constants.put("viewFreezeBps", viewFreezeBps);
    constants.put("headVoteAggregationCutoffBps", headVoteAggregationCutoffBps);
    constants.put("headVoteAggregateDueBps", headVoteAggregateDueBps);
    constants.put("aggregationCutoffBpsEip8453", aggregationCutoffBpsEip8453);
    constants.put("aggregateDueBpsEip8453", aggregateDueBpsEip8453);
    constants.put("fgAttesterPenaltyWeight", fgAttesterPenaltyWeight);
    constants.put("fgProposerPenaltyWeight", fgProposerPenaltyWeight);
    return constants;
  }

  @Override
  public void addOverridableItemsToRawConfig(final BiConsumer<String, Object> rawConfig) {}
}
