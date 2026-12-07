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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static tech.pegasys.teku.spec.config.SpecConfig.FAR_FUTURE_EPOCH;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import tech.pegasys.teku.infrastructure.bytes.Bytes4;
import tech.pegasys.teku.infrastructure.unsigned.UInt64;
import tech.pegasys.teku.spec.SpecMilestone;
import tech.pegasys.teku.spec.config.builder.SpecConfigBuilder;
import tech.pegasys.teku.spec.logic.common.helpers.MiscHelpers;

class SpecConfigPqdcTest {

  // Values of the consensus-specs presets pq.yaml and heze.yaml and of its config files
  @Test
  void mainnetHasTheSpecValues() {
    final SpecConfigPqdc config = load("mainnet", __ -> {});

    assertThat(config.getMilestone()).isEqualTo(SpecMilestone.PQDC);
    assertThat(config.getPqdcForkVersion()).isEqualTo(Bytes4.fromHexString("0xe1000000"));
    assertThat(config.getPqdcForkEpoch()).isEqualTo(FAR_FUTURE_EPOCH);
    assertThat(config.getPtcSizePq()).isEqualTo(128);
    assertThat(config.getPreregistrationsLimit()).isEqualTo(524288);
    assertThat(config.getPreregistrationExpiryEpochs()).isEqualTo(8192);
    assertValuesSharedByThePresets(config);
  }

  @Test
  void minimalHasTheSpecValues() {
    final SpecConfigPqdc config = load("minimal", __ -> {});

    assertThat(config.getPqdcForkVersion()).isEqualTo(Bytes4.fromHexString("0xe1000001"));
    assertThat(config.getPqdcForkEpoch()).isEqualTo(FAR_FUTURE_EPOCH);
    assertThat(config.getPtcSizePq()).isEqualTo(8);
    assertThat(config.getPreregistrationsLimit()).isEqualTo(64);
    assertThat(config.getPreregistrationExpiryEpochs()).isEqualTo(8);
    assertValuesSharedByThePresets(config);
  }

  @Test
  void gnosisAndSwiftPresetsFollowMainnet() {
    final List<Integer> mainnet = presetValues(load("mainnet", __ -> {}));
    for (final String network : List.of("gnosis", "swift")) {
      assertThat(presetValues(load(network, __ -> {}))).describedAs(network).isEqualTo(mainnet);
    }
  }

  @Test
  void schedulingPqdcPullsEveryEarlierForkToItsEpoch() {
    final SpecConfigPqdc config = load("minimal", builder -> builder.eip8453ForkEpoch(UInt64.ZERO));

    assertThat(
            List.of(
                config.getAltairForkEpoch(),
                config.getBellatrixForkEpoch(),
                config.getCapellaForkEpoch(),
                config.getDenebForkEpoch(),
                config.getElectraForkEpoch(),
                config.getFuluForkEpoch(),
                config.getGloasForkEpoch(),
                config.getHezeForkEpoch(),
                config.getPqdcForkEpoch()))
        .containsOnly(UInt64.ZERO);
  }

  @Test
  void aForkScheduledBeforePqdcKeepsItsEpoch() {
    final UInt64 pqdcEpoch = UInt64.valueOf(7);
    final SpecConfigPqdc config =
        load(
            "minimal",
            builder ->
                builder
                    .altairForkEpoch(UInt64.ZERO)
                    .bellatrixForkEpoch(UInt64.valueOf(3))
                    .eip8453ForkEpoch(pqdcEpoch));

    assertThat(config.getAltairForkEpoch()).isEqualTo(UInt64.ZERO);
    assertThat(config.getBellatrixForkEpoch()).isEqualTo(UInt64.valueOf(3));
    assertThat(config.getCapellaForkEpoch()).isEqualTo(pqdcEpoch);
    assertThat(config.getHezeForkEpoch()).isEqualTo(pqdcEpoch);
    assertThat(config.getPqdcForkEpoch()).isEqualTo(pqdcEpoch);
  }

  @Test
  void forkEpochIsReadFromItsConfigKey() {
    final SpecConfig config =
        SpecConfigLoader.loadConfig("minimal", __ -> {}, Map.of("EIP8453_FORK_EPOCH", "0"))
            .specConfig();

    assertThat(config.getPqdcForkEpoch()).isEqualTo(UInt64.ZERO);
    assertThat(config.getHezeForkEpoch()).isEqualTo(UInt64.ZERO);
    assertThat(config.getRawConfig().get("EIP8453_FORK_EPOCH")).isEqualTo(UInt64.ZERO);
    assertThat(config.getRawConfig().get("HEZE_FORK_EPOCH")).isEqualTo(UInt64.ZERO);
  }

  @Test
  void computeForkVersionIsPqdcsFromItsEpoch() {
    final UInt64 pqdcEpoch = UInt64.valueOf(7);
    final SpecConfigPqdc config =
        load(
            "minimal",
            builder -> builder.hezeForkEpoch(UInt64.valueOf(5)).eip8453ForkEpoch(pqdcEpoch));
    final MiscHelpers miscHelpers = new MiscHelpers(config);

    assertThat(miscHelpers.computeForkVersion(pqdcEpoch.minus(1)))
        .isEqualTo(config.getHezeForkVersion());
    assertThat(miscHelpers.computeForkVersion(pqdcEpoch)).isEqualTo(config.getPqdcForkVersion());
    assertThat(miscHelpers.computeForkVersion(pqdcEpoch.plus(100)))
        .isEqualTo(config.getPqdcForkVersion());
  }

  @Test
  void scheduledPqdcNeedsItsConfigItems() {
    assertThatThrownBy(() -> load("swift", builder -> builder.eip8453ForkEpoch(UInt64.ZERO)))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void keysOfTheSpecFilesThatPqdcDoesNotUseAreSkipped() {
    final Map<String, Object> unused = new HashMap<>();
    unused.put("PQ_FORK_VERSION", "0xe0000001");
    unused.put("PQ_FORK_EPOCH", "18446744073709551615");
    unused.put("EIP7805_FORK_VERSION", "0x0a000001");
    unused.put("EIP7805_FORK_EPOCH", "18446744073709551615");
    unused.put("UNREGISTERED_VALIDATOR_WITHDRAWABILITY_DELAY", "16384");
    unused.put("AGGREGATION_CUTOFF_BPS", "4000");
    unused.put("AGGREGATE_DUE_BPS_PQ", "6000");
    unused.put("X_MAX_COMMITTEE_COUNT_PER_SLOT", "4");
    // A list, where every other value is a string
    unused.put("X_COMMITTEE_COUNTS", List.of());
    unused.put("MAX_COMMITTEES_PER_SLOT_PQ", "4");
    unused.put("MIN_ATTESTATION_INCLUSION_DELAY_PQ", "2");
    unused.put("MAX_SIGNED_AGGREGATE_AND_PROOF_SIZE_PQ", "1051310");
    unused.put("MAX_ATTESTER_SLASHING_SIZE_PQ", "2228504");

    // Strict: an unknown key would be refused
    final SpecConfig config =
        SpecConfigLoader.loadConfig("minimal", true, false, __ -> {}, unused).specConfig();

    assertThat(config.getRawConfig()).doesNotContainKeys(unused.keySet().toArray(String[]::new));
  }

  @Test
  void configsWithTheSameValuesAreEqual() {
    final SpecConfigPqdc configA = load("mainnet", __ -> {});
    final SpecConfigPqdc configB = load("mainnet", __ -> {});
    final SpecConfigPqdc other =
        load("mainnet", builder -> builder.pqdcBuilder(pqdc -> pqdc.ptcSizePq(64)));
    final SpecConfigPqdc otherParent =
        load("mainnet", builder -> builder.hezeBuilder(heze -> heze.inclusionListDueBps(1)));

    assertThat(configA).isEqualTo(configB);
    assertThat(configA.hashCode()).isEqualTo(configB.hashCode());
    assertThat(configA).isNotEqualTo(other);
    assertThat(configA).isNotEqualTo(otherParent);
    assertThat(configA.toVersionHeze()).contains(configA);
    assertThat(SpecConfigPqdc.required(configA)).isSameAs(configA);
  }

  private static void assertValuesSharedByThePresets(final SpecConfigPqdc config) {
    assertThat(config.getMaxStarkProofSize()).isEqualTo(1048576);
    assertThat(config.getMaxAttestationsPq()).isEqualTo(16);
    assertThat(config.getMaxValidatorPreregistrationRequestsPerPayload()).isEqualTo(64);
    assertThat(config.getMaxBuilderPreregistrationRequestsPerPayload()).isEqualTo(4);
    assertThat(config.getMaxVoluntaryExitRequestsPerPayload()).isEqualTo(16);
    assertThat(config.getMaxValidatorPqRegistrationRequestsPerPayload()).isEqualTo(1024);
    assertThat(config.getMaxBuilderPqRegistrationRequestsPerPayload()).isEqualTo(1024);
    assertThat(config.getMaxSignedExecutionPayloadBidSizePq()).isEqualTo(198392);
    assertThat(config.getAggregatorDelayBps()).isEqualTo(500);
    assertThat(config.getAttestationSubnetCountPq()).isEqualTo(16);
  }

  private static List<Integer> presetValues(final SpecConfigPqdc config) {
    return List.of(
        config.getPtcSizePq(),
        config.getMaxStarkProofSize(),
        config.getMaxAttestationsPq(),
        config.getMaxValidatorPreregistrationRequestsPerPayload(),
        config.getMaxBuilderPreregistrationRequestsPerPayload(),
        config.getPreregistrationsLimit(),
        config.getPreregistrationExpiryEpochs(),
        config.getMaxVoluntaryExitRequestsPerPayload(),
        config.getMaxValidatorPqRegistrationRequestsPerPayload(),
        config.getMaxBuilderPqRegistrationRequestsPerPayload(),
        config.getMaxSignedExecutionPayloadBidSizePq());
  }

  private static SpecConfigPqdc load(
      final String network, final Consumer<SpecConfigBuilder> modifier) {
    return SpecConfigPqdc.required(SpecConfigLoader.loadConfig(network, modifier).specConfig());
  }
}
