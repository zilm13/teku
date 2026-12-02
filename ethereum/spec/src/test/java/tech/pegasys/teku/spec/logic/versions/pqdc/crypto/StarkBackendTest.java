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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import org.apache.tuweni.bytes.Bytes;
import org.apache.tuweni.bytes.Bytes32;
import org.junit.jupiter.api.Test;
import tech.pegasys.teku.infrastructure.unsigned.UInt64;
import tech.pegasys.teku.spec.logic.versions.pqdc.crypto.StarkBackend.ProvenStatements;
import tech.pegasys.teku.spec.logic.versions.pqdc.crypto.StarkBackend.SignedStatement;
import tech.pegasys.teku.xmss.XmssConstants;
import tech.pegasys.teku.xmss.XmssPublicKey;
import tech.pegasys.teku.xmss.XmssSignature;
import tech.pegasys.teku.xmss.XmssSignatureVerifier;

/** The no-op backend, and the concatenation stand-in over a fake signature check. */
class StarkBackendTest {

  private final XmssAggregateStatement statement1 =
      new XmssAggregateStatement(List.of(key(1), key(2)), UInt64.valueOf(5), message(0x0a));
  private final XmssAggregateStatement statement2 =
      new XmssAggregateStatement(List.of(key(3)), UInt64.valueOf(6), message(0x0b));
  private final List<XmssAggregateStatement> statements = List.of(statement1, statement2);

  private final List<String> verified = new ArrayList<>();

  // Accepts a signature whose first byte is the last byte of the public key
  private final XmssSignatureVerifier signatureVerifier =
      (publicKey, leafIndex, message, signature) -> {
        final byte key = publicKey.toBytes().get(31);
        verified.add(key + " at " + leafIndex + " signs " + message.get(31));
        return signature.toBytes().get(0) == key;
      };

  private final StarkBackend standIn = StarkBackend.concatenated(signatureVerifier);

  @Test
  void standInProofIsTheSignaturesInOrder() {
    final Bytes proof =
        standIn.proveAggregates(
            List.of(
                new SignedStatement(statement1, List.of(signature(1), signature(2))),
                new SignedStatement(statement2, List.of(signature(3)))));

    assertThat(proof).isEqualTo(proofOf(1, 2, 3));
    assertThat(standIn.proveAggregates(List.of())).isEqualTo(Bytes.EMPTY);
  }

  @Test
  void standInMergeIsTheProofsInOrder() {
    final Bytes merged =
        standIn.mergeProofs(
            List.of(
                new ProvenStatements(List.of(statement1), proofOf(1, 2)),
                new ProvenStatements(List.of(statement2), proofOf(3))));

    assertThat(merged).isEqualTo(proofOf(1, 2, 3));
    assertThat(standIn.mergeProofs(List.of())).isEqualTo(Bytes.EMPTY);
  }

  @Test
  void standInChecksEachSignatureAgainstItsStatement() {
    assertThat(standIn.verifyAggregates(statements, proofOf(1, 2, 3))).isTrue();
    assertThat(verified).containsExactly("1 at 5 signs 10", "2 at 5 signs 10", "3 at 6 signs 11");
  }

  @Test
  void standInRejectsASignatureOutOfOrder() {
    assertThat(standIn.verifyAggregates(statements, proofOf(2, 1, 3))).isFalse();
  }

  @Test
  void standInRejectsAShortOrOverlongProof() {
    assertThat(standIn.verifyAggregates(statements, proofOf(1, 2))).isFalse();
    final Bytes proof = proofOf(1, 2, 3);
    assertThat(standIn.verifyAggregates(statements, proof.slice(0, proof.size() - 1))).isFalse();
    assertThat(standIn.verifyAggregates(statements, proofOf(1, 2, 3, 3))).isFalse();
    assertThat(
            standIn.verifyAggregates(statements, Bytes.concatenate(proofOf(1, 2, 3), Bytes.of(0))))
        .isFalse();
  }

  @Test
  void standInNeedsAnEmptyProofForNoStatements() {
    assertThat(standIn.verifyAggregates(List.of(), Bytes.EMPTY)).isTrue();
    assertThat(standIn.verifyAggregates(List.of(), proofOf(1))).isFalse();
  }

  @Test
  void noopProvesNothingAndAcceptsEverything() {
    final StarkBackend noop = StarkBackend.NOOP;

    assertThat(
            noop.proveAggregates(List.of(new SignedStatement(statement2, List.of(signature(3))))))
        .isEqualTo(Bytes.EMPTY);
    assertThat(noop.mergeProofs(List.of(new ProvenStatements(List.of(statement2), proofOf(3)))))
        .isEqualTo(Bytes.EMPTY);
    assertThat(noop.verifyAggregates(statements, Bytes.EMPTY)).isTrue();
    assertThat(noop.verifyAggregates(statements, Bytes.fromHexString("0x5a5a"))).isTrue();
  }

  @Test
  void signedStatementNeedsASignatureForEachPublicKey() {
    assertThatThrownBy(() -> new SignedStatement(statement1, List.of(signature(1))))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static XmssPublicKey key(final int lastByte) {
    return XmssPublicKey.fromBytes(Bytes32.leftPad(Bytes.of(lastByte)));
  }

  private static Bytes32 message(final int lastByte) {
    return Bytes32.leftPad(Bytes.of(lastByte));
  }

  private static XmssSignature signature(final int firstByte) {
    final byte[] signature = new byte[XmssConstants.SIGNATURE_SIZE];
    signature[0] = (byte) firstByte;
    return XmssSignature.fromBytes(Bytes.wrap(signature));
  }

  private static Bytes proofOf(final int... firstBytes) {
    final List<Bytes> signatures = new ArrayList<>();
    for (final int firstByte : firstBytes) {
      signatures.add(signature(firstByte).toBytes());
    }
    return Bytes.concatenate(signatures);
  }
}
