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
      final int attestationSubnetCountPq) {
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
        && attestationSubnetCountPq == that.attestationSubnetCountPq;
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
        attestationSubnetCountPq);
  }
}
