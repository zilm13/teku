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

package tech.pegasys.teku.spec.logic.versions.altair.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestTemplate;
import tech.pegasys.teku.infrastructure.unsigned.UInt64;
import tech.pegasys.teku.spec.Spec;
import tech.pegasys.teku.spec.SpecMilestone;
import tech.pegasys.teku.spec.TestSpecContext;
import tech.pegasys.teku.spec.TestSpecInvocationContextProvider.SpecContext;

@TestSpecContext(allMilestones = true, ignoredMilestones = SpecMilestone.PHASE0)
class MiscHelpersAltairTest {

  // TIMELY_SOURCE_WEIGHT, TIMELY_TARGET_WEIGHT, TIMELY_HEAD_WEIGHT
  private static final List<UInt64> ALTAIR_WEIGHTS =
      List.of(UInt64.valueOf(14), UInt64.valueOf(26), UInt64.valueOf(14));
  private static final List<UInt64> PQ_WEIGHTS =
      List.of(UInt64.valueOf(15), UInt64.valueOf(26), UInt64.valueOf(15));

  private Spec spec;
  private SpecMilestone milestone;

  @BeforeEach
  void setUp(final SpecContext specContext) {
    spec = specContext.getSpec();
    milestone = specContext.getSpecMilestone();
  }

  @TestTemplate
  void participationFlagWeightsAreTheMilestones() {
    final List<UInt64> expected =
        milestone.isGreaterThanOrEqualTo(SpecMilestone.PQ) ? PQ_WEIGHTS : ALTAIR_WEIGHTS;
    assertThat(
            spec.getGenesisSpec()
                .miscHelpers()
                .toVersionAltair()
                .orElseThrow()
                .getParticipationFlagWeights())
        .isEqualTo(expected);
  }
}
