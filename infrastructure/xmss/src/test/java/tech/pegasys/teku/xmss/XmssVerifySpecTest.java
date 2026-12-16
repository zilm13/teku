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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import java.io.InputStream;
import org.apache.tuweni.bytes.Bytes;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The spec's {@code xmss/verify} cases (consensus-specs tests/formats/xmss/verify.md): xmss_verify
 * of one public key, message and signature. Each {@code xmss_verify/<case>/data.yaml} is copied
 * unchanged from the vectors consensus-specs pq-orbit eda0e51e generates, {@code
 * tests/general/pq/xmss/verify/xmss/<case>/data.yaml}, until the reference tests run them. A
 * signature of another length does not decode to an XMSSSignature, so it does not verify.
 */
class XmssVerifySpecTest {

  @ParameterizedTest(name = "{0}")
  @ValueSource(
      strings = {
        "xmss_verify_valid_first_leaf",
        "xmss_verify_valid_middle_leaf",
        "xmss_verify_valid_last_leaf",
        "xmss_verify_invalid_wrong_pubkey",
        "xmss_verify_invalid_wrong_message",
        "xmss_verify_invalid_flipped_signature_byte",
        "xmss_verify_invalid_leaf_beyond_key",
        "xmss_verify_invalid_wrong_length"
      })
  void shouldVerifyAsTheSpec(final String name) throws Exception {
    final JsonNode data = readYaml("xmss_verify/" + name + "/data.yaml");
    final JsonNode input = data.get("input");
    final XmssPublicKey publicKey = XmssPublicKey.fromHexString(input.get("pubkey").asText());
    final Bytes message = Bytes.fromHexString(input.get("message").asText());
    final Bytes signature = Bytes.fromHexString(input.get("signature").asText());

    final boolean verified =
        signature.size() == XmssConstants.SIGNATURE_SIZE
            && Xmss.verify(publicKey, message, XmssSignature.fromBytes(signature));

    assertThat(verified).isEqualTo(data.get("output").asBoolean());
  }

  private static JsonNode readYaml(final String resource) throws Exception {
    try (InputStream in = XmssVerifySpecTest.class.getResourceAsStream(resource)) {
      return new ObjectMapper(new YAMLFactory()).readTree(in);
    }
  }
}
