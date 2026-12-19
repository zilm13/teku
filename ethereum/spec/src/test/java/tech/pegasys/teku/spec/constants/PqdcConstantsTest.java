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
import static tech.pegasys.teku.spec.constants.PqdcConstants.FG_ATTESTER_WEIGHT;
import static tech.pegasys.teku.spec.constants.PqdcConstants.FG_PROPOSER_WEIGHT;
import static tech.pegasys.teku.spec.constants.PqdcConstants.HEAD_VOTE_WEIGHT;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import tech.pegasys.teku.infrastructure.bytes.Bytes4;
import tech.pegasys.teku.infrastructure.unsigned.UInt64;

class PqdcConstantsTest {

  @Test
  void weightsWithBothDutiesFilledSumAsTheSpecSays() {
    // 4 + 4 + 2 * (24 + 3) = 62, under the denominator
    final UInt64 sum =
        HEAD_VOTE_WEIGHT.times(2).plus(FG_ATTESTER_WEIGHT.plus(FG_PROPOSER_WEIGHT).times(2));
    assertThat(sum).isEqualTo(UInt64.valueOf(62));
    assertThat(sum).isLessThanOrEqualTo(IncentivizationWeights.WEIGHT_DENOMINATOR);
  }

  @Test
  void domainsAreTheSpecsAndClashWithNoOther() throws Exception {
    assertThat(Domain.HEAD_VOTE).isEqualTo(Bytes4.fromHexString("0x12000000"));
    assertThat(Domain.HEAD_VOTE_COMMITTEE).isEqualTo(Bytes4.fromHexString("0x13000000"));
    assertThat(Domain.FINALITY_ATTESTER).isEqualTo(Bytes4.fromHexString("0x14000000"));
    assertThat(Domain.HEAD_VOTE_AGGREGATE).isEqualTo(Bytes4.fromHexString("0x15000000"));

    final List<Object> domains = new ArrayList<>();
    for (final Field field : Domain.class.getFields()) {
      domains.add(field.get(null));
    }
    assertThat(domains).doesNotHaveDuplicates();
  }

  @Test
  void depositPrefixIsSixteenZeroBytes() {
    assertThat(PqdcConstants.XMSS_DEPOSIT_PREFIX.size()).isEqualTo(16);
    assertThat(PqdcConstants.XMSS_DEPOSIT_PREFIX.isZero()).isTrue();
  }
}
