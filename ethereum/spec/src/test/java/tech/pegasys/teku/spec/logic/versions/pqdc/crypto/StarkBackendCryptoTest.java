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

import java.util.List;
import java.util.stream.Stream;
import org.apache.tuweni.bytes.Bytes;
import org.apache.tuweni.bytes.Bytes32;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import tech.pegasys.teku.infrastructure.crypto.Hash;
import tech.pegasys.teku.infrastructure.unsigned.UInt64;
import tech.pegasys.teku.spec.logic.versions.pqdc.crypto.StarkBackend.ProvenStatements;
import tech.pegasys.teku.spec.logic.versions.pqdc.crypto.StarkBackend.SignedStatement;
import tech.pegasys.teku.xmss.LeanVmAggregator;
import tech.pegasys.teku.xmss.Xmss;
import tech.pegasys.teku.xmss.XmssSecretKey;
import tech.pegasys.teku.xmss.XmssSignatureVerifier;
import tech.pegasys.teku.xmss.XmssSigningKey;

/** The stand-in and leanVM over real leanXMSS signatures. */
class StarkBackendCryptoTest {

  private static final UInt64 LEAF_1 = UInt64.valueOf(3);
  private static final UInt64 LEAF_2 = UInt64.valueOf(4);

  private static final StarkBackend STAND_IN =
      StarkBackend.concatenated(XmssSignatureVerifier.LEAN_XMSS);
  private static StarkBackend leanVm;

  // Two keys sign the first statement, one of them the second
  private static SignedStatement signed1;
  private static SignedStatement signed2;
  private static XmssAggregateStatement statement1;
  private static XmssAggregateStatement statement2;

  @BeforeAll
  static void signStatements() {
    leanVm = StarkBackend.leanVm(LeanVmAggregator.start(0));
    final List<XmssSigningKey> keys =
        Stream.of("01", "02")
            .parallel()
            .map(seed -> XmssSecretKey.fromBytes(Bytes32.fromHexString("0x" + seed.repeat(32))))
            .map(Xmss::loadSigningKey)
            .toList();
    try {
      signed1 = sign(keys, LEAF_1, Bytes32.fromHexString("0x" + "ab".repeat(32)));
      signed2 = sign(keys.subList(0, 1), LEAF_2, Bytes32.fromHexString("0x" + "cd".repeat(32)));
    } finally {
      keys.forEach(XmssSigningKey::close);
    }
    statement1 = signed1.statement();
    statement2 = signed2.statement();
  }

  @Test
  void leanVmProofVerifiesAgainstItsStatements() {
    final Bytes proof = leanVm.proveAggregates(List.of(signed1, signed2));

    assertThat(leanVm.verifyAggregates(List.of(statement1, statement2), proof)).isTrue();
    // A proof is of the set of its claims
    assertThat(leanVm.verifyAggregates(List.of(statement2, statement1), proof)).isTrue();
    assertThat(leanVm.verifyAggregates(List.of(statement1), proof)).isFalse();
  }

  @Test
  void leanVmMergesProofsOfTheirStatements() {
    final Bytes merged =
        leanVm.mergeProofs(
            List.of(
                new ProvenStatements(List.of(statement1), leanVm.proveAggregates(List.of(signed1))),
                new ProvenStatements(
                    List.of(statement2), leanVm.proveAggregates(List.of(signed2)))));

    assertThat(leanVm.verifyAggregates(List.of(statement1, statement2), merged)).isTrue();
    assertThat(leanVm.verifyAggregates(List.of(statement1), merged)).isFalse();
  }

  @Test
  void standInProofVerifiesAgainstItsStatementsInOrder() {
    final Bytes proof = STAND_IN.proveAggregates(List.of(signed1, signed2));

    assertThat(STAND_IN.verifyAggregates(List.of(statement1, statement2), proof)).isTrue();
    assertThat(STAND_IN.verifyAggregates(List.of(statement2, statement1), proof)).isFalse();
    assertThat(STAND_IN.verifyAggregates(List.of(statement1), proof)).isFalse();
  }

  @Test
  void standInMergeEqualsTheProofOfAllStatements() {
    final Bytes merged =
        STAND_IN.mergeProofs(
            List.of(
                new ProvenStatements(
                    List.of(statement1), STAND_IN.proveAggregates(List.of(signed1))),
                new ProvenStatements(
                    List.of(statement2), STAND_IN.proveAggregates(List.of(signed2)))));

    assertThat(merged).isEqualTo(STAND_IN.proveAggregates(List.of(signed1, signed2)));
  }

  @Test
  void standInProofIsTheOneTheSpecMakes() {
    // stark.py's ProveAggregates for these seeds, leaves and messages, with leanVM off
    assertThat(Hash.sha256(STAND_IN.proveAggregates(List.of(signed1, signed2))))
        .isEqualTo(
            Bytes32.fromHexString(
                "0xdfa35581106ae3abc761505505d812310179e850c4064130a448f15e56d65d67"));
  }

  @Test
  void onlyTheStandInChecksTheLeafOfAStatement() {
    // The signatures were made at another leaf than the statement names
    final XmssAggregateStatement otherLeaf =
        new XmssAggregateStatement(statement1.pubkeys(), LEAF_1.plus(1), statement1.message());

    assertThat(
            STAND_IN.verifyAggregates(
                List.of(otherLeaf), STAND_IN.proveAggregates(List.of(signed1))))
        .isFalse();
    assertThat(
            leanVm.verifyAggregates(List.of(otherLeaf), leanVm.proveAggregates(List.of(signed1))))
        .isTrue();
  }

  private static SignedStatement sign(
      final List<XmssSigningKey> keys, final UInt64 leafIndex, final Bytes32 message) {
    return new SignedStatement(
        new XmssAggregateStatement(
            keys.stream().map(XmssSigningKey::getPublicKey).toList(), leafIndex, message),
        keys.stream().map(key -> key.sign(leafIndex, message)).toList());
  }
}
