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

package tech.pegasys.teku.spec;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import tech.pegasys.teku.infrastructure.unsigned.UInt64;
import tech.pegasys.teku.spec.config.SpecConfig;
import tech.pegasys.teku.spec.config.SpecConfigAndParent;
import tech.pegasys.teku.spec.config.SpecConfigLoader;
import tech.pegasys.teku.spec.datastructures.state.Fork;
import tech.pegasys.teku.spec.datastructures.state.beaconstate.BeaconState;
import tech.pegasys.teku.spec.logic.versions.heze.statetransition.epoch.EpochProcessorHeze;
import tech.pegasys.teku.spec.networks.Eth2Network;
import tech.pegasys.teku.spec.schemas.SchemaDefinitionsPqdc;
import tech.pegasys.teku.spec.util.DataStructureUtil;

class PqdcSpecTest {

  @Test
  void aConfigWithOnlyThePqdcEpochStartsAtPqdc() {
    final SpecConfigAndParent<? extends SpecConfig> config =
        SpecConfigLoader.loadConfig("minimal", __ -> {}, Map.of("EIP8453_FORK_EPOCH", "0"));
    final Spec spec = SpecFactory.create(config);

    assertThat(spec.getGenesisSpec().getMilestone()).isEqualTo(SpecMilestone.PQDC);
    assertThat(spec.getForkSchedule().getHighestSupportedMilestone()).isEqualTo(SpecMilestone.PQDC);
    assertThat(spec.getForkSchedule().getFork(SpecMilestone.PQDC).getEpoch())
        .isEqualTo(UInt64.ZERO);
    assertThat(spec.atEpoch(UInt64.valueOf(100)).getMilestone()).isEqualTo(SpecMilestone.PQDC);
  }

  @Test
  void anUnscheduledPqdcIsNotInTheSpec() {
    final Spec spec =
        SpecFactory.create(TestSpecFactory.createMinimalHeze().getSpecConfigAndParent());

    assertThat(spec.getForkSchedule().getHighestSupportedMilestone()).isEqualTo(SpecMilestone.HEZE);
    assertThat(spec.forMilestone(SpecMilestone.PQDC)).isNull();
  }

  @Test
  void testSpecsStartAtPqdc() {
    for (final Spec spec :
        new Spec[] {
          TestSpecFactory.createMinimalPqdc(),
          TestSpecFactory.createMainnetPqdc(),
          TestSpecFactory.createMinimal(SpecMilestone.PQDC),
          TestSpecFactory.createMainnet(SpecMilestone.PQDC),
          TestSpecFactory.create(SpecMilestone.PQDC, Eth2Network.MINIMAL)
        }) {
      assertThat(spec.getGenesisSpec().getMilestone()).isEqualTo(SpecMilestone.PQDC);
    }
  }

  @Test
  void pqdcBuildsOnHeze() {
    final SpecVersion pqdc = TestSpecFactory.createMinimalPqdc().getGenesisSpec();

    assertThat(pqdc.getSchemaDefinitions()).isInstanceOf(SchemaDefinitionsPqdc.class);
    assertThat(pqdc.getSchemaDefinitions().toVersionPqdc()).isPresent();
    assertThat(pqdc.getSchemaDefinitions().toVersionHeze()).isPresent();
    assertThat(SchemaDefinitionsPqdc.required(pqdc.getSchemaDefinitions())).isNotNull();
    // Heze's epoch processor has the EIP-8365 deposit rule
    assertThat(pqdc.getEpochProcessor()).isInstanceOf(EpochProcessorHeze.class);
  }

  @Test
  void upgradeFromHezeSetsThePqdcForkVersion() {
    final Spec spec = TestSpecFactory.createMinimalWithPqdcForkEpoch(UInt64.ONE);
    final SpecConfig config = spec.getGenesisSpecConfig();
    assertThat(spec.getGenesisSpec().getMilestone()).isEqualTo(SpecMilestone.HEZE);
    final UInt64 forkSlot = spec.computeStartSlotAtEpoch(UInt64.ONE);
    final BeaconState hezeState = new DataStructureUtil(spec).randomBeaconState(forkSlot);

    final BeaconState pqdcState =
        spec.forMilestone(SpecMilestone.PQDC).getStateUpgrade().orElseThrow().upgrade(hezeState);

    assertThat(pqdcState.getFork())
        .isEqualTo(
            new Fork(
                hezeState.getFork().getCurrentVersion(), config.getPqdcForkVersion(), UInt64.ONE));
    assertThat(pqdcState.getValidators()).isEqualTo(hezeState.getValidators());
    assertThat(pqdcState.getSlot()).isEqualTo(forkSlot);
  }
}
