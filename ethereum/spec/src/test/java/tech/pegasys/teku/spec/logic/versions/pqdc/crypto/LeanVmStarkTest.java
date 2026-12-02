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

import java.util.ArrayList;
import java.util.List;
import org.apache.tuweni.bytes.Bytes;
import org.apache.tuweni.bytes.Bytes32;
import org.junit.jupiter.api.Test;
import tech.pegasys.teku.infrastructure.unsigned.UInt64;
import tech.pegasys.teku.spec.logic.versions.pqdc.crypto.StarkBackend.ProvenStatements;
import tech.pegasys.teku.spec.logic.versions.pqdc.crypto.StarkBackend.SignedStatement;
import tech.pegasys.teku.xmss.XmssAggregator;
import tech.pegasys.teku.xmss.XmssAggregator.Claim;
import tech.pegasys.teku.xmss.XmssAggregator.ProofOfClaims;
import tech.pegasys.teku.xmss.XmssAggregator.SignedClaim;
import tech.pegasys.teku.xmss.XmssPublicKey;
import tech.pegasys.teku.xmss.XmssSignature;

/** How statements become leanVM claims, over an aggregator that records what it is given. */
class LeanVmStarkTest {

  private static final XmssPublicKey KEY_A = XmssPublicKey.fromBytes(Bytes32.leftPad(Bytes.of(1)));
  private static final XmssPublicKey KEY_B = XmssPublicKey.fromBytes(Bytes32.leftPad(Bytes.of(2)));
  private static final Bytes32 MESSAGE_1 = Bytes32.leftPad(Bytes.of(0x11));
  private static final Bytes32 MESSAGE_2 = Bytes32.leftPad(Bytes.of(0x22));
  private static final Bytes PROOF = Bytes.fromHexString("0x5afe");

  private final RecordingAggregator aggregator = new RecordingAggregator();
  private final StarkBackend stark = StarkBackend.leanVm(aggregator);

  @Test
  void provesOneClaimForEachPublicKeyWithItsSignature() {
    final XmssSignature signatureA = XmssSignature.stub(UInt64.valueOf(7));
    final XmssSignature signatureB = XmssSignature.stub(UInt64.valueOf(8));

    final Bytes proof =
        stark.proveAggregates(
            List.of(
                new SignedStatement(
                    statement(MESSAGE_1, KEY_A, KEY_B), List.of(signatureA, signatureB)),
                new SignedStatement(statement(MESSAGE_2, KEY_A), List.of(signatureB))));

    assertThat(proof).isEqualTo(PROOF);
    // The statement's leaf is not part of a claim
    assertThat(aggregator.proved)
        .containsExactly(
            new SignedClaim(new Claim(KEY_A, MESSAGE_1), signatureA),
            new SignedClaim(new Claim(KEY_B, MESSAGE_1), signatureB),
            new SignedClaim(new Claim(KEY_A, MESSAGE_2), signatureB));
  }

  @Test
  void mergesEachProofWithTheClaimsOfItsStatements() {
    final Bytes proof1 = Bytes.fromHexString("0x1111");
    final Bytes proof2 = Bytes.fromHexString("0x2222");

    final Bytes merged =
        stark.mergeProofs(
            List.of(
                new ProvenStatements(List.of(statement(MESSAGE_1, KEY_A)), proof1),
                new ProvenStatements(
                    List.of(statement(MESSAGE_2, KEY_A, KEY_B), statement(MESSAGE_1, KEY_B)),
                    proof2),
                new ProvenStatements(List.of(), Bytes.EMPTY)));

    assertThat(merged).isEqualTo(PROOF);
    assertThat(aggregator.merged)
        .containsExactly(
            new ProofOfClaims(List.of(new Claim(KEY_A, MESSAGE_1)), proof1),
            new ProofOfClaims(
                List.of(
                    new Claim(KEY_A, MESSAGE_2),
                    new Claim(KEY_B, MESSAGE_2),
                    new Claim(KEY_B, MESSAGE_1)),
                proof2),
            new ProofOfClaims(List.of(), Bytes.EMPTY));
  }

  @Test
  void verifiesAProofAgainstTheClaimsOfTheStatements() {
    final List<XmssAggregateStatement> statements =
        List.of(statement(MESSAGE_1, KEY_A), statement(MESSAGE_2, KEY_B));

    assertThat(stark.verifyAggregates(statements, PROOF)).isTrue();
    assertThat(aggregator.verified)
        .containsExactly(new Claim(KEY_A, MESSAGE_1), new Claim(KEY_B, MESSAGE_2));
    assertThat(stark.verifyAggregates(statements, Bytes.fromHexString("0xbad0"))).isFalse();
  }

  private static XmssAggregateStatement statement(
      final Bytes32 message, final XmssPublicKey... keys) {
    return new XmssAggregateStatement(List.of(keys), UInt64.valueOf(7), message);
  }

  private static class RecordingAggregator implements XmssAggregator {
    final List<SignedClaim> proved = new ArrayList<>();
    final List<ProofOfClaims> merged = new ArrayList<>();
    final List<Claim> verified = new ArrayList<>();

    @Override
    public Bytes prove(final List<SignedClaim> signedClaims) {
      proved.addAll(signedClaims);
      return PROOF;
    }

    @Override
    public Bytes merge(final List<ProofOfClaims> children) {
      merged.addAll(children);
      return PROOF;
    }

    @Override
    public boolean verify(final List<Claim> claims, final Bytes proof) {
      verified.addAll(claims);
      return proof.equals(PROOF);
    }
  }
}
