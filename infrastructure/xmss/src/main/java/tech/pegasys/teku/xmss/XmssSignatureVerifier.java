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

package tech.pegasys.teku.xmss;

import org.apache.tuweni.bytes.Bytes32;
import tech.pegasys.teku.infrastructure.unsigned.UInt64;

/** How leanXMSS signatures are checked. Whoever checks them is given one of these. */
@FunctionalInterface
public interface XmssSignatureVerifier {

  XmssSignatureVerifier LEAN_XMSS = Xmss::verify;

  /** Accepts every signature, as the spec does while XMSS is inactive. */
  XmssSignatureVerifier NOOP = (publicKey, leafIndex, message, signature) -> true;

  /** True only if {@code signature} signs {@code message} at {@code leafIndex}. */
  boolean verify(
      XmssPublicKey publicKey, UInt64 leafIndex, Bytes32 message, XmssSignature signature);
}
