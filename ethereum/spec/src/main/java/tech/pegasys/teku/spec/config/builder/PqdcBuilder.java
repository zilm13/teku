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

import static com.google.common.base.Preconditions.checkNotNull;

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

  PqdcBuilder() {}

  @Override
  public SpecConfigAndParent<SpecConfigPqdc> build(
      final SpecConfigAndParent<SpecConfigHeze> specConfigAndParent) {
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
            attestationSubnetCountPq),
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
    return constants;
  }

  @Override
  public void addOverridableItemsToRawConfig(final BiConsumer<String, Object> rawConfig) {}
}
