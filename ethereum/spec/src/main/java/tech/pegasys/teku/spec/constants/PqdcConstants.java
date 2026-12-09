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

import org.apache.tuweni.bytes.Bytes;
import tech.pegasys.teku.infrastructure.unsigned.UInt64;

public class PqdcConstants {
  // Participation flag indices
  public static final int PROGRESS_FLAG_INDEX = 0;
  public static final int FINALITY_FLAG_INDEX = 1;
  public static final int TIMEOUT_REWARD_FLAG_INDEX = 2;
  public static final int ACTIVITY_FLAG_INDEX = 3;

  // Incentivization weights, over IncentivizationWeights.WEIGHT_DENOMINATOR
  public static final UInt64 HEAD_VOTE_WEIGHT = UInt64.valueOf(4);
  public static final UInt64 FG_ATTESTER_WEIGHT = UInt64.valueOf(24);
  public static final UInt64 FG_PROPOSER_WEIGHT = UInt64.valueOf(3);

  // Finality gadget
  public static final UInt64 GENESIS_ROUND = UInt64.ZERO;
  public static final int FG_REWARD_WINDOW = 16;

  // Available chain
  public static final int AC_SNAPSHOTS_LENGTH = 3;
  public static final int SLOW_LOCK_WINDOW = 32;
  public static final int FAST_LOCK_EXTENSION = 2;
  public static final UInt64 INFINITE_TIME_MS = UInt64.MAX_VALUE;

  // PQ layer
  public static final int AGGREGATORS_PER_COMMITTEE = 4;
  public static final Bytes XMSS_DEPOSIT_PREFIX = Bytes.wrap(new byte[16]);
  public static final byte LEGACY_XMSS_PUBKEY_DOMAIN = 0x00;
  public static final byte LEGACY_VRF_ROOT_DOMAIN = 0x01;
}
