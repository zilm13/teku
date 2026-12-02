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

package tech.pegasys.teku.spec.logic.versions.pqdc.crypto;

import static tech.pegasys.teku.xmss.XmssConstants.SIGNATURE_SIZE;

import java.util.List;
import org.apache.tuweni.bytes.Bytes;
import tech.pegasys.teku.xmss.XmssPublicKey;
import tech.pegasys.teku.xmss.XmssSignature;
import tech.pegasys.teku.xmss.XmssSignatureVerifier;

/**
 * The spec's concatenation stand-in: a proof is its signatures, in the order of the statements and
 * of each statement's public keys.
 */
final class ConcatenatedStark implements StarkBackend {

  private final XmssSignatureVerifier signatureVerifier;

  ConcatenatedStark(final XmssSignatureVerifier signatureVerifier) {
    this.signatureVerifier = signatureVerifier;
  }

  @Override
  public Bytes proveAggregates(final List<SignedStatement> signedStatements) {
    return Bytes.concatenate(
        signedStatements.stream()
            .flatMap(signed -> signed.signatures().stream())
            .map(XmssSignature::toBytes)
            .toList());
  }

  @Override
  public Bytes mergeProofs(final List<ProvenStatements> provenStatements) {
    return Bytes.concatenate(provenStatements.stream().map(ProvenStatements::proof).toList());
  }

  @Override
  public boolean verifyAggregates(
      final List<XmssAggregateStatement> statements, final Bytes proof) {
    int offset = 0;
    for (final XmssAggregateStatement statement : statements) {
      for (final XmssPublicKey pubkey : statement.pubkeys()) {
        if (proof.size() - offset < SIGNATURE_SIZE) {
          return false;
        }
        final XmssSignature signature =
            XmssSignature.fromBytes(proof.slice(offset, SIGNATURE_SIZE));
        if (!signatureVerifier.verify(
            pubkey, statement.leafIndex(), statement.message(), signature)) {
          return false;
        }
        offset += SIGNATURE_SIZE;
      }
    }
    return offset == proof.size();
  }
}
