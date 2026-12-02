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

import java.util.ArrayList;
import java.util.List;
import org.apache.tuweni.bytes.Bytes;
import tech.pegasys.teku.xmss.XmssAggregator;
import tech.pegasys.teku.xmss.XmssAggregator.Claim;
import tech.pegasys.teku.xmss.XmssAggregator.ProofOfClaims;
import tech.pegasys.teku.xmss.XmssAggregator.SignedClaim;

/**
 * leanVM proofs. A statement becomes one claim for each of its public keys: the key and the
 * statement's message. The leaf is not part of a claim, so a proof shows that a key signed the
 * message, not at which leaf.
 */
final class LeanVmStark implements StarkBackend {

  private final XmssAggregator aggregator;

  LeanVmStark(final XmssAggregator aggregator) {
    this.aggregator = aggregator;
  }

  @Override
  public Bytes proveAggregates(final List<SignedStatement> signedStatements) {
    final List<SignedClaim> signedClaims = new ArrayList<>();
    for (final SignedStatement signed : signedStatements) {
      final XmssAggregateStatement statement = signed.statement();
      for (int i = 0; i < statement.pubkeys().size(); i++) {
        signedClaims.add(
            new SignedClaim(
                new Claim(statement.pubkeys().get(i), statement.message()),
                signed.signatures().get(i)));
      }
    }
    return aggregator.prove(signedClaims);
  }

  @Override
  public Bytes mergeProofs(final List<ProvenStatements> provenStatements) {
    return aggregator.merge(
        provenStatements.stream()
            .map(proven -> new ProofOfClaims(claims(proven.statements()), proven.proof()))
            .toList());
  }

  @Override
  public boolean verifyAggregates(
      final List<XmssAggregateStatement> statements, final Bytes proof) {
    return aggregator.verify(claims(statements), proof);
  }

  private static List<Claim> claims(final List<XmssAggregateStatement> statements) {
    return statements.stream()
        .flatMap(
            statement ->
                statement.pubkeys().stream().map(pubkey -> new Claim(pubkey, statement.message())))
        .toList();
  }
}
