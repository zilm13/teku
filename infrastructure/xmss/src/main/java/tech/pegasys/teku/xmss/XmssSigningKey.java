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

import org.apache.tuweni.bytes.Bytes;
import org.apache.tuweni.bytes.Bytes32;
import tech.pegasys.teku.infrastructure.unsigned.UInt64;

/**
 * A leanXMSS key loaded into the native library, ready to sign. Loading builds the key's top tree,
 * and signing builds the bottom tree of its leaf unless the key still holds it. Both are slow, so
 * keep one open per key and close it when done.
 *
 * <p>It signs at whatever leaf it is given. Two different messages signed at one leaf let anyone
 * forge there, so the caller must record a leaf as used before publishing its signature.
 *
 * <p>Safe to share between threads: calls do not wait for each other.
 */
public final class XmssSigningKey implements AutoCloseable {

  // A key's 2^32 leaves are split into 2^16 bottom trees
  public static final long BOTTOM_TREE_LEAVES = 1L << 16;

  private final org.ethereum.leanpq.XmssSecretKey key;
  private final XmssPublicKey publicKey;

  XmssSigningKey(final XmssSecretKey secretKey) {
    this.key = org.ethereum.leanpq.XmssSecretKey.fromSeed(secretKey.toBytes().toArray());
    this.publicKey = XmssPublicKey.fromBytes(Bytes.wrap(key.publicKey()));
  }

  public static long bottomTreeOf(final UInt64 leafIndex) {
    return leafIndex.longValue() / BOTTOM_TREE_LEAVES;
  }

  public static UInt64 firstLeafOfBottomTree(final long bottomTree) {
    return UInt64.valueOf(bottomTree * BOTTOM_TREE_LEAVES);
  }

  public XmssPublicKey getPublicKey() {
    return publicKey;
  }

  /** Builds the bottom tree of {@code leafIndex} now, so a later {@link #sign} in it is fast. */
  public void prepare(final UInt64 leafIndex) {
    key.prepare(checkedLeafIndex(leafIndex));
  }

  public XmssSignature sign(final UInt64 leafIndex, final Bytes32 message) {
    final long leaf = checkedLeafIndex(leafIndex);
    return XmssSignature.fromBytes(Bytes.wrap(key.sign(message.toArray(), leaf)));
  }

  @Override
  public void close() {
    key.close();
  }

  // A leaf index is a uint32
  private static long checkedLeafIndex(final UInt64 leafIndex) {
    checkArgument(
        leafIndex.isLessThanOrEqualTo(XmssConstants.MAX_LEAF_INDEX),
        "XMSS leaf index %s is above %s",
        leafIndex,
        XmssConstants.MAX_LEAF_INDEX);
    return leafIndex.longValue();
  }
}
