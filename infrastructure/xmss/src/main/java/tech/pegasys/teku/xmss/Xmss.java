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

import java.util.Optional;
import org.apache.tuweni.bytes.Bytes;
import org.apache.tuweni.bytes.Bytes32;
import org.ethereum.leanpq.LeanPq;
import org.ethereum.leanpq.LeanPqException;
import tech.pegasys.teku.infrastructure.unsigned.UInt64;

/** leanXMSS signing and verification, backed by leanVM through the lean-pq bindings. */
public final class Xmss {

  private Xmss() {}

  /** Loads {@code secretKey} for signing. The caller must close the returned key. */
  public static XmssSigningKey loadSigningKey(final XmssSecretKey secretKey) {
    return new XmssSigningKey(secretKey);
  }

  /**
   * Loads {@code secretKey} from a cache of its trees ({@link XmssSigningKey#cacheToBytes()}),
   * building none. Empty unless the cache is of this key and leads to {@code publicKey}, which must
   * come from a trusted source: the cache proves no more than that it fits that public key.
   */
  public static Optional<XmssSigningKey> loadSigningKey(
      final XmssSecretKey secretKey, final XmssPublicKey publicKey, final Bytes cache) {
    return XmssSigningKey.fromCache(secretKey, publicKey, cache);
  }

  /** Derives the public key of {@code secretKey}. This builds the key's top tree, so it is slow. */
  public static XmssPublicKey derivePublicKey(final XmssSecretKey secretKey) {
    try (XmssSigningKey signingKey = loadSigningKey(secretKey)) {
      return signingKey.getPublicKey();
    }
  }

  /** The spec's xmss_verify: the signature must be made at {@code leafIndex} and verify. */
  public static boolean verify(
      final XmssPublicKey publicKey,
      final UInt64 leafIndex,
      final Bytes32 message,
      final XmssSignature signature) {
    // leanVM verifies at the leaf the signature names, whichever the caller expects
    if (!signature.getLeafIndex().equals(leafIndex)) {
      return false;
    }
    try {
      return LeanPq.xmssVerify(
          publicKey.toBytes().toArrayUnsafe(),
          message.toArrayUnsafe(),
          signature.toBytes().toArrayUnsafe());
    } catch (final LeanPqException e) {
      return false;
    }
  }
}
