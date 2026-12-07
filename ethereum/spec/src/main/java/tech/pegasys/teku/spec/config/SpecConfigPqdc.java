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

  @Override
  default Optional<SpecConfigPqdc> toVersionPqdc() {
    return Optional.of(this);
  }
}
