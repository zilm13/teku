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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import org.apache.tuweni.bytes.Bytes;
import org.apache.tuweni.bytes.Bytes32;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import tech.pegasys.teku.infrastructure.unsigned.UInt64;

/** Covers {@link Xmss} with the consensus-specs known answer (see {@code ethlib/README.md}). */
class XmssTest {

  private static XmssSecretKey secretKey;
  private static XmssPublicKey publicKey;
  private static UInt64 leafIndex;
  private static Bytes32 message;
  private static XmssSignature signature;
  // Shared by the tests: loading it builds the top tree
  private static XmssSigningKey signingKey;

  @BeforeAll
  static void loadKnownAnswer() throws Exception {
    final JsonNode kat;
    try (InputStream in = XmssTest.class.getResourceAsStream("xmss_kat.json")) {
      kat = new ObjectMapper().readTree(in);
    }
    secretKey = XmssSecretKey.fromBytes(Bytes.fromHexString(kat.get("seed").asText()));
    publicKey = XmssPublicKey.fromHexString(kat.get("pubkey").asText());
    leafIndex = UInt64.valueOf(kat.get("leaf_index").asLong());
    message = Bytes32.fromHexString(kat.get("message").asText());
    signature = XmssSignature.fromHexString(kat.get("signature").asText());
    signingKey = Xmss.loadSigningKey(secretKey);
  }

  @AfterAll
  static void closeSigningKey() {
    signingKey.close();
  }

  @Test
  void shouldMatchSpecKnownAnswer() {
    assertThat(signingKey.getPublicKey()).isEqualTo(publicKey);
    assertThat(signingKey.sign(leafIndex, message)).isEqualTo(signature);
    assertThat(signature.getLeafIndex()).isEqualTo(leafIndex);
    assertThat(Xmss.verify(publicKey, leafIndex, message, signature)).isTrue();
  }

  @Test
  void shouldRejectSignatureAtUnexpectedLeafIndex() {
    // The signature is valid, but carries a different leaf from the one the caller expects
    assertThat(Xmss.verify(publicKey, leafIndex.plus(1), message, signature)).isFalse();
  }

  @Test
  void shouldRejectWrongMessage() {
    final Bytes32 otherMessage = Bytes32.wrap(message.not());
    assertThat(Xmss.verify(publicKey, leafIndex, otherMessage, signature)).isFalse();
  }

  @Test
  void shouldRejectAnotherPublicKey() {
    final XmssPublicKey otherPublicKey = XmssPublicKey.fromBytes(publicKey.toBytes().not());
    assertThat(Xmss.verify(otherPublicKey, leafIndex, message, signature)).isFalse();
  }

  @Test
  void shouldRejectStubAndEmptySignatures() {
    assertThat(Xmss.verify(publicKey, leafIndex, message, XmssSignature.stub(leafIndex))).isFalse();
    assertThat(Xmss.verify(publicKey, UInt64.ZERO, message, XmssSignature.empty())).isFalse();
  }

  @Test
  void leanXmssVerifierShouldVerify() {
    final XmssSignatureVerifier verifier = XmssSignatureVerifier.LEAN_XMSS;
    assertThat(verifier.verify(publicKey, leafIndex, message, signature)).isTrue();
    assertThat(verifier.verify(publicKey, leafIndex.plus(1), message, signature)).isFalse();
  }

  @Test
  void noopVerifierShouldAcceptAnything() {
    final XmssSignatureVerifier verifier = XmssSignatureVerifier.NOOP;
    assertThat(verifier.verify(publicKey, leafIndex.plus(1), message, XmssSignature.empty()))
        .isTrue();
  }

  @Test
  void shouldSignAndVerifyAtAnotherLeaf() {
    final UInt64 otherLeaf = UInt64.valueOf(42);
    signingKey.prepare(otherLeaf);
    final XmssSignature otherSignature = signingKey.sign(otherLeaf, message);
    assertThat(otherSignature.getLeafIndex()).isEqualTo(otherLeaf);
    assertThat(Xmss.verify(publicKey, otherLeaf, message, otherSignature)).isTrue();
  }

  @Test
  void shouldSignTheSameFromSeveralThreads() throws Exception {
    final List<UInt64> leaves = List.of(UInt64.valueOf(7), UInt64.valueOf(8), UInt64.valueOf(9));
    final List<XmssSignature> expected = signAt(leaves);
    final UInt64 leafInSecondTree = XmssSigningKey.firstLeafOfBottomTree(1);

    final Queue<List<XmssSignature>> signed = new ConcurrentLinkedQueue<>();
    final List<Thread> threads = new ArrayList<>();
    // Builds the second bottom tree while the others sign in the first
    threads.add(new Thread(() -> signingKey.prepare(leafInSecondTree)));
    for (int i = 0; i < 4; i++) {
      threads.add(new Thread(() -> signed.add(signAt(leaves))));
    }
    threads.forEach(Thread::start);
    for (final Thread thread : threads) {
      thread.join();
    }

    assertThat(signed)
        .hasSize(4)
        .allSatisfy(signatures -> assertThat(signatures).isEqualTo(expected));
    final XmssSignature signatureInSecondTree = signingKey.sign(leafInSecondTree, message);
    assertThat(Xmss.verify(publicKey, leafInSecondTree, message, signatureInSecondTree)).isTrue();
  }

  @Test
  void shouldGroupLeavesIntoBottomTreesOf65536() {
    assertThat(XmssSigningKey.bottomTreeOf(UInt64.ZERO)).isZero();
    assertThat(XmssSigningKey.bottomTreeOf(UInt64.valueOf(65535))).isZero();
    assertThat(XmssSigningKey.bottomTreeOf(UInt64.valueOf(65536))).isEqualTo(1);
    assertThat(XmssSigningKey.bottomTreeOf(XmssConstants.MAX_LEAF_INDEX)).isEqualTo(65535);
    assertThat(XmssSigningKey.firstLeafOfBottomTree(0)).isEqualTo(UInt64.ZERO);
    assertThat(XmssSigningKey.firstLeafOfBottomTree(1)).isEqualTo(UInt64.valueOf(65536));
    assertThat(XmssSigningKey.firstLeafOfBottomTree(65535))
        .isEqualTo(XmssConstants.MAX_LEAF_INDEX.minus(65535));
  }

  @Test
  void shouldRejectLeafIndexAboveUint32() {
    final UInt64 tooHigh = XmssConstants.MAX_LEAF_INDEX.plus(1);
    assertThatThrownBy(() -> signingKey.sign(tooHigh, message))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> signingKey.prepare(tooHigh))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> signingKey.sign(UInt64.MAX_VALUE, message))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void shouldRefuseToSignOnceClosed() {
    final XmssSigningKey key = Xmss.loadSigningKey(secretKey);
    key.close();
    assertThatThrownBy(() -> key.sign(leafIndex, message))
        .isInstanceOf(IllegalStateException.class);
    assertThatThrownBy(() -> key.prepare(leafIndex)).isInstanceOf(IllegalStateException.class);
    // Closing again is harmless
    key.close();
  }

  private static List<XmssSignature> signAt(final List<UInt64> leaves) {
    return leaves.stream().map(leaf -> signingKey.sign(leaf, message)).toList();
  }
}
