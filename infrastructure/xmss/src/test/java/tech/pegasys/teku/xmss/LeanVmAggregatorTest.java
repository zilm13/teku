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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.apache.tuweni.bytes.Bytes;
import org.apache.tuweni.bytes.Bytes32;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import tech.pegasys.teku.infrastructure.unsigned.UInt64;
import tech.pegasys.teku.xmss.XmssAggregator.Claim;
import tech.pegasys.teku.xmss.XmssAggregator.ProofOfClaims;
import tech.pegasys.teku.xmss.XmssAggregator.SignedClaim;

/** Proves, merges and verifies with the real leanVM, inside the test's process. */
class LeanVmAggregatorTest {

  private static final Bytes32 MESSAGE = Bytes32.fromHexString("0x" + "ab".repeat(32));
  private static final Bytes32 OTHER_MESSAGE = Bytes32.fromHexString("0x" + "cd".repeat(32));

  // Made once
  private static LeanVmAggregator leanVm;
  private static List<SignedClaim> signedMessage;
  private static List<SignedClaim> signedOtherMessage;
  private static List<SignedClaim> signedSeventeenMessages;
  private static Bytes proofOfMessage;
  private static Bytes proofOfOtherMessage;

  @BeforeAll
  static void signAndProve() {
    leanVm = LeanVmAggregator.start(0);
    final List<XmssSigningKey> keys =
        Stream.of("01", "02")
            .parallel()
            .map(seed -> XmssSecretKey.fromBytes(Bytes32.fromHexString("0x" + seed.repeat(32))))
            .map(key -> Xmss.loadSigningKey(key, UInt64.ZERO, UInt64.valueOf(63)))
            .toList();
    try {
      signedMessage = keys.stream().map(key -> sign(key, 0, MESSAGE)).toList();
      signedOtherMessage = keys.stream().map(key -> sign(key, 1, OTHER_MESSAGE)).toList();
      signedSeventeenMessages =
          IntStream.range(0, 17)
              .mapToObj(i -> sign(keys.getFirst(), 2 + i, Bytes32.leftPad(Bytes.of(i))))
              .toList();
    } finally {
      keys.forEach(XmssSigningKey::close);
    }
    proofOfMessage = leanVm.prove(signedMessage);
    proofOfOtherMessage = leanVm.prove(signedOtherMessage);
  }

  @Test
  void shouldProveAndVerifyFourSignatures() {
    final List<SignedClaim> signed = concat(signedMessage, signedOtherMessage);

    final Bytes proof = leanVm.prove(signed);

    assertThat(leanVm.verify(claimsOf(signed), proof)).isTrue();
  }

  @Test
  void proofIsOfTheSetOfItsClaims() {
    final List<Claim> claims = claimsOf(signedMessage);

    assertThat(leanVm.verify(claims, proofOfMessage)).isTrue();
    // Order and repeats do not matter
    assertThat(leanVm.verify(List.of(claims.get(1), claims.get(0), claims.get(1)), proofOfMessage))
        .isTrue();
  }

  @Test
  void proofDoesNotVerifyAgainstOtherClaims() {
    final List<Claim> claims = claimsOf(signedMessage);
    final List<Claim> otherClaims = claimsOf(signedOtherMessage);

    assertThat(leanVm.verify(List.of(claims.get(0)), proofOfMessage)).isFalse();
    assertThat(leanVm.verify(concat(claims, otherClaims), proofOfMessage)).isFalse();
    assertThat(leanVm.verify(otherClaims, proofOfMessage)).isFalse();
  }

  @Test
  void bytesThatAreNotAProofDoNotVerify() {
    final List<Claim> claims = claimsOf(signedMessage);

    assertThat(leanVm.verify(claims, Bytes.EMPTY)).isFalse();
    assertThat(leanVm.verify(claims, Bytes.fromHexString("0x" + "5a".repeat(1000)))).isFalse();
    assertThat(leanVm.verify(claims, proofOfMessage.slice(0, proofOfMessage.size() / 2))).isFalse();
  }

  @Test
  void noClaimsNeedAnEmptyProof() {
    assertThat(leanVm.verify(List.of(), Bytes.EMPTY)).isTrue();
    assertThat(leanVm.verify(List.of(), proofOfMessage)).isFalse();
  }

  @Test
  void provingNothingGivesAnEmptyProof() {
    assertThat(leanVm.prove(List.of())).isEqualTo(Bytes.EMPTY);
  }

  @Test
  void proveTakesOneSignatureForEachClaim() {
    final Bytes proof = leanVm.prove(concat(signedMessage, signedMessage));

    assertThat(leanVm.verify(claimsOf(signedMessage), proof)).isTrue();
  }

  @Test
  void proveFailsForASignatureThatDoesNotSignItsClaim() {
    final SignedClaim signed = signedMessage.getFirst();
    final SignedClaim wrongMessage =
        new SignedClaim(new Claim(signed.claim().publicKey(), OTHER_MESSAGE), signed.signature());

    assertThatThrownBy(() -> leanVm.prove(List.of(wrongMessage)))
        .isInstanceOf(XmssAggregationException.class);
  }

  @Test
  void mergeProvesTheUnionOfItsChildren() {
    final List<Claim> claims = claimsOf(signedMessage);
    final List<Claim> otherClaims = claimsOf(signedOtherMessage);

    final Bytes merged =
        leanVm.merge(
            List.of(
                new ProofOfClaims(claims, proofOfMessage),
                new ProofOfClaims(otherClaims, proofOfOtherMessage)));

    assertThat(leanVm.verify(concat(claims, otherClaims), merged)).isTrue();
    assertThat(leanVm.verify(claims, merged)).isFalse();
  }

  @Test
  void mergeFoldsMoreChildrenThanLeanVmTakesAtOnce() {
    final List<ProofOfClaims> children =
        signedSeventeenMessages.stream()
            .map(
                signed -> new ProofOfClaims(List.of(signed.claim()), leanVm.prove(List.of(signed))))
            .toList();
    assertThat(children).hasSizeGreaterThan(LeanVmAggregator.MAX_CHILDREN_PER_AGGREGATE);

    final Bytes merged = leanVm.merge(children);

    final List<Claim> claims = claimsOf(signedSeventeenMessages);
    assertThat(leanVm.verify(claims, merged)).isTrue();
    assertThat(leanVm.verify(claims.subList(0, claims.size() - 1), merged)).isFalse();
  }

  @Test
  void mergeVerifiesASingleChild() {
    final List<Claim> claims = claimsOf(signedMessage);

    assertThat(leanVm.merge(List.of(new ProofOfClaims(claims, proofOfMessage))))
        .isEqualTo(proofOfMessage);
    assertThatThrownBy(() -> leanVm.merge(List.of(new ProofOfClaims(claims, proofOfOtherMessage))))
        .isInstanceOf(XmssAggregationException.class);
  }

  @Test
  void mergeSkipsChildrenWithoutClaims() {
    final ProofOfClaims child = new ProofOfClaims(claimsOf(signedMessage), proofOfMessage);
    final ProofOfClaims noClaims = new ProofOfClaims(List.of(), Bytes.EMPTY);

    assertThat(leanVm.merge(List.of(noClaims, child))).isEqualTo(proofOfMessage);
    assertThat(leanVm.merge(List.of(noClaims))).isEqualTo(Bytes.EMPTY);
    assertThat(leanVm.merge(List.of())).isEqualTo(Bytes.EMPTY);
    assertThatThrownBy(
            () -> leanVm.merge(List.of(child, new ProofOfClaims(List.of(), proofOfMessage))))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void mergeFailsForAChildThatDoesNotProveItsClaims() {
    final ProofOfClaims child = new ProofOfClaims(claimsOf(signedMessage), proofOfMessage);
    final ProofOfClaims wrongProof =
        new ProofOfClaims(claimsOf(signedOtherMessage), proofOfMessage);

    assertThatThrownBy(() -> leanVm.merge(List.of(child, wrongProof)))
        .isInstanceOf(XmssAggregationException.class);
  }

  @Test
  void startRefusesAThreadCountItCannotHonour() {
    // More threads than the machine has, and another count than the prover already runs with
    assertThatThrownBy(() -> LeanVmAggregator.start(Integer.MAX_VALUE))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> LeanVmAggregator.start(1))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void protocolVersionIsTheOneTheNetworkRuns() {
    // Nodes on another version reject these proofs, so a change here is a network upgrade
    assertThat(LeanVmAggregator.protocolVersion()).isEqualTo(5);
  }

  private static SignedClaim sign(
      final XmssSigningKey key, final long leaf, final Bytes32 message) {
    return new SignedClaim(
        new Claim(key.getPublicKey(), message), key.sign(UInt64.valueOf(leaf), message));
  }

  private static List<Claim> claimsOf(final List<SignedClaim> signedClaims) {
    return signedClaims.stream().map(SignedClaim::claim).toList();
  }

  private static <T> List<T> concat(final List<T> first, final List<T> second) {
    return Stream.concat(first.stream(), second.stream()).toList();
  }
}
