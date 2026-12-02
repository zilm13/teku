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

import static com.google.common.base.Preconditions.checkArgument;

import java.util.List;
import org.apache.tuweni.bytes.Bytes;
import tech.pegasys.teku.xmss.XmssAggregator;
import tech.pegasys.teku.xmss.XmssSignature;
import tech.pegasys.teku.xmss.XmssSignatureVerifier;

/**
 * The spec's {@code stark.py}: the proofs of XMSS signatures that blocks and aggregates carry in
 * place of aggregate signatures. Whoever proves or verifies is given one of its three kinds.
 */
public interface StarkBackend {

  /** The spec while XMSS is inactive: it proves nothing and accepts every proof. */
  StarkBackend NOOP =
      new StarkBackend() {
        @Override
        public Bytes proveAggregates(final List<SignedStatement> signedStatements) {
          return Bytes.EMPTY;
        }

        @Override
        public Bytes mergeProofs(final List<ProvenStatements> provenStatements) {
          return Bytes.EMPTY;
        }

        @Override
        public boolean verifyAggregates(
            final List<XmssAggregateStatement> statements, final Bytes proof) {
          return true;
        }
      };

  /** The spec's stand-in for its tests: a proof is its signatures, one after another. */
  static StarkBackend concatenated(final XmssSignatureVerifier signatureVerifier) {
    return new ConcatenatedStark(signatureVerifier);
  }

  /** What a network runs: a proof is a leanVM aggregate. */
  static StarkBackend leanVm(final XmssAggregator aggregator) {
    return new LeanVmStark(aggregator);
  }

  /** stark_prove_aggregates: a proof of the signatures of each statement, in order. */
  Bytes proveAggregates(List<SignedStatement> signedStatements);

  /** stark_merge_proofs: one proof of the statements of all the proofs, in order. */
  Bytes mergeProofs(List<ProvenStatements> provenStatements);

  /**
   * stark_verify_aggregates: whether {@code proof} proves, for each public key of each statement, a
   * signature of the statement's message. Only the stand-in checks the leaf it was made at.
   */
  boolean verifyAggregates(List<XmssAggregateStatement> statements, Bytes proof);

  /** A statement with the signatures of its public keys, in their order. */
  record SignedStatement(XmssAggregateStatement statement, List<XmssSignature> signatures) {
    // A compact constructor cannot declare its parameters final
    @SuppressWarnings("MethodInputParametersMustBeFinal")
    public SignedStatement {
      checkArgument(
          statement.pubkeys().size() == signatures.size(),
          "A statement of %s public keys has %s signatures",
          statement.pubkeys().size(),
          signatures.size());
    }
  }

  /** A proof with the statements it proves. */
  record ProvenStatements(List<XmssAggregateStatement> statements, Bytes proof) {}
}
