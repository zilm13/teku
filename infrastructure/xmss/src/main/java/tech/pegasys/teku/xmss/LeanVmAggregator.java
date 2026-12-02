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

import static com.google.common.base.Preconditions.checkArgument;

import com.google.common.collect.Lists;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.tuweni.bytes.Bytes;
import org.ethereum.leanpq.Aggregate;
import org.ethereum.leanpq.LeanPq;
import org.ethereum.leanpq.LeanPqException;
import org.ethereum.leanpq.SignatureClaim;
import org.ethereum.leanpq.SignedMessage;

/**
 * Aggregate proofs from leanVM, which proves and verifies inside this process, as the leanVM branch
 * of the spec's {@code stark.py} does.
 *
 * <p>Proving runs one proof at a time, on the prover's own threads. Verifying runs on the calling
 * thread and is much faster. Every method blocks.
 *
 * <p>A proof verifies only where {@link #protocolVersion()} is the same.
 */
public final class LeanVmAggregator implements XmssAggregator {

  private static final Logger LOG = LogManager.getLogger();

  // The most proofs leanVM merges at a time
  public static final int MAX_CHILDREN_PER_AGGREGATE = 16;

  private LeanVmAggregator() {}

  /**
   * Starts leanVM's prover with {@code threads} threads (0: one per core). It runs until the
   * process exits, and its thread count cannot change.
   *
   * @throws IllegalArgumentException if the machine has fewer threads, or the prover already runs
   *     with another count
   */
  public static LeanVmAggregator start(final int threads) {
    try {
      LeanPq.setup(threads);
    } catch (final LeanPqException e) {
      throw new IllegalArgumentException("Unable to start leanVM: " + e.getMessage(), e);
    }
    LOG.info(
        "Started leanVM, protocol version {}, proving with {}",
        protocolVersion(),
        threads == 0 ? "one thread per core" : threads + " threads");
    return new LeanVmAggregator();
  }

  public static int protocolVersion() {
    return LeanPq.protocolVersion();
  }

  @Override
  public Bytes prove(final List<SignedClaim> signedClaims) {
    // A proof is of a set of claims, so one signature for each is enough
    final Map<Claim, XmssSignature> signatures = new LinkedHashMap<>();
    signedClaims.forEach(signed -> signatures.put(signed.claim(), signed.signature()));
    if (signatures.isEmpty()) {
      return Bytes.EMPTY;
    }
    final List<SignedMessage> signedMessages = new ArrayList<>();
    signatures.forEach(
        (claim, signature) ->
            signedMessages.add(
                new SignedMessage(
                    claim.publicKey().toBytes().toArrayUnsafe(),
                    claim.message().toArrayUnsafe(),
                    signature.toBytes().toArrayUnsafe())));
    try (Aggregate aggregate = LeanPq.aggregate(List.of(), signedMessages, List.of())) {
      return Bytes.wrap(aggregate.toBytes());
    } catch (final LeanPqException e) {
      throw new XmssAggregationException("leanVM failed to prove: " + e.getMessage(), e);
    }
  }

  @Override
  public Bytes merge(final List<ProofOfClaims> children) {
    final List<Aggregate> opened = new ArrayList<>();
    try {
      List<Aggregate> level = new ArrayList<>();
      for (final ProofOfClaims child : children) {
        if (child.claims().isEmpty()) {
          checkArgument(child.proof().isEmpty(), "A proof of no claims must be empty");
          continue;
        }
        // Verifies the child against its claims
        final Aggregate aggregate =
            Aggregate.fromBytes(
                child.proof().toArrayUnsafe(), toSignatureClaims(child.claims()), List.of());
        opened.add(aggregate);
        level.add(aggregate);
      }
      if (level.isEmpty()) {
        return Bytes.EMPTY;
      }
      while (level.size() > 1) {
        final List<Aggregate> nextLevel = new ArrayList<>();
        for (final List<Aggregate> chunk : Lists.partition(level, MAX_CHILDREN_PER_AGGREGATE)) {
          if (chunk.size() == 1) {
            nextLevel.add(chunk.getFirst());
            continue;
          }
          final Aggregate merged = LeanPq.aggregate(chunk, List.of(), List.of());
          opened.add(merged);
          nextLevel.add(merged);
          chunk.forEach(Aggregate::close);
        }
        level = nextLevel;
      }
      return Bytes.wrap(level.getFirst().toBytes());
    } catch (final LeanPqException e) {
      throw new XmssAggregationException("leanVM failed to merge: " + e.getMessage(), e);
    } finally {
      opened.forEach(Aggregate::close);
    }
  }

  @Override
  public boolean verify(final List<Claim> claims, final Bytes proof) {
    if (claims.isEmpty()) {
      return proof.isEmpty();
    }
    try (Aggregate ignored =
        Aggregate.fromBytes(proof.toArrayUnsafe(), toSignatureClaims(claims), List.of())) {
      return true;
    } catch (final LeanPqException e) {
      LOG.debug("leanVM proof of {} claims does not verify: {}", claims.size(), e.getMessage());
      return false;
    }
  }

  private static List<SignatureClaim> toSignatureClaims(final List<Claim> claims) {
    return claims.stream()
        .map(
            claim ->
                new SignatureClaim(
                    claim.publicKey().toBytes().toArrayUnsafe(), claim.message().toArrayUnsafe()))
        .toList();
  }
}
