# Plan: Pqdc, decoupled consensus on post-quantum signatures (EIP-8453)

A new fork after Heze, built from scratch on master. Genesis-start only, version 1.
Written 2026-12-01, revised the same day after three decisions. Nothing here is implemented yet.

- **Markers:** statements are read from the spec or the code unless marked **[inferred]** (my reasoning, not checked in code) or **[verify]** (check when the commit starts).
- **Sizes** are estimates of added lines, main plus tests. They exist to keep every commit under about 1,000 lines, not as commitments.

---

## 0. How to use this plan

Each entry in [section 7](#7-commit-plan) is one commit. Work them in order within a phase; the phase table says which phases can overlap.

**Rules for every commit**

1. Under about 1,000 added lines (`git diff --cached --shortstat`), tests included. If it grows past that, split at the seam the entry names. Test vectors and SSZ fixtures are data and do not count.
2. It contains the tests for what it adds. No commit lands logic with tests "to follow".
3. The branch compiles and the touched modules' tests pass after it. New logic is built standalone and switched on late (section 5.3), so every other milestone keeps working between commits.
4. `./gradlew spotlessApply` before calling it done, then the module tests.
5. Repository conventions apply: `final` parameters and locals, imports instead of qualified names, `SafeFuture` composition with no `.join()`/`.get()`, no `synchronized`, terse one-line comments, imperative commit subjects, no co-author trailer.
6. No `git commit` or `git push` without an explicit instruction: stage and stop.
7. A commit that ports code names its source (file and PR on `origin/pq-devnet-1`), so the review can diff the two. Ported code is re-read against the spec at the pinned commit before it is staged, not copied on trust.

**Decisions taken (2026-12-01)**

| # | Decision |
|---|---|
| 1 | **Start from scratch on master.** `pq-dc-yolo` stays where it is (`bda22420b4`). Anything on `origin/pq-devnet-1` may be reused, but only as small commits that go through review. Nothing is merged or cherry-picked wholesale. |
| 2 | **The fork is called Pqdc**: `SpecMilestone.PQDC`, class suffix `Pqdc`, packages `versions/pqdc`. |
| 3 | **Fork choice is new.** No protoarray underneath, no changes to `ForkChoice`. Its own block tree, store and service. |

**What follows from decision 1.** There is no EIP8483 milestone and no PQ milestone. Pqdc is one milestone that implements `specs/_features/eip8453/` together with everything it inherits from the PQ layer, in its final form. Parts of PQ that EIP-8453 replaces (slot-based attestations, beacon-committee aggregation, the PQ attestation pool) are never written.

**Still open** (each has a default in section 5; say so if you want another):

| # | Question | Default |
|---|---|---|
| a | Is block and state storage reused? | Yes. `RecentChainData`, `Store` and the database stay, reached through two small extracted interfaces (5.7). Only the fork choice is new. |
| b | Is the existing in-process validator client reused? | Yes, with new duties (5.10). |
| c | Execution request processing | Deferred to phase O. With a stub execution layer the request lists are always empty; version 1 rejects a block that carries any. |
| d | Validator keys for devnets | Derived from a mnemonic with ERC-8517, as pq-devnet-2 derives them (5.11, A8, J3). ERC-8519 keystores and the key-generation command are deferred to phase O. |

---

## 1. Sources and pins

| What | Where |
|---|---|
| Spec checkout | `/Users/work/projects/consensus-specs`, branch `dc-pq-yolo`, commit `3c1ea7b3a` (2026-12-07), on PQ `67c1688e9`. Before that `cfb6959e4` (2026-12-05): "Finished PQ-DC spec for genesis only variant" rebased from PQ `c8608e56d` onto PQ `fe2a31bd5`, plus one commit of fixes for the rebase. The plan was written against `9491e4a02`; 3.3 lists what each re-pin changed. |
| Rules | `specs/_features/eip8453/` (`beacon-chain.md`, `fork.md`, `fork-choice.md`, `fork-choice/{local-store,available-chain,finality-gadget}.md`, `p2p-interface.md`, `validator.md`, `optimistic-sync.md`, `weak-subjectivity.md`). It states only changes on top of `specs/_features/pq/`, which states changes on top of `specs/heze/`, which states changes on top of Gloas. |
| Also part of the spec | `configs/{mainnet,minimal}.yaml`, `presets/{mainnet,minimal}/{heze,pq,eip8453}.yaml`, `tests/core/pyspec/eth_consensus_specs/utils/{stark,xmss}.py` |
| Spec lineage | `GLOAS → HEZE → PQ → EIP8453` (`pysetup/md_doc_paths.py`). On this branch Heze is EIP-8015 (no eth1 data, no deposits in blocks), EIP-8365 (no new validators with BLS withdrawal credentials) and EIP-8483 (PQ registrations). It is not master's Heze (3.1). |
| Executable spec | `tests/core/pyspec/eth_consensus_specs/eip8453/{minimal,mainnet}.py` (10,330 lines, generated at `cfb6959e4`; `make pyspec` rebuilds). Run with `.venv/bin/python` in the spec checkout. Its SSZ library is now `eth-ssz-specs` 0.2.0: a container lists its fields with `model_fields`, and scripts serialize and hash through `spec.ssz_serialize` and `spec.hash_tree_root`. |
| Teku base | `master` at `bda22420b4`, which is where `pq-dc-yolo` is |
| Port source | `origin/pq-devnet-1` at `6e18e59686` (73 commits, +50,809 lines over master `7f945e8fc9`). Its PQ spec pin is `4c296784`; the spec here sits on PQ `67c1688e9`, so every port is checked against the newer text (differences in 3.3). |
| Second port source | `origin/pq-devnet-2` at `3ea8ded680`, for pq-devnet-2's crypto changes only (3.2). |
| Devnet targets | [pq-devnet-2](https://notes.ethereum.org/@ethpandaops/pq-devnet-2) as read on 2026-12-04: leanVM v0.19.2 (0.19.0 is compatible), key seeds by ERC-8517 at `c431c065`, keystores by ERC-8519 at `c3874cb5`, PQ spec `66f143ec`. That spec is 27 commits **behind** this plan's PQ base `fe2a31bd5`, and `py-lean-pq` is 0.19.0 at both. The devnet's spec still checks the leaf of a signature and still has the eth1 fields; this plan's does neither (3.3). After A10 the crypto library differs as well, so only the seed derivation (ERC-8517) and the keystore format (ERC-8519) are shared with the devnet: a PQ genesis state made for pq-devnet-2 has the older layout and cannot be this plan's genesis input (5.9). |
| Crypto | `io.github.crate-crypto:lean-pq` (Java 25 FFM over Rust leanVM, natives bundled). The code is on **0.22.0** (A10), the release of the spec's `py-lean-pq` since 2026-12-07; pq-devnet-2 runs 0.19.2 (A7). On 0.22.0 signatures are 1,556 bytes, a key is one tree of height 32, and `LeanPq.protocolVersion()` is 5 (1 on 0.19.2). Since A10, Pqdc's keys, signatures and proofs are not those of pq-devnet-2. `--enable-native-access=ALL-UNNAMED` is already in master's build. |
| Background reading | `docs/pq/pq-fork-plan.md` on the port source (`git show origin/pq-devnet-1:docs/pq/pq-fork-plan.md`): §2.2 on lean-pq's behaviour and measurements, §3 on how PQ maps to Teku. |

---

## 2. Scope

**In version 1**

- The network starts at genesis with EIP-8453 active (`fork.md`, "Genesis"). Every earlier fork epoch is 0.
- Execution layer stubbed (an `--ee-endpoint` starting with `unsafe-test-stub`).
- Beacon node and validator client in one process. No Beacon API.
- Real leanXMSS signatures and real leanVM aggregation.
- Rewards only: `FG_ATTESTER_PENALTY_WEIGHT` and `FG_PROPOSER_PENALTY_WEIGHT` are 0. The penalty arithmetic is still implemented as written, since it is the same code path with a zero weight.

**Not in version 1**

- Any live fork: `upgrade_to_pq`, `upgrade_store_to_eip8453`, `get_upgraded_state` for PQ states, the `pq.*` branches of the fork choice handlers, EIP-8483 registrations. `upgrade_to_eip8453` itself is needed, because genesis is defined through it.
- Legacy slashing of pre-fork attestations, and anything the spec marks *TODO*.
- Checkpoint sync and weak subjectivity. A node always starts from genesis.
- REST API, remote validator client, external signer, keymanager.
- Optimistic sync rules: with a stub execution layer every payload is valid.
- Sync committees, light client, voluntary exit and BLS-change operations: the fork removes them.

**Deferred to phase O** (specified, not needed for the first devnet): execution request processing, ERC-8519 keystores, the key-generation command, benchmarks.

**Refuse loudly rather than misbehave.** Each of these fails at startup with a clear message (commit L1): `EIP8453_FORK_EPOCH` other than 0 or far-future; a checkpoint-sync or non-genesis start on a Pqdc network; a remote validator client; the REST API enabled on a Pqdc network.

---

## 3. Starting point

### 3.1 Master today

- Milestones: `PHASE0 … FULU, GLOAS, HEZE`. Heze is Gloas plus inclusion-list schemas and config, EIP-8365's deposit rule in `EpochProcessorHeze`, and an upgrade that sets the fork version. It changes no state or block container. The spec has since taken inclusion lists (EIP-7805) out of Heze and put EIP-8015 in, which removes the eth1 fields; master (reference tests `v1.7.0-beta.5`) does not follow that yet. Pqdc takes its layouts from the spec, so it does not depend on when master's Heze changes.
- `ForkSchedule` needs milestones in order with non-decreasing epochs. Milestones at the same epoch are overshadowed by the later one, so "everything at epoch 0, Pqdc last" works. A network config that leaves an earlier fork epoch in the far future would be rejected, so Pqdc's config builder pulls earlier unscheduled forks to its own epoch (commit B2).
- SSZ: progressive containers with gaps, progressive lists, bit lists and byte lists exist. There is no `uint16` primitive.
- `Validator` is one concrete packed `Container8` with a BLS public key. `Builder` is one concrete class. `AttestationData` is one static five-field container shared by every fork.
- Signed containers (`SignedBeaconBlock`, `SignedBeaconBlockHeader`, `SignedExecutionPayloadBid`, `SignedExecutionPayloadEnvelope`, `SignedProposerPreferences`) hold a BLS signature.
- Fork choice: `ForkChoice` (1,600 lines) over protoarray. Only six main classes use `ForkChoice` directly (`BlockImporter`, `AttestationManager`, `DefaultExecutionPayloadManager`, `DefaultSyncService`, `BeaconChainController`, `BeaconChainControllerFacade`). Besides `ForkChoice`, only `Store`, `StoreBuilder`, `UpdatableStore` and `RecentChainData` name the concrete protoarray `ForkChoiceStrategy`; every other caller of `getForkChoiceStrategy()` (24 files use it) sees the `ReadOnlyForkChoiceStrategy` interface. The seam for a new fork choice is therefore narrow.
- Config loading rejects unknown keys unless told to ignore them. The spec's config files carry PQ and EIP-7805 keys that Pqdc does not use, one of them a list (`X_COMMITTEE_COUNTS: []`).
- About 55 main files read the state's Casper FFG finalized checkpoint, some 40 of them outside the spec module.
- 40 test classes run on "all milestones", and 19 more take their milestones from the enum. They must not pick up Pqdc before it can run them (commit B1).

### 3.2 What `origin/pq-devnet-1` offers

Line counts are at the branch tip, main / test. "Port" means: bring the file over in its own commit, rename `Pq` to `Pqdc` where it is fork-specific, and re-check it against the spec at `3c1ea7b3a`.

| Area | Source | Lines | Use |
|---|---|---|---|
| leanXMSS module | `infrastructure/xmss/**` (#11652, #11700, #11710, #11732, #11758) | 822 / 740, plus 47 vector files | Port as is (A1–A4) |
| Proof backend | `spec/logic/versions/pq/crypto/*`, `XmssAggregateStatement` | 482 / 377 | Port (A5) |
| VRF tree | `spec/signatures/xmss/{VrfKeccak,VrfTree,VrfProver,VrfLeafZeroState}` | 833 / 680 | Not ported: A6 wraps `lean-pq`'s VRF tree. `VrfLeafZeroState` only if J4 needs it |
| `Validator` and `Builder` as interfaces | #11656 | about 1,000 with the XMSS variants | Port (C1, C2, D1) |
| XMSS-signed wrappers | #11660, #11659: `SszXmssSignature`, `SszSignatures`, signed block, header, bid, envelope, preferences, `PayloadAttestationMessagePq` | about 500 / 250 | Port (C3) |
| Execution requests and preregistrations | #11657, parts of #11656 | about 870 / 300 | Port, with `expiry_epoch` (D2, D3) |
| PQ helpers | `MiscHelpersPq`, `PredicatesPq`, parts of `BeaconStateAccessorsPq` and `BeaconStateMutatorsPq` | about 740 | Port the legacy-key, VRF and deposit parts (E1, E9); the leaf computation goes to the signer (J2). The committee parts are replaced. |
| PQ block and epoch processing | `BlockProcessorPq`, `ExecutionPayloadVerifierPq`, `OperationSignatureVerifierPq`, `EpochProcessorPq` | about 770 | Port the signature, RANDAO, bid and deposit parts (E9, F1, F2) |
| Request processing | `ExecutionRequestsProcessorPq` | 350 | Deferred (O1–O3) |
| XMSS in gossip checks | #11677, #11679 | about 200 / 270 | Port into the new validators (M2, M3) |
| Block production | #11690, #11697 | about 150 / 200 | Port (I5, K6) |
| Leaf protection and signer | `XmssLeafRecord`, `LocalXmssLeafProtector`, `XmssLeafProtector`, `XmssLeafLayout`, `XmssSigner`, `LocalXmssSigner` | 820 / 706 | The per-leaf record and the layout are not ported: leaves come from a counter since 2026-12-07 (J1). The signer is rewritten for Pqdc's messages (J2) |
| Key loading for devnets | #11702, #11704, #11710, #11719, #11721, #11700 | about 1,500 / 1,700 | Port in parts (J3–J5). The derivation from BLS keys is replaced by `origin/pq-devnet-2`'s (below). |
| Keystore and key generation | #11675 | about 850 / 700 | Deferred (O5). Its keystore format is replaced by `origin/pq-devnet-2`'s (below). |
| Test keys and fixture | `PqTestKeys`, `pq_genesis_minimal.ssz` with its README | 180, 22 kB | Port the keys, updated to the spec helper's current shape (F10). The fixture is not ported: it has the PQ state layout from before the re-pin (D11, 6.3). |
| **Not ported** | EIP8483 and PQ milestones and upgrades, PQ attestation containers, `AggregatingAttestationPoolPq`, PQ aggregate gossip, REST and remote validator client changes, events, the PQ timing recorder, reference-test executors, the sidecar | | |

A branch commit cannot simply be cherry-picked: the first one alone touches 204 files, and all later ones assume its EIP8483 and PQ milestones.

**`origin/pq-devnet-2`** (`3ea8ded680`, 96 commits past `pq-devnet-1`) is a second port source, for what pq-devnet-2 changed in crypto (section 1, "Devnet targets"). Its other commits follow the PQ spec at `66f143ec`, which is behind this plan's, and are not used.

| Area | Source | Lines | Use |
|---|---|---|---|
| lean-pq 0.19.2 | #11872 | 1 | Port (A7) |
| Key seeds from a mnemonic, ERC-8517 | #11848: `Erc8517`, `Erc8517Seed` | 281 / 357 | Port (A8) |
| Devnet keys from a mnemonic file | #11848: the loader, its config and the option | 191 / 214 | Port (J3) |
| ERC-8519 keystores | #11873: `Erc8519KeyStore`, `Erc8519KeyStoreData`, the `KeyStore` changes | 418 / 255 | Deferred (O4) |
| Validators loaded from ERC-8519 keystores | #11873: the loader, `XmssOnlySigner` | 378 / 335 | Deferred (O6) |
| Larger key sets in the devnet XMSS cache | #11854 | 23 / 43 | Deferred (O7) |

### 3.3 Where the port source is behind the spec

The branch follows PQ at `4c296784`. Between that and `c8608e56d`:

| Change | Affects |
|---|---|
| Preregistration expiry in epochs: `expiry_epoch`, `PREREGISTRATION_EXPIRY_EPOCHS`; both limits now in `pq.yaml` (mainnet 524,288 and 8,192; minimal 64 and 8) | D2, B2 |
| `is_active_*_preregistration` and the index getters removed; `get_validator_preregistration`, `get_builder_preregistration`; requests check capacity first and never replace in place; the expiry sweep is measured against the latest payload's epoch | E9, O1 |
| `initiate_validator_consolidation` helper; PQ `process_parent_execution_payload` verifies against the PQ request type only | O2, F7 |
| Bid gossip ignores a bid received before the previous slot's payload attestation deadline | M3 |
| Test helpers sign with real XMSS keys; the placeholder VRF subtree has depth 16, not 12 | F10 |

Already matching: the VRF tree ("secrets committed, not revealed", Keccak-256) and the Keccak-derived legacy keys.

**Re-pin of 2026-12-05.** Between `9491e4a02` (PQ `c8608e56d`) and `cfb6959e4` (PQ `fe2a31bd5`, 54 commits later), for what Pqdc keeps:

| Change | Affects |
|---|---|
| `xmss_verify(pubkey, message, signature)`: no leaf argument, a signature is accepted at any leaf. `xmss_get_leaf_index` and `is_builder_bid_leaf_index` are gone. `XMSSAggregateStatement` is `(pubkeys, message)`. The stub signature is constant. | A9 (code of A2 and A5, already committed), F1, F3, M2 to M7 |
| The leaf layout (`XMSS_RESERVED_LEAVES` and the other three sizes, `LEAF_OFFSET_*`, `compute_xmss_leaf_index`, `compute_xmss_attestation_leaf_index`) moved to the validator guides. It is what an honest signer does, and no verifier reads it. | E1, J2, 4.8 |
| `Attestation.round` and `IndexedAttestation.round` are named but never checked. A validator's attestation can be gossiped again under a later round. | 4.11, M4 |
| Heze's EIP-8015: no `eth1_data`, `eth1_data_votes`, `eth1_deposit_index` or `deposit_requests_start_index` in the state, no `eth1_data` or `deposits` in the body, no `process_eth1_data` or `process_eth1_data_reset` | 4.4, 4.5, D8, D10, D11, 5.4, 5.5, 5.12 |
| `IndexedAttestation` keeps a gap where the signature was: width 6, gap 2 | D5 |
| `ExecutionRequests` keeps Heze's two PQ registration request lists at 5 and 6 (width 10, no gaps). They are bounded but never processed, and are empty after the fork. | D3, O1 |
| `apply_pending_deposit` drops a deposit that would create a validator with BLS withdrawal credentials (EIP-8365, through Heze). A legacy deposit now consumes churn like any other. | E9, B4, 5.1 |
| `MetaData` loses `syncnets` (`GetMetaData` v4), and the ENR has no `syncnets` entry | M8 |
| `process_parent_execution_payload` checks a parent from before `PQ_FORK_EPOCH` against Heze's request type | none: a genesis network has no such parent |
| PQ only, removed again by EIP-8453: `X_COMMITTEE_COUNTS` rotation in `get_committee_count_per_slot`, `on_attestation(block_root)` | B2 (the key is ignored) |
| Minimal `MAX_BUILDER_PQ_REGISTRATION_REQUESTS_PER_PAYLOAD` is 1,024 (was 16); both limits are now in `heze.yaml` | B2 |

**Re-pin of 2026-12-07.** Between `cfb6959e4` (PQ `fe2a31bd5`) and `3c1ea7b3a` (PQ `67c1688e9`, three commits later):

| Change | Affects |
|---|---|
| `py-lean-pq` 0.22.0. `XMSS_SIGNATURE_SIZE` is 1,556 (was 2,404): the leaf index, the randomizer, the chain values, the authentication path. A key is one tree over 2^32 leaves; building all of it takes hours, so the spec's test keys are pruned to their first 2^10 leaves, and a pruned key has another public key than the full key of its seed. `xmss_kat.json` is new. The library's protocol version is 5. | A10 (code of A1 to A6), every size that holds a signature, F10, J3 to J6 |
| The leaf layout is gone: no leaf sizes, no offsets, no `compute_xmss_leaf_index`. Every signing function takes `leaf_index`, and the guide's example is a counter (`XMSSLeafCounter`, `get_next_xmss_leaf_index`): each message at a new leaf, recorded as used before the signature is released. | J1, J2, J6, B3b, 4.8 |
| `FinalitySigningRecord` has no `rounds`: a leaf no longer depends on the round, and `record_finality_attestation` takes no round | J8 |
| `PTC_SIZE_PQ` (128, minimal 8) replaces `PTC_SIZE` (512): the committee vector, `compute_ptc`, the store's two vote arrays. PQ's `payload_timeliness` and `payload_data_availability` take their threshold as half the length of the block's vote array. | B2, D8, E2, G1, 4.6 |
| `MAX_SIGNED_EXECUTION_PAYLOAD_BID_SIZE_PQ` is 198,392, 848 less with the smaller signature | B2 |

Not changed, and probably an oversight in the spec branch: the three EIP-8453 size bounds (`MAX_ATTESTER_SLASHING_SIZE_EIP8453`, `MAX_SIGNED_AGGREGATE_AND_PROOF_SIZE_EIP8453`, `MAX_SIGNED_HEAD_VOTE_AGGREGATE_AND_PROOF_SIZE`) still count a 2,404-byte signature where one occurs. They are upper bounds, so nothing breaks. Checked on the rebuilt executable spec: a 64-validator PQ genesis is now 21,629 bytes and 24,676 after `initialize_genesis_state`, the store is joined, and `process_slots` runs to slot 9.

Unchanged at the re-pin of 2026-12-05: `utils/stark.py` apart from the verify call, the VRF functions, the EIP-8453 presets and configs, the fork choice documents apart from the two `xmss_verify` calls. Checked then: a 64-validator PQ genesis goes through `initialize_genesis_state`, `get_genesis_block` and `get_forkchoice_store`, the store is joined, and `process_slots` runs to slot 9.

Master is 56 commits ahead of the branch's base and already has the Gloas gossip changes the newer spec carries (bids a proposer cannot select, envelope transaction bound, bid limit without pending withdrawals).

### 3.4 What nobody has yet

Everything specific to EIP-8453: the finality gadget and available chain in the state transition, the new fork choice, head votes, FG attestations by round, their pools, gossip rules and duties, `Status` v3, genesis through `initialize_genesis_state`.

---

## 4. Spec digest

Enough to plan and review against. The spec text wins wherever this summary is thinner. Section 4.2 is the PQ layer Pqdc inherits; the rest is EIP-8453.

### 4.1 The protocol in one page

**Post-quantum layer.** BLS is replaced by leanXMSS, a stateful hash-based scheme: a key covers a fixed set of one-time leaves, and signing two messages at one leaf breaks the key. An honest signer therefore signs every message at a leaf it has not used before; a verifier accepts a signature at any leaf. XMSS has no aggregation, so a STARK (leanVM) proves many signatures at once: a block carries one `proof` for all the signatures behind it. RANDAO cannot be a signature, so each validator registers the root of a Merkle tree of per-slot secrets (its VRF root) and reveals the slot's secret with its Merkle branch. Sync committees, the light client, voluntary-exit and BLS-change operations, and payload attestations in blocks are gone.

**Decoupled consensus** has two parts.

- **Finality gadget (FG)** replaces Casper FFG. It moves through **heights**. The block that opens a height is its **target**. An attestation is a target vote or a **timeout** for a height, plus an optional **finality pair** naming a justification below that height.
  - A quorum of target votes justifies the target and opens the next height.
  - A quorum of target votes and timeouts together also opens the next height, but only `TIMEOUT_DELAY_SLOTS` after the target.
  - A target quorum justifies only if the previous height is not justified, or is already finalized.
  - A quorum of finality pairs finalizes a pending justification. A block checks this before its target quorum.
  - A quorum is two thirds of the total weight of active validators. Weight is effective balance in increments times `EJECTION_INACTIVITY_SCORE² − inactivity_score²`.
- **Available chain (AC)** follows the head with **head votes**. Every slot, each validator draws balance-proportional lottery **tickets** from two frozen balance **snapshots**. A validator with at least one ticket casts one head vote. Fork choice walks the tree by ticket weight, restricted by **locks** (fast and slow) and by the FG's **viable frame**.
  - A **dynasty** advances when a block of the current dynasty is finalized. Each dynasty moves `HEAD_VOTE_SEATS_PER_DYNASTY` seat indices from the older snapshot to the newer.
  - A block **declares** the previous slot's votes its proposer holds, with one support bit each. Receivers merge these with the signed votes they hold (view merge).
  - Blocks also carry **head vote aggregates** with one credential (VRF opening) per voter. These count for builder payments and head vote rewards, not for fork choice.

Validators attest for the FG in **rounds** of `SLOTS_PER_ROUND` slots. A validator's committee is its index modulo `ATTESTATION_COMMITTEES_PER_ROUND`, and each committee has one slot per round, moving by at most one slot from round to round.

Rewards: per-slot reward records (`reward_history`, 17 rows) hold each duty's target, pending finality pair and flags. Inclusion pays the attester and the including proposer with a decay over `FG_REWARD_WINDOW` slots. Inactivity scores change once per duty when its window closes. Epoch processing no longer runs justification, inactivity or rewards.

### 4.2 The PQ layer Pqdc inherits

**Types**

| Type | Definition |
|---|---|
| `XMSSPubkey` | `Bytes32` (Merkle root, then public parameter) |
| `XMSSSignature` | `ByteVector[1556]`; the first 4 bytes are the leaf index, little-endian |
| `VRFProof` | `Vector[Bytes32, 32]`: the slot's secret, then the 31 nodes of its Merkle branch |
| `AttestationProof` | `ByteList[MAX_STARK_PROOF_SIZE]` |
| `AggregationCommitteeWindow` | `Vector[ProgressiveList[ProgressiveList[ValidatorIndex]], (MIN_SEED_LOOKAHEAD + 2) * SLOTS_PER_EPOCH]` |

**Constants and presets still in use**

| Name | Value |
|---|---|
| `XMSS_SIGNATURE_SIZE` | 1,556 |
| `PTC_SIZE_PQ` | 128, minimal 8 (replaces `PTC_SIZE`) |
| `VRF_TREE_DEPTH`, `VRF_LEAF_DOMAIN`, `VRF_SECRET_DOMAIN` | 31, `"VRF_LEAF"`, `"VRF_SECRET"` |
| `XMSS_DEPOSIT_PREFIX`, `LEGACY_XMSS_PUBKEY_DOMAIN`, `LEGACY_VRF_ROOT_DOMAIN` | 16 zero bytes, `0x00`, `0x01` |
| Request types | `0x07` validator preregistration, `0x08` builder preregistration, `0x09` voluntary exit |
| `AGGREGATORS_PER_COMMITTEE` | 4 |
| `MAX_STARK_PROOF_SIZE` | 2^20 |
| `MAX_ATTESTATIONS_PQ` | 16 |
| Request limits per payload | 64 validator preregistrations, 4 builder preregistrations, 16 voluntary exits; 1,024 validator and 1,024 builder PQ registrations (`heze.yaml`) |
| `PREREGISTRATIONS_LIMIT`, `PREREGISTRATION_EXPIRY_EPOCHS` | mainnet 524,288 and 8,192; minimal 64 and 8 |
| `ATTESTATION_SUBNET_COUNT_PQ`, `AGGREGATOR_DELAY_BPS` | 16, 500 |
| `MAX_SIGNED_EXECUTION_PAYLOAD_BID_SIZE_PQ` | 198,392 |

In the spec's files but unused by EIP-8453 (the config reader ignores them): `PQ_FORK_VERSION`, `PQ_FORK_EPOCH`, `EIP7805_FORK_VERSION`, `EIP7805_FORK_EPOCH`, `UNREGISTERED_VALIDATOR_WITHDRAWABILITY_DELAY`, `X_MAX_COMMITTEE_COUNT_PER_SLOT`, `X_COMMITTEE_COUNTS` (a list), `MAX_COMMITTEES_PER_SLOT_PQ`, `MIN_ATTESTATION_INCLUSION_DELAY_PQ`, the PQ size bounds for aggregates and attester slashings.

**Containers the PQ layer changes**

| Container | Change |
|---|---|
| `Validator` | `pubkey: XMSSPubkey`; new `vrf_root` in second position (nine fields) |
| `Builder` | `pubkey: XMSSPubkey` |
| `SignedBeaconBlock`, `SignedBeaconBlockHeader`, `SignedExecutionPayloadBid`, `SignedExecutionPayloadEnvelope`, `SignedProposerPreferences`, `PayloadAttestationMessage`, `SignedAggregateAndProof` | `signature: XMSSSignature` |
| `AggregateAndProof` | no `selection_proof`; carries `proof: AttestationProof` |
| `ExecutionRequests` | progressive, width 10, no gaps; keeps Heze's `validator_pq_registrations` (5) and `builder_pq_registrations` (6), bounded but never processed; adds `validator_preregistrations` (7), `builder_preregistrations` (8), `voluntary_exits` (9) |
| `DepositRequest`, `PendingDeposit`, builder deposit and exit, withdrawal and consolidation requests | key and signature fields become raw `Bytes48` and `Bytes96`; same bytes as today |
| New | `ValidatorPreregistrationRequest(pubkey, withdrawal_credentials, vrf_root)`, `BuilderPreregistrationRequest(pubkey, withdrawal_credentials)`, `VoluntaryExitRequest(pubkey)`, and the stored `ValidatorPreregistration` and `BuilderPreregistration`, each with an added `expiry_epoch` |
| From Heze | `ValidatorPQRegistrationRequest(source_address, validator_pubkey: Bytes48, pq_data: Bytes64)`, `BuilderPQRegistrationRequest(source_address, builder_pubkey: Bytes48, pq_data: Bytes32)`, as element types of the two kept lists only |
| Dataclass | `XMSSAggregateStatement(pubkeys, message)` |

**Rules the PQ layer changes**

- **Leaves.** A signature carries its leaf, and `xmss_verify(pubkey, message, signature)` accepts it at any leaf. The spec has no leaf layout: the signer passes the leaf to every signing function and must never use one twice (4.8).
- **Signatures.** Block; payload envelope, signed by the builder or, for a self-build, by the block's proposer; proposer slashing headers. A self-build bid carries the all-zero `XMSSSignature`.
- **RANDAO.** `is_valid_vrf_proof(state, proposer, slot, reveal)`, then `mix = sha256(previous_mix ‖ reveal[0] ‖ DOMAIN_RANDAO)`. A hash, not an XOR.
- **VRF tree.** `secret_i = keccak256("VRF_SECRET" ‖ seed ‖ uint64(i))`, `leaf_i = keccak256("VRF_LEAF" ‖ secret_i ‖ uint64(i))`, inner nodes `keccak256(left ‖ right)`, depth 31. The root is in the validator record. Building it hashes 2^32 leaves once per key.
- **Deposits.** A deposit's key field is 16 zero bytes then the XMSS key; the first 32 bytes of its signature field are the VRF root. A key field that does not start with 16 zero bytes is a legacy BLS key: its deposit consumes churn like any other and creates a validator that is already exited. A deposit that would create a validator with BLS (`0x00`) withdrawal credentials is dropped without a refund (EIP-8365, through Heze). Deposits carry no signature, so a preregistration binds a key to its withdrawal credentials first.
- **Exits.** Voluntary exits are execution layer requests.
- **Operations.** `process_operations` allows proposer slashings, attester slashings and at most `MAX_ATTESTATIONS_PQ` attestations, then checks the block's proof (`process_stark`). No exits, BLS changes or payload attestations; the body has no deposits or eth1 data at all.
- **PTC.** Payload attestation messages are still gossiped and feed fork choice. Proposer preferences are signed at most once per slot.
- **leanXMSS in practice** (lean-pq 0.22.0, A10). Seed 32 bytes, public key 32 bytes, signature 1,556 bytes. A key is one tree of height 32 with no bottom trees, so nothing is prepared before signing. `fromSeed` builds all 2^32 leaves; `fromSeedPruned(seed, first, last)` builds a range, signs only inside it and has its own public key. Neither the library nor the spec checks the leaf of a signature. A leanVM proof is of a set of (public key, message) claims.
- **Measured with lean-pq 0.19.0 on an Apple M4 Max, 2026-12-02.** Loading a key from its seed 1.2 s, building a bottom tree 1.1 s, signing 10 to 80 ms, verifying a signature 45 µs. leanVM: start 1.4 s, proving 1 to 4 signatures 30 to 40 ms, merging 2 proofs 0.2 s, merging 17 proofs 1.4 s, verifying 5 ms, proof size 166 to 185 kB against `MAX_STARK_PROOF_SIZE` of 2^20. Proving is deterministic: Teku's proof of the spec's known-answer signature is byte-identical to the one `stark.py` makes, and each side verifies the other's. The same holds for `StarkBackend`'s prove and merge of two statements, in the stand-in and in leanVM (compared by hash). On 0.19.2 (2026-12-04, A7) the proof of the known-answer signature is still byte-identical to the one `stark.py` makes on 0.19.0, and a VRF key builds 2.2 times faster. The other figures were not measured again.
- **Measured with lean-pq 0.22.0 on the same machine, 2026-12-07.** A pruned key builds at 62,000 leaves per second on one core: 2^20 leaves in 17 s, so a full key would take about 19 hours. Signing 17 to 30 ms. The saved cache of a 2^20-leaf key is 16 kB. The cache is 24 bytes for 2^10 leaves and refuses any flipped bit. A VRF key builds at 5 million slots per CPU second (2^26 slots in 14 s), so the full tree takes about 7 minutes; a proof from it takes 3 ms. leanVM, through `stark.py`: first proof with start-up 0.55 s, proving 1, 2 and 4 signatures 63, 100 and 168 ms, merging 2 proofs 0.4 s, verifying 5 ms, proof size 158 to 182 kB. Whether Teku's proofs are still byte-identical to `stark.py`'s was not checked again; the stand-in's proof hash is (A10). The spec's `xmss_kat.json` key could not be rebuilt: its seed gives another public key over every leaf range tried (the leaf alone, the first 1,024, and windows of 2^0 to 2^16 leaves around the leaf), so it is probably a full key, and Teku only verifies it, as the spec does.

### 4.3 EIP-8453 constants, presets, configs

**Constants** (Java constants, not config):

| Name | Value |
|---|---|
| `PROGRESS_FLAG_INDEX`, `FINALITY_FLAG_INDEX`, `TIMEOUT_REWARD_FLAG_INDEX`, `ACTIVITY_FLAG_INDEX` | 0, 1, 2, 3 |
| `HEAD_VOTE_WEIGHT`, `FG_ATTESTER_WEIGHT`, `FG_PROPOSER_WEIGHT` | 4, 24, 3 (over `WEIGHT_DENOMINATOR` = 64) |
| `DOMAIN_HEAD_VOTE`, `DOMAIN_HEAD_VOTE_COMMITTEE`, `DOMAIN_FINALITY_ATTESTER`, `DOMAIN_HEAD_VOTE_AGGREGATE` | `0x12000000`, `0x13000000`, `0x14000000`, `0x15000000` |
| `GENESIS_ROUND`, `FG_REWARD_WINDOW` | 0, 16 slots |
| `TIMEOUT_DELAY_SLOTS` | `SLOTS_PER_ROUND` |
| `AC_SNAPSHOT_CYCLE_LENGTH` | `HEAD_VOTE_COMMITTEE_SIZE / HEAD_VOTE_SEATS_PER_DYNASTY` |
| `SLOW_LOCK_WINDOW`, `FAST_LOCK_EXTENSION`, `INFINITE_TIME_MS` | 32 slots, 2 slots, `UINT64_MAX` |
| `ACSnapshots` length, declarations cap, block credential cap | 3, `4 * HEAD_VOTE_COMMITTEE_SIZE`, `2 * HEAD_VOTE_COMMITTEE_SIZE` |
| `PAYLOAD_STATUS_EMPTY`, `FULL`, `PENDING` (Gloas) | 0, 1, 2 |

**Presets** (`presets/*/eip8453.yaml`):

| Name | mainnet | minimal |
|---|---|---|
| `PENDING_FINALITY_WINDOW` | 2 | 2 |
| `DEEP_FG_SOURCE_SLOTS` | 1,024 | 16 |
| `SLOTS_PER_ROUND` | 8 | 4 |
| `ATTESTATION_COMMITTEES_PER_ROUND` | 2,048 | 8 |
| `MAX_VALIDATORS_PER_AGGREGATE` | 131,072 | 512 |
| `HEAD_VOTE_COMMITTEE_SIZE` | 512 | 16 |
| `HEAD_VOTE_SEATS_PER_DYNASTY` | 1 | 1 |
| `HEAD_VOTE_FAST_LOCK_THRESHOLD` | 327 | 11 |
| `HEAD_VOTE_UNLOCK_THRESHOLD` | 277 | 9 |
| `HEAD_VOTE_PAYMENT_TARGET` | 256 | 8 |
| `ROUND_REWARD_FACTOR` | 16 | 32 |
| `MIN_ROUNDS_TO_INACTIVITY_LEAK` | 16 | 8 |
| `EJECTION_INACTIVITY_SCORE` | 65,536 | 65,536 |
| `MAX_HEAD_VOTES` | 8 | 8 |
| `MAX_ATTESTER_SLASHING_SIZE_EIP8453` | 4,194,522 | 2,105,562 |
| `MAX_SIGNED_AGGREGATE_AND_PROOF_SIZE_EIP8453` | 1,067,742 | 1,051,167 |
| `MAX_SIGNED_HEAD_VOTE_AGGREGATE_AND_PROOF_SIZE` | 2,107,813 | 1,084,069 |

Preset invariants to check at config load: `SLOTS_PER_EPOCH % SLOTS_PER_ROUND == 0`; `ATTESTATION_COMMITTEES_PER_ROUND % SLOTS_PER_ROUND == 0`; `HEAD_VOTE_COMMITTEE_SIZE` a power of two; `HEAD_VOTE_SEATS_PER_DYNASTY` a positive divisor of it and at most half of it; `PENDING_FINALITY_WINDOW >= 2`.

**Configs** (`configs/*.yaml`):

| Name | Value |
|---|---|
| `EIP8453_FORK_VERSION` | mainnet `0xe1000000`, minimal `0xe1000001` |
| `EIP8453_FORK_EPOCH` | far future in the files; 0 on a genesis network |
| `HEAD_VOTE_DUE_BPS` | 2500 |
| `SUPPORT_CUTOFF_BPS` | 5000 |
| `VIEW_FREEZE_BPS` | 7500 |
| `HEAD_VOTE_AGGREGATION_CUTOFF_BPS` | 4000 |
| `HEAD_VOTE_AGGREGATE_DUE_BPS` | 6000 |
| `AGGREGATION_CUTOFF_BPS_EIP8453` | 6000 |
| `AGGREGATE_DUE_BPS_EIP8453` | 8000 |
| `FG_ATTESTER_PENALTY_WEIGHT`, `FG_PROPOSER_PENALTY_WEIGHT` | 0, 0 (the proposer weight must be 0 if the attester weight is) |

Config keys keep the spec's names. Teku maps `EIP8453_FORK_VERSION` and `EIP8453_FORK_EPOCH` to the `PQDC` milestone.

Also used: `PAYLOAD_ATTESTATION_DUE_BPS` 7500, `MIN_ATTESTATION_INCLUSION_DELAY` 1 (head votes use this one), `INACTIVITY_SCORE_BIAS`, `INACTIVITY_SCORE_RECOVERY_RATE`. Minimal `SLOT_DURATION_MS` is 6000.

Removed by EIP-8453 (about 100 functions): beacon committees and `get_committee_count_per_slot`, `on_attestation` and latest messages, the fast confirmation rule, proposer boost and re-org helpers, `process_justification_and_finalization`, `process_rewards_and_penalties`, `process_participation_flag_updates`, the PQ aggregate and attestation gossip validators.

### 4.4 Containers in their final shape

New value types: `Height`, `Round`, `Dynasty` (all `uint64`).

| Container | Kind | Fields |
|---|---|---|
| `HeightCheckpoint` | Container | `height`, `root`. The empty value stands for "no finality pair". |
| `AttestationData` | Container, 81 bytes | `target: HeightCheckpoint`, `timeout: boolean`, `finality: HeightCheckpoint`. No slot, index, block root or source. |
| `Attestation` | Progressive, width 6, gap 2 | 0 `aggregation_bits`, 1 `data`, 3 `committee_bits: Bitvector[ATTESTATION_COMMITTEES_PER_ROUND]`, 4 `round`, 5 `epoch`. No signature. |
| `IndexedAttestation` | Progressive, width 6, gap 2 | 0 `attesting_indices`, 1 `data`, 3 `proof`, 4 `epoch`, 5 `round` |
| `SingleAttestation` | Container, 1,661 bytes | `committee_index`, `attester_index`, `data`, `signature: XMSSSignature`, `round` |
| `AggregateAndProof` | Container | `aggregator_index`, `aggregate: Attestation`, `proof: AttestationProof` |
| `HeadVoteData` | Container, 41 bytes | `slot`, `beacon_block_root`, `payload_status: uint8` |
| `HeadVoteCredential` | Container | `validator_index`, `proof: VRFProof` |
| `HeadVote` | Progressive, width 2 | `credentials: List[HeadVoteCredential, 2 * HEAD_VOTE_COMMITTEE_SIZE]`, `data`. No signature. |
| `HeadVoteMessage` | Container, 2,629 bytes | `validator_index`, `data`, `signature`, `proof: VRFProof` |
| `HeadVoteDeclaration` | Container, 41 bytes | `validator_index`, `beacon_block_root`, `payload_status` |
| `HeadVoteAggregateAndProof` | Container | `aggregator_index`, `aggregate: HeadVote`, `proof: AttestationProof` |
| `SignedHeadVoteAggregateAndProof` | Container | `message`, `signature` |
| `FinalityRewardSlot` | Container | `target`, `finality`, `finalized_epoch`, `reward_per_increment`, `increments: ProgressiveList[uint16]`, `flags: ProgressiveList[uint8]` |
| `PendingFinality` | Container | `checkpoint`, `slot`, `participation: ProgressiveList[boolean]` |
| `ACSnapshot` | Container | `weights: List[uint16, VALIDATOR_REGISTRY_LIMIT]`, `seed: Bytes32`, `seed_epoch` |

**`BeaconBlockBody`**: progressive, width 17, gaps 1, 6, 7, 8, 9, 11. Eleven fields.

| Index | Field |
|---|---|
| 0 | `randao_reveal: VRFProof` |
| 2–5 | `graffiti`, `proposer_slashings`, `attester_slashings`, `attestations` |
| 1, 6 | gaps (eth1 data, deposits) |
| 7, 8, 9, 11 | gaps (voluntary exits, sync aggregate, BLS changes, payload attestations) |
| 10, 12 | `signed_execution_payload_bid`, `parent_execution_requests` |
| 13 | `proof: AttestationProof` |
| 14, 15, 16 | `head_votes: ProgressiveList[HeadVote]`, `head_vote_support_bits: ProgressiveBitlist`, `head_vote_declarations: ProgressiveList[HeadVoteDeclaration]` |

**`BeaconState`**: progressive, width 69, gaps 8, 9, 10, 15 to 20, 22, 23, 28, 46, 47, 60. 54 fields.

| Index | Field | Type |
|---|---|---|
| 0–7, 11–14 | as Gloas, with `validators` holding XMSS-keyed validators | |
| 8, 9, 10 | gaps: `eth1_data`, `eth1_data_votes`, `eth1_deposit_index` | |
| 15–20 | gaps: both epoch participations, `justification_bits`, previous and current justified checkpoints, the old `finalized_checkpoint` | |
| 21 | `inactivity_scores` | kept |
| 22, 23 | gaps: sync committees | |
| 24–27, 29–45 | as Gloas (`latest_block_hash` … `ptc_window`), with `builders` holding XMSS-keyed builders | |
| 28 | gap: `deposit_requests_start_index` | |
| 46, 47 | gaps: EIP-8483 registrations | |
| 48, 49 | `validator_preregistrations`, `builder_preregistrations` | progressive lists |
| 50 | `aggregation_committee_window` | see 4.2 |
| 51 | `previous_target_checkpoint` | `HeightCheckpoint` |
| 52 | `target_checkpoint` | `HeightCheckpoint` |
| 53 | `justified_checkpoint` | `HeightCheckpoint` |
| 54 | `finalized_checkpoint` | `HeightCheckpoint` (same name as the removed field, new position and type) |
| 55, 56, 57 | `previous_target_slot`, `target_slot`, `finalized_slot` | `Slot` |
| 58, 59 | `target_participation`, `progress_participation` | `ProgressiveList[boolean]`, one per validator |
| 60 | gap | |
| 61 | `pending_finality` | `List[PendingFinality, PENDING_FINALITY_WINDOW]` |
| 62 | `head_vote_participation` | `Vector[List[ValidatorIndex, HEAD_VOTE_PAYMENT_TARGET], 2 * SLOTS_PER_EPOCH]` |
| 63, 64, 65 | `dynasty`, `dynasty_start_slot`, `previous_dynasty_start_slot` | `uint64`, `Slot`, `Slot` |
| 66 | `ac_snapshots` | `Vector[ACSnapshot, 3]` |
| 67 | `reward_history` | `Vector[FinalityRewardSlot, FG_REWARD_WINDOW + 1]` |
| 68 | `rewarded_flags` | `ProgressiveList[uint8]`, one per validator |

**The PQ genesis state** (input to genesis only): progressive, width 51, gaps 8, 9, 10, 22, 23, 28, 46, 47 (43 fields). It still has indices 15 to 20 and has nothing after 50.

### 4.5 State transition

Order of calls. Steps that differ from Gloas are in bold.

- `state_transition`: **process slots only if `state.slot < block.slot`**, **verify the XMSS block signature**, `process_block`, check state root.
- `process_slots`: per slot `process_slot`, `process_epoch` at the boundary, increment the slot, **`open_fg_duties`**.
- `process_slot`: cache state root, header state root and block root; **fill `target_checkpoint.root` if empty**; **`settle_fg_slot`**; **`process_inactivity_updates`** (now per slot); unset the next payload availability.
- `process_epoch`: registry updates (**activation by `finalized_slot`**), slashings, **pending deposits** (PQ keys, finalized by slot), pending consolidations, **builder pending payments** (by head vote participation), effective balance updates, slashings reset, randao mixes reset, historical summaries, proposer lookahead, PTC window, **aggregation committee window**, **`process_ac_snapshot_seed_update`**, **preregistration expiry**. Removed: justification and finalization, inactivity updates, rewards and penalties, participation flag updates, sync committee updates, and with Heze the eth1 data reset.
- `process_block`: parent execution payload, header, withdrawals, **bid** (XMSS), **randao** (VRF), **`process_operations(body, parent_slot)`**, **`process_height_events`**. No sync aggregate and no eth1 data.
- `process_operations`: limits (proposer slashings, attester slashings, `MAX_ATTESTATIONS_PQ`, **`MAX_HEAD_VOTES`**, **credential total**, **`is_valid_head_vote_declarations`**); proposer slashings (XMSS); attester slashings; **attestations**; **head votes**; **`process_stark`** over attestation statements then head vote statements; **`process_head_vote_rewards`**.

Functions and where they go. New classes are in `ethereum/spec/.../logic/versions/pqdc/` unless noted, and extend the Gloas class of the same role.

| Spec functions | Teku class |
|---|---|
| `compute_legacy_xmss_pubkey`, `compute_legacy_vrf_root`, `compute_deposit_pubkey`, `compute_deposit_vrf_root`, `compute_vrf_leaf`, `compute_round_at_slot`, `compute_start_slot_at_round`, `compute_attestation_committee_slot`, `compute_ptc`, `compute_subnet_for_attestation` | `helpers/MiscHelpersPqdc` |
| `is_valid_vrf_proof`, `is_legacy_pubkey`, `is_pending_validator`, the attestation-data predicates, `is_slashable_attestation_data`, `is_eligible_for_activation`, `is_active_builder`, `is_head_vote_same_slot`, `is_head_vote_payload_status_valid`, `is_valid_head_vote_declarations`, `is_previous_height_justified` | `helpers/PredicatesPqdc` |
| `get_attestation_committee`, `get_attestation_epoch`, `get_fg_duty_positions`, `get_aggregate_participants`, `get_attesting_indices`, `is_valid_aggregation_bits`, `get_current_round`, `get_previous_round`, `get_attestation_statements`, `get_head_vote_statement`, `get_indexed_attestation`, the five aggregation committee functions, `get_validator_preregistration`, `get_builder_preregistration` | `helpers/BeaconStateAccessorsPqdc`, with per-epoch caches |
| `compute_ac_snapshot_seat_indices`, `compute_ac_seat_indices`, `compute_ac_ticket_weight`, `is_last_ac_snapshot_dynasty`, `compute_next_ac_snapshot_index`, `get_ac_weights`, `get_head_vote_weight`, `update_ac_snapshots` | `helpers/AcLottery` |
| `get_validator_weight`, `get_total_weight`, `get_participating_weight`, `has_quorum`, `get_finality_delay`, `is_in_inactivity_leak`, `has_builder_payment_quorum` | `helpers/FgWeights` |
| `get_round_base_reward_per_increment`, `get_fg_rewards`, `process_fg_rewards`, `settle_fg_slot`, `open_fg_duties`, `process_inactivity_updates` | `statetransition/FgRewards`, `statetransition/SlotProcessorPqdc`, called from `StateTransition.processSlot(s)` |
| `process_epoch`, `process_aggregation_committee_window`, `process_preregistration_expiry`, `apply_pending_deposit`, `process_pending_deposits`, `process_builder_pending_payments`, `process_ac_snapshot_seed_update` | `statetransition/epoch/EpochProcessorPqdc` |
| `add_validator_to_registry`, `get_validator_from_deposit`, `queue_excess_active_balance`, `add_builder_to_registry`, `remove_*_preregistration` | `helpers/BeaconStateMutatorsPqdc` |
| `verify_block_signature`, `process_randao`, `process_execution_payload_bid`, `verify_execution_payload_bid_signature`, `process_operations`, `process_stark`, `process_attestation`, `process_head_vote`, `process_head_vote_rewards`, `process_parent_execution_payload` | `block/BlockProcessorPqdc` |
| `verify_execution_payload_envelope_signature` | `execution/ExecutionPayloadVerifierPqdc` |
| `process_proposer_slashing` signatures, `is_valid_indexed_attestation` | `operations/OperationSignatureVerifierPqdc`, `util/AttestationUtilPqdc` |
| `process_height_events`, `advance_height`, `advance_dynasty`, `is_dynasty_ready_to_advance` | `statetransition/HeightEvents` |
| `upgrade_to_eip8453`, `initialize_genesis_state`, `get_genesis_block` | `forktransition/PqdcGenesis` |
| `xmss_sign`, `xmss_verify` | `infrastructure/xmss`: `Xmss` |
| `XMSSLeafCounter`, `get_next_xmss_leaf_index` (validator guide) | the signer's leaf counter, in the validator client (J1) |
| `stark_prove_aggregates`, `stark_merge_proofs(proofs, statements)`, `stark_verify_aggregates` | `crypto/StarkBackend`, backed by `LeanVmAggregator` on a network |
| request processors (deposit, withdrawal, consolidation, builder deposit and exit, the two preregistrations, voluntary exit), `get_execution_requests_list` | `execution/ExecutionRequestsProcessorPqdc`, phase O |

### 4.6 Fork choice

**Store** (`local-store.md`). Kept from Gloas: `time_ms`, `genesis_time_ms`, `blocks`, `block_states`, `payloads`, the two PTC vote maps. Removed: unrealized checkpoints, proposer boost root, equivocating indices, block timeliness, checkpoint states, latest messages. New:

| Field | Meaning |
|---|---|
| `justified_checkpoint`, `finalized_checkpoint` | `HeightCheckpoint`s |
| `max_height` | highest target height among accepted post-states |
| `awake_since_ms`, `deep_since_ms` | when the node last started or joined |
| `block_receipt_times`, `payload_receipt_times` | per root |
| `latest_confirmed`, `saved_confirmations` | confirmation node, and candidates per slot for the slow lock window |
| `locks` | set of `ACLock(node, vote_slot, fast, expiry_slot)` |
| `head_vote_messages`, `head_vote_message_receipt_times`, `validated_head_votes` | pool for the previous and current slot |
| `ac_tally_root` | accepted block whose post-state has the highest `(dynasty, root)` |
| `prepared_head_vote`, `pending_head_votes` | the slot's prepared head; early votes for the next slot |

**Gloas tree helpers the new fork choice re-implements** (each 10 to 20 lines in the spec): `get_ancestor`, `is_ancestor`, `get_node_children`, `get_parent_payload_status`, `is_parent_node_full`, `is_payload_verified`, `payload_timeliness`, `payload_data_availability` (threshold: half the length of the block's vote array, which is `PTC_SIZE_PQ`), `is_previous_slot_payload_decision`, `should_build_on_full`, `get_payload_status_tiebreaker`, plus the modified `should_extend_payload` (no proposer boost: if the PTC does not support the payload, extend it unless a current-slot proposal builds on the empty parent).

**Handlers**

- `on_tick(time_ms)`: prune the pools to the previous slot onward and saved confirmations to the slow lock window; admit due pending votes; at exactly `get_head_vote_due_ms()` call `get_ac_vote_head`; at exactly `get_support_cutoff_ms()`, if joined and past genesis, `update_confirmation(slot − 1)`.
- `on_block`: parent known, parent payload verified if built on full, not from the future, parent descends from the finalized root; state transition; store block and state; raise `ac_tally_root`; `update_finality`; record receipt time; `get_ac_vote_head`.
- `on_execution_payload_envelope`: verify; record the payload receipt time once; store; `get_ac_vote_head`.
- `on_payload_attestation_message`: wire only, current slot only, XMSS signature.
- `on_head_vote_message`: head known and descending from finalized; PENDING exactly for a same-slot head; slot is previous, current, or next within clock disparity (next goes to `pending_head_votes`); at most two distinct data per key and slot; valid VRF opening; admission ticket in the tally state's current or previous dynasty; valid signature; record; `get_ac_vote_head`.

**Queries**

| Function | Used by | Notes |
|---|---|---|
| `get_head` | everything | previous-slot votes before the support cutoff, current-slot votes after; never returns PENDING |
| `get_ac_proposal` | proposer at slot start | head, declarations and support bits; walks a **copy** of the store unlocked with the previous slot's votes; requires joined |
| `get_ac_vote_head` | head voters | once per slot; early when declarations are all held and one proposal is ready, else at the deadline; unlocks the **real** store; `None` when not joined or after the deadline |
| `get_ac_frame` | FG attesters at or after the support cutoff | FG source: deepest viable live fast lock voted within two slots, else the deepest viable ancestor of the highest live lock received `DEEP_FG_SOURCE_SLOTS` ago; `None` when not joined |
| `get_confirmed_node`, `get_confirmed_execution_block_hash` | engine `safe_block_hash` | deepest common ancestor of head and `latest_confirmed` |
| `update_finality` (`finality-gadget.md`) | `on_block` | raises `max_height`; justified by larger `(height, root)` descending from finalized; finalized by larger height, on the justified chain, with a viable descendant |
| `is_fg_viable_block` | frame | height at least `max_height`, or one below it when the store's justified height is below the block's or the block descends from the justified block |

Engine API: `finalized_block_hash` is the finalized block's bid `parent_block_hash`; `safe_block_hash` is `get_confirmed_execution_block_hash`.

### 4.7 A slot, in order

Fractions of `SLOT_DURATION_MS`. `p` is the aggregator's position in its committee (0 to 3), each step 5%.

| At | What |
|---|---|
| 0% | Proposal on `get_ac_proposal` |
| 25% | Head vote deadline (`get_ac_vote_head` runs without waiting for readiness). Votes are sent earlier, as soon as the head is prepared. |
| 40% + 5p% | Head vote aggregators stop collecting, and prove |
| 50% | Support cutoff: `update_confirmation` for the previous slot, **then** FG attestations on `get_ac_frame` |
| 60% + 5p% | Head vote aggregates broadcast; FG aggregators stop collecting, and prove |
| 75% | View freeze for the next slot's voters; payload attestations due |
| 80% + 5p% | FG aggregates broadcast |

### 4.8 XMSS leaves

The spec assigns no leaves. A signer takes each leaf from a counter kept per key (`get_next_xmss_leaf_index`), records it as used before it releases the signature, and never goes back, across restarts and crashes included. The slot-and-type layout this section used to list was removed on 2026-12-07 (3.3).

What the counter does not give, and the layout did: signing the same message twice now uses two leaves, and a leaf no longer tells which head vote or which round's attestation was signed. Double-signing protection therefore rests on the duty records alone: the finality signing record, the head vote signed for a slot, and Teku's existing record of proposed slots (5.8).

A devnet key is pruned to a leaf range (4.2), so the counter also has an end. A key at the end of its range signs nothing more (J1).

### 4.9 Networking

| Topic | Message | Notes |
|---|---|---|
| `beacon_block` | `SignedBeaconBlock` | XMSS proposer signature; ignore at or below the head state's `finalized_slot`; reject malformed declarations; `is_finalized_ancestor` (zero root means genesis) |
| `attester_slashing` | `AttesterSlashing` | FG slashing rules; bound `MAX_ATTESTER_SLASHING_SIZE_EIP8453` |
| `proposer_slashing`, `payload_attestation_message`, `execution_payload`, `execution_payload_bid`, `proposer_preferences` | XMSS-signed types | Gloas rules with XMSS signatures, reading states through `get_block_state` and comparing with `finalized_slot` |
| `head_vote` | `HeadVoteMessage` | global; at most two distinct data per key and slot; ignore without an admission ticket |
| `head_vote_aggregate` | `SignedHeadVoteAggregateAndProof` | one per aggregator and slot; superset rule on voters; block inclusion only |
| `attestation_aggregate` | `SignedAggregateAndProof` | exactly one committee and one round; one per aggregator and round; superset rule on bits |
| `attestation_{subnet_id}` | `SingleAttestation` | 16 subnets, `committee_index % 16`; one per validator and round for the current target; a separate seen key per validator and previous target |
| gone | `beacon_aggregate_and_proof`, `beacon_attestation_{subnet_id}`, `voluntary_exit`, `bls_to_execution_change`, sync committee and light client topics | |

`Attnets` keeps 64 bits in `MetaData` and the ENR; only the first 16 may be set. `MetaData` is `(seq_number, attnets, custody_group_count)` with no `syncnets`, served by `GetMetaData` v4 (`/eth2/beacon_chain/req/metadata/4/`), and the ENR has no `syncnets` entry.

`Status` v3 (`/eth2/beacon_chain/req/status/3/`): `finalized_slot` replaces `finalized_epoch`. `finalized_root` is `state.finalized_checkpoint.root` of the head's post-state. A peer's finalized block is checked against the latest block at or before that slot.

### 4.10 Validator

- **Keys.** An XMSS seed and a VRF seed per validator. The public key and the VRF root are in the validator record from genesis.
- **Assignment.** Committee is `validator_index % ATTESTATION_COMMITTEES_PER_ROUND` when active; slot is `compute_attestation_committee_slot(round, committee)`. No dependent root. Aggregation duties come from `aggregation_committee_window`, one epoch ahead. Head vote duties have no lookahead.
- **Head vote.** When the node prepares a head for the slot, each owned validator opens its VRF leaf for the slot and checks `get_head_vote_weight` on the voted head's post-state. With a positive weight it signs `HeadVoteData`, broadcasts and processes locally. Never two different head votes in one slot.
- **FG attestation.** At the support cutoff, in its committee's slot. `source = get_ac_frame(store)`; none means no attestation (it may attest later, until its committee's next slot, still for this round).
  - `target` is the source state's `target_checkpoint`, with the source root substituted when its root is empty.
  - `recorded` is `source_state.progress_participation[validator_index]`.
  - `entry_state` is the post-state of the target block.
  - `get_height_vote`: a vote already cast is cast again only while the source's chain does not record it; a second target at a height becomes a timeout.
  - `get_finality_vote`: the justified predecessor, or the newest pending justification of `entry_state` that the record permits.
  - Record `FinalitySigningRecord` (`targets`, `timeouts`, `finality_locks`) durably, then sign.
- **Aggregation.** Head votes for the node's prepared head, FG attestations with the majority data of the round. One proof at a time, head votes first. Broadcast only if no received aggregate already covers the signers.
- **Proposal.** `get_ac_proposal` head, declarations and support bits; the VRF proof as RANDAO reveal; up to `MAX_HEAD_VOTES` aggregates that add uncredited voters; up to `MAX_ATTESTATIONS_PQ` on-chain aggregates, each combining committees with equal data, round and epoch; `body.proof` merges the aggregates' proofs, attestations first in body and committee order, then head votes; a self-build bid with the zero signature; the signed envelope.
- **FG attestation pool.** An aggregate stays in the pool as long as a chain the node holds could still include it, also after a block included it, and the pool survives restarts.
- **Not joined.** No proposal, head vote, FG attestation, aggregate or payload attestation. Signing records survive the restart.
- **Leaf protection.** Every signature takes the next leaf of its key's counter, and the counter is saved before the signature is released.

### 4.11 Easy to get wrong

From the brief:

1. A node that joins or restarts calls `restart_available_chain` and serves no duty until `is_joined`. A node started at genesis is joined from slot 0.
2. FG aggregates stay in the pool after a block includes them, and the pool is persisted. A block's proof cannot be split back into its aggregates' proofs.
3. A validator casts its vote again when the source state does not record it.
4. leanVM claims are (public key, message) with no leaf index; merge at most 16 proofs at a time; a proof verifies only with the same leanVM protocol version.
5. There are no reference tests. Check against the executable spec.

Found while reading:

6. `advance_height` leaves `target_checkpoint.root` empty. The next `process_slot` fills it. Readers of a post-state (duties, gossip) substitute the block's own root.
7. At genesis the state says finalized height 0 with the zero root, while the store says the genesis block at height 1. `is_finalized_ancestor` treats the zero root as genesis.
8. Genesis copies `ptc_window` from the PQ state unchanged, although `compute_ptc` changes. It recomputes the aggregation committee window.
9. Attestation committees include validators that are eligible but not yet active, and validators that exit later. Aggregation bits cover every member. Only active members have duties or count.
10. `Attestation.epoch` and `round` are not signed. `epoch` picks the domain and the committees and is the epoch of the target's slot. `round` names the round the attesters signed in and nothing checks it: gossip only compares it with the round of the committee's slot, so an earlier attestation for the current target can be sent again under a later round and takes that round's seen slot.
11. `process_head_vote` uses `MIN_ATTESTATION_INCLUSION_DELAY` (1). FG attestations have no inclusion delay; one included in its own voting slot only records activity.
12. The dynasty used for a ticket differs by caller: block inclusion uses the including state's dynasty at the duty slot; the fork-choice tally uses the tally state's current dynasty; admission accepts the current or previous one.
13. `process_height_events` runs once per block, after all operations. Finalization of pending justifications comes before the target quorum check.
14. A quorum counts slashed validators in the total but not in the participating weight.
15. `get_fg_rewards` needs 256-bit arithmetic. The attester part rounds down, the proposer part rounds up, and a zero attester reward pays neither.
16. `settle_fg_slot` settles voting slot `state.slot − 1` and reads `latest_block_header.slot == state.slot` to tell whether the inclusion slot had a block.
17. Slot 0 has no reward row. Every reader checks `len(row.flags) == 0`.
18. A key with two head votes in a slot counts toward every node in the head walk and against every lock in `unlock`.
19. `on_tick` is called with the **scheduled** duty timestamp, once, and only for duties of the current wall-clock slot. A late timer skips older slots' duties.
20. The proposer unlocks a copy of the store. The voter unlocks the store itself.
21. Head vote aggregates in a block never feed fork choice. Declarations count only when backed by signed votes the node holds.
22. `store.time_ms` is the time of the last tick. Receipt times and lock expiry read it, so tick before handling any message.
23. Validator indices are append-only on a branch but two branches can give one index to different keys. Fork choice therefore identifies a voter by public key (`ACVote.pubkey`) and finds its index in the tally state (`get_ac_vote_validator_index`), which must also match the VRF root.
24. `get_deepest_node` ranks PENDING below EMPTY and FULL, so it does not sort by the raw payload status value.
25. `XMSSSignature` verification must **not** compare the signature's leaf with an expected one. Until the re-pin the spec did, and A2's code still does (A9).
26. The RANDAO mix is a hash of the previous mix, the revealed secret and `DOMAIN_RANDAO`, not an XOR.
27. A self-build bid's signature is 2,404 zero bytes, not the BLS point at infinity.

---

## 5. Design decisions

Each is the default this plan assumes. Alternatives are listed where the choice is not obvious.

### 5.1 One milestone

- `SpecMilestone`: `…, GLOAS, HEZE, PQDC`.
- **Heze is left alone** (decided 2026-12-05). Pqdc is built on top of master's Heze as it is; no commit of this plan changes Heze to follow the spec's. Where that makes Pqdc differ a little from the spec, the difference is accepted and noted in the entry that has it.
- **Config:** `SpecConfigPqdc extends SpecConfigHeze`, following `SpecConfigHezeImpl` and `HezeBuilder`. Keys keep the spec's names; `EIP8453_FORK_VERSION` and `EIP8453_FORK_EPOCH` belong to the `PQDC` milestone. The PQ and EIP-7805 keys listed in 4.2 as unused go on the reader's ignore list. When Pqdc is scheduled, any earlier fork left in the far future is pulled to Pqdc's epoch, so the schedule stays in order and those forks are overshadowed.
- **Presets:** one `pqdc.yaml` per preset (mainnet, minimal, gnosis, swift), holding the keys in use from the spec's `heze.yaml`, `pq.yaml` and `eip8453.yaml`.
- **Schemas:** `SchemaDefinitionsPqdc extends SchemaDefinitionsHeze`. Heze adds only the inclusion-list schemas, so nothing in the state or block changes, and `toVersionHeze()` callers keep working.
- **Logic:** every class extends its **Gloas** counterpart, except the epoch processor, which extends `EpochProcessorHeze`. Heze's other logic is inclusion lists, which the spec's Heze no longer has. EIP-8365's deposit rule is in EIP-8453's lineage since the re-pin (3.3), so `apply_pending_deposit` must apply it to match the executable spec.
- **Fork versions:** the genesis state's `fork.previous_version` is whatever the PQ genesis input carried. Teku's schedule reports the EIP-8453 version for both. Domains and fork digests use the current version from epoch 0 on, so the difference is only visible in the state. **[inferred]**; **[verify]** in L1 that nothing compares the state's `fork` with the schedule's genesis fork.

### 5.2 Porting

A port is a commit of this plan like any other: under the size limit, with its tests, reviewed. For each one:

- Take the file at the branch tip (`git show origin/pq-devnet-1:<path>`), not from the commit that first added it; later fixes are included that way.
- Rename `Pq` to `Pqdc` in fork-specific names and move it to a `pqdc` package. Fork-independent crypto (`infrastructure/xmss`, the VRF tree, the leaf record) keeps its names.
- Remove what depends on the PQ or EIP8483 milestones, the REST API or the remote validator client.
- Re-read it against the spec at `3c1ea7b3a`. Section 3.3 lists where the branch is known to be behind.
- Port its unit tests with it.

To review a port against its source:

```bash
git diff --no-index <(git show origin/pq-devnet-1:<old path>) <new path>
```

### 5.3 Build standalone, switch late

Until the switch commit (F9), `SchemaDefinitionsPqdc` and `SpecLogicPqdc` behave as Gloas. New containers and logic classes are constructed directly in their own tests. This keeps every intermediate commit green, at the cost of a period where the milestone is not yet the real fork.

Tests that run on "all milestones" stop at Heze unless they name Pqdc (commit B1), so the switch does not have to touch them.

After the switch, the node cannot run a network until fork choice (phases G, H), block production (I) and duties (J, K) exist. Unit and fixture tests cover the gap.

### 5.4 Types shared with older forks

| Type today | For Pqdc | Why |
|---|---|---|
| `Validator`, one packed class with a BLS key | `Validator` becomes an interface. The existing class is `ValidatorPhase0`; `ValidatorPqdc` has nine fields. `getPublicKey()` throws on a Pqdc validator; `getXmssPublicKey()` and `getVrfRoot()` are added. | `BeaconState.getValidators()` needs one element type. Readers of balances and epochs are untouched. |
| `Builder`, one class | Interface, with `BuilderGloas` and `BuilderPqdc` | same |
| Signed block, header, bid, envelope, proposer preferences | One class each, as today. The schema decides whether the signature field is BLS or XMSS. `getSignature()` throws on an XMSS-signed object; `getXmssSignature()` is added. | A generic signature type would touch about 180 files. |
| `AttestationData`, `Attestation`, `IndexedAttestation`, `AttesterSlashing`, `SingleAttestation`, aggregate and proof | A separate family: `AttestationDataPqdc`, `AttestationPqdc`, `IndexedAttestationPqdc`, `AttesterSlashingPqdc`, `SingleAttestationPqdc`, `AggregateAndProofPqdc`, `SignedAggregateAndProofPqdc`. They do not implement Teku's `Attestation`. | `Attestation.getData()` returns the shared five-field `AttestationData`, which has no meaning here. |
| `BeaconBlockBody` getters | `getAttestations()` and `getAttesterSlashings()` return empty legacy lists; the real ones come from `getFgAttestations()` and `getFgAttesterSlashings()`. `getRandaoReveal()` throws; `getVrfRandaoReveal()` is added. Deposits, exits, BLS changes, payload attestations and the sync aggregate report none. `getEth1Data()` throws, since the body has none; **[verify]** in D10 that only code Pqdc replaces reads it. | Generic code that walks a block's operations sees none, which is true, rather than throwing. |

Alternative for attestations: implement `Attestation` and throw from `getData()`. Rejected: it has many callers, and each would fail at run time.

### 5.5 State accessors

`BeaconStatePqdc extends BeaconStateGloas`, so `toVersionGloas()` and `toVersionAltair()` keep working.

| Accessor | On a Pqdc state |
|---|---|
| Sync committees, epoch participations, `getJustificationBits()`, `getPreviousJustifiedCheckpoint()`, the eth1 data, its votes and deposit index, `getDepositRequestsStartIndex()` | throw `UnsupportedOperationException`. Only code the fork removes or replaces reads them. |
| `getFinalizedCheckpoint()` | adapter: `Checkpoint(compute_epoch_at_slot(finalized_slot), finalized_checkpoint.root)` |
| `getCurrentJustifiedCheckpoint()` | adapter, with the slot of the newest pending justification, or `finalized_slot` when nothing is pending |
| New | `getTargetCheckpoint()`, `getPreviousTargetCheckpoint()`, `getJustifiedHeightCheckpoint()`, `getFinalizedHeightCheckpoint()`, `getTargetSlot()`, `getPreviousTargetSlot()`, `getFinalizedSlot()`, the participation lists, `getPendingFinality()`, `getHeadVoteParticipation()`, `getDynasty()` and its two start slots, `getAcSnapshots()`, `getRewardHistory()`, `getRewardedFlags()`, the preregistration lists, `getAggregationCommitteeWindow()` |

The adapter exists because about 40 main files outside the spec module read the finalized checkpoint (sync, status, logging, storage). The synthesized epoch is the epoch **containing** the finalized block, so its start slot can be before that block. Casper FFG code assumes the opposite (block at or before the epoch start). Commit H6 audits the callers that use the epoch start slot; known suspects: `ForkChoiceUtil.blockDescendsFromLatestFinalizedBlock`, `StoreTransactionUpdatesFactory` (pruning), `AnchorPoint`, `PeerChainValidator`, `CombinedChainDataClient` finalized-slot queries. Pqdc's own code never uses the adapter.

### 5.6 Old concepts and what replaces them

| Teku concept | In Pqdc |
|---|---|
| BLS keys, `BLSSignatureVerifier`, signature batching | XMSS keys, `XmssSignatureVerifier`; attestation signatures only inside proofs |
| `ValidatorIndexCache` keyed by BLS key | a lookup keyed by XMSS key |
| Beacon committees, `get_committee_count_per_slot`, committee caches | attestation committees by validator index; aggregation committees from the window |
| Aggregator selection proofs | membership of the aggregation committee |
| `ForkChoice`, protoarray, proposer boost, late-block re-org, fast confirmation rule | the new fork choice (5.7) |
| Store justified and finalized `Checkpoint` | written from the FG store through the 5.5 adapter |
| `ValidatorStatuses` built from participation flags | not built; epoch processing reads validators directly |
| `AttestationManager`, `AggregatingAttestationPool`, attestation gossip validators | FG attestation pool and head vote pools with their own validators |
| Sync committee services, exit and BLS-change pools, light client | not started |
| Attestation subnet from slot and committee count | `committee_index % 16`, fixed per validator |

### 5.7 Fork choice, new

Three layers, none of them built on `ForkChoice` or protoarray.

**1. The block tree** (`PqdcBlockTree`, in the `storage` module beside protoarray, because the store owns and rebuilds it).

- Blocks from the finalized block to the tips: root, slot, parent, the bid's block hash and parent block hash, whether the payload is verified, and the facts captured from each post-state (target height, dynasty, justified and finalized height checkpoints).
- Node identity is (root, payload status), as in Gloas.
- It implements the Gloas tree helpers of section 4.6 from the spec text, and holds the PTC vote arrays.
- It has no weights and no viability flags. It is a tree, not a scoring engine.

**2. The rules** (`tech.pegasys.teku.statetransition.forkchoice.pqdc`): `AcStore` (the new store fields), `FinalityGadget` (frame, viability, `update_finality`), `AvailableChain` (votes, weights, head walk, locks, confirmation, unlock), `PqdcForkChoiceRules` (handlers and queries). Synchronous, single-threaded, a direct port of the spec. Tests build a `PqdcBlockTree` by hand and replay fixtures from the executable spec.

**3. The service** (`PqdcForkChoice`): what the node calls. Imports blocks and payloads (state transition, then the rules), feeds head votes and PTC messages, ticks, selects the head and updates `RecentChainData`, tells the execution engine.

**Seams with the rest of the node** (both are extractions with no behaviour change):

| Seam | Today | Change |
|---|---|---|
| The store's block index | `Store`, `StoreBuilder`, `UpdatableStore` and `RecentChainData` name protoarray's `ForkChoiceStrategy`. Storage calls only `contains`, `getBlockData`, `getBlockRootsAtSlot`, the three `processBeaconBlock…` walks and `applyUpdate`. | They hold an interface (`BlockMetadataStore` plus `ReadOnlyForkChoiceStrategy`). Protoarray's strategy and `PqdcBlockTree` both implement it. The store creates the tree when the genesis milestone is Pqdc. |
| Chain import | Six classes call `ForkChoice` directly. | An interface with `onBlock`, `onExecutionPayloadEnvelope`, `processHead`, `onTick`, `onPayloadAttestationMessage` and the optimistic-head subscription. `ForkChoice` and `PqdcForkChoice` implement it. `BeaconChainController` picks one at startup. |

A Pqdc network is Pqdc from slot 0, so nothing switches at run time.

**Storage is reused** (open question a): blocks, states and payloads stay in `RecentChainData`, `Store` and the database. The store's `Checkpoint`s are written from the FG store through the adapter, so pruning and the database keep working. Vote trackers and the proposer boost root stay unused.

**Threading and time.** Everything runs on one fork-choice thread, as today. No locks. Before any handler the rules are ticked to the wall clock. Scheduled duty timestamps (slot start, head vote due, support cutoff) are dispatched from `SlotProcessor`, the way attestation due is today.

**Cost.** Each evaluation is O(nodes × votes) over the tree between the finalized block and the tips. That tree is small while finality is fast. Acceptable for a devnet; measure before optimising.

### 5.8 Persistence and restart

| Data | Kept across a restart | Where |
|---|---|---|
| Blocks, states, payloads | yes | existing database |
| FG store: justified and finalized `HeightCheckpoint`, `max_height`, locks with their expiry, `latest_confirmed` | yes | one small file in the beacon data directory, written on change (default: `FileKeyValueStore`). Alternative: a database variable, atomic with the finalized checkpoint but touching the storage schema. |
| FG attestation pool | yes | file in the beacon data directory |
| Head votes, saved confirmations, receipt times, prepared head, PTC votes | no | dropped by `restart_available_chain`; rebuilt from the wire |
| `FinalitySigningRecord` per key | yes | next to the key's leaf counter, written before signing |
| Leaf counter per key | yes | one small file per key, written and synced before a signature is released |
| Head vote already signed | yes | a per-key record of the last slot voted and its head, written before signing. The leaf no longer identifies it (4.8). |

On startup: load, rebuild the tree from stored blocks, call `restart_available_chain(now)`, and expose `isJoined()` to every duty path.

### 5.9 Genesis

- **Input:** a PQ genesis state in the layout of 4.4, for example from the ethpandaops `pq` genesis generator with PQ at epoch 0. The generator must follow the PQ spec from `2f2bf7128` on, where PQ moved onto Heze and lost the eth1 fields. pq-devnet-2's follows `66f143ec` and writes the older layout. **[verify]** before L3 which generator the first devnet uses.
- **Reading it:** `PqGenesisStateSchema`, the PQ layout of section 4.4, used for nothing else.
- **At load:** when Pqdc is at epoch 0, read the state's `fork.current_version` (SSZ bytes 52 to 56). If it is the configured EIP-8453 version, parse as a Pqdc state. Otherwise parse as a PQ genesis and apply `initialize_genesis_state`. Do not compare with a PQ version from the config: a generated genesis carries its devnet's own.
- **Genesis block:** the existing `BeaconBlock.fromGenesisState` with `createGenesisBody(state)`, an empty body carrying the state's latest bid. **[verify]** in E12 that its body root equals `get_genesis_block(state)`'s.
- **Tests:** genesis states come from fixtures written by the executable spec (section 6), built with the spec's own test keys. `PqdcTestKeys` reproduces those keys' VRF secrets and proofs in Java, so tests can build blocks on a fixture genesis.

### 5.10 Validator client, in process

The existing validator client is reused: its service, key loading, timing channel and block production duty. Pqdc's duties are new classes beside the old ones.

New `default` methods on `ValidatorApiChannel`, throwing `UnsupportedOperationException` unless overridden. Only `ValidatorApiHandler` implements them. The remote handler is not touched.

| Method | Purpose |
|---|---|
| `getValidatorIndicesByXmssKey(keys)` | owned validators are found by XMSS key; the state has no BLS keys |
| `getFinalityAttestationContext(slot, indices)` | source, target with its root filled, target epoch, `recorded` per validator, and the entry state's finality candidates |
| `sendFinalityAttestations(list)` | validate, pool, publish on the subnet |
| `getHeadVoteWeights(slot, head, secrets by index)` | ticket weight on the voted head's post-state. An in-process shortcut: a remote client would have to evaluate tickets itself. |
| `sendHeadVoteMessages(list)` | validate, apply to fork choice, publish |
| `getAggregationDuties(epoch, indices)` | FG and head vote aggregator slots and positions from the window |
| `createFinalityAggregate(slot, committee)`, `sendFinalityAggregateAndProofs(list)` | the beacon node builds the aggregate and its proof; the validator signs |
| `createHeadVoteAggregate(slot)`, `sendHeadVoteAggregateAndProofs(list)` | same for head votes |
| `createUnsignedBlockWithVrfReveal(slot, reveal, …)` | block production takes the VRF proof in place of a BLS reveal |

New events on `ValidatorTimingChannel`: head vote prepared (slot, head), FG attestation due, and the four aggregation instants.

A validator keeps its BLS identity inside the client (key files, logging) and gains an `XmssSigner`. Duties use the validator index found by XMSS key.

### 5.11 Crypto and keys

- **No process-wide crypto switch** (raised in review, 2026-12-02). The crypto module always verifies. Whoever checks a signature is given an `XmssSignatureVerifier` (`LEAN_XMSS` or `NOOP`, commit A2), the way `BLSSignatureVerifier` is passed today. The Pqdc spec logic is given its verifier and its proof backend when the `Spec` is built: `SpecFactory` always passes the real ones, a test names what it wants (F1, A5). The port instead flips two static switches, `XmssConstants.verificationDisabled` and `StarkBackend`; neither is carried over.
- Unit and fixture tests build their spec with the no-op verifier and stub proofs, as the spec's own tests run with XMSS inactive. A small real-crypto set signs with leanXMSS and proves with leanVM.
- On a Pqdc network the node starts leanVM by default and logs `LeanPq.protocolVersion()`. Nodes interoperate only when it matches.
- **Devnet keys:** derived from a mnemonic with ERC-8517, as pq-devnet-2 derives them. The account seed is the key at `m/5326/3600/<chain_id>/<role>/<account>` of a hardened HMAC-SHA512 tree over the BIP-39 seed, and the two seeds are `HKDF-Expand(account_seed, "leanXMSS key" | "VRF key", 32)`. `chain_id` is the network's `DEPOSIT_CHAIN_ID`, role 0 is a validator, and the account is the index in the validator's EIP-2334 path (A8, J3). pq-devnet-1's derivation from the BLS secret key is not implemented. A VRF tree takes about 7 minutes on one core to derive, once per key (A7, on lean-pq 0.19.2; not measured on 0.22.0); the loader takes precomputed states where offered and caches what it builds.
- **Key range.** A devnet key is built over its first 2^20 leaves (17 s, 4.2), which at three signatures a slot lasts about 24 days of 6-second slots. The range is part of the public key, so the tool that writes the genesis state must prune the same way. **[verify]** with the genesis generator before J3; the alternative is full keys at 19 hours each.

### 5.12 What a Pqdc node does not start

The legacy attestation pipeline (`AttestationManager`, the aggregating pool, attestation and aggregate gossip validators), sync committee services, the exit and BLS-change pools, the light client, the fast confirmation rule, eth1 data voting, and the REST API. `BeaconChainController` decides by the genesis milestone (commit L2). The in-process validator client does not need REST.

---

## 6. Checking against the executable spec

EIP-8453 has no reference vectors and is not in the spec's test generators (`TESTGEN_FORKS` is the mainnet forks, Gloas, Heze, PQ; the test helpers have no EIP-8453 fork name). There is no PQ milestone in Teku either, so the PQ vectors do not apply. The executable spec is built, so we make our own fixtures, for the PQ-layer rules as well.

### 6.1 Fixture generator

- **Scripts:** `gen_<suite>.py` in the Teku repository, kept in the test resources next to the fixtures they write and not in the root `scripts/` (asked for in the review of A6, 2026-12-03: the root is too prominent a place for test-only helpers). The spec fixtures' generators go in a `generators` directory beside `fixtures`. Run them with the spec checkout's interpreter:

  ```bash
  git -C /Users/work/projects/consensus-specs rev-parse HEAD   # must print 3c1ea7b3a...
  cd /Users/work/projects/teku/ethereum/spec/src/test/resources/tech/pegasys/teku/spec/pqdc
  /Users/work/projects/consensus-specs/.venv/bin/python generators/gen_ssz.py --out fixtures
  ```

  `.venv/bin/python` is the interpreter `make pyspec` set up. A script reads the spec commit from the checkout it imports the spec from, as `gen_vrf_kat.py` does (A6), so it runs from any directory. Whether the fixtures sit in the test resources or in the test fixtures' resources, which other modules can read, is settled in C5 **[verify]**.

- **Imports:** `eth_consensus_specs.eip8453.minimal as spec`, `eth_consensus_specs.pq.minimal as pq` for the pre-genesis state, and the spec's test helpers for genesis and keys (`helpers/genesis.py`, `helpers/keys.py`).
- **Crypto in fixtures:** `xmss.xmss_active = False`, so signatures and proofs are stubs. The tests that replay them build their spec with the no-op verifier and stub proofs (5.11). VRF proofs are real Merkle proofs and are always checked.
- **Output:** `<suite>/<case>/meta.yaml` plus `*.ssz_snappy`, the layout of consensus-spec-tests. `meta.yaml` records the spec commit. A Teku test fails if any fixture names a different commit than `README.md` pins.
- **Size:** minimal preset, at most 64 validators. Keep the whole fixture tree under about 2 MB.
- **Loader:** `PqdcFixtures` in `ethereum/spec` test fixtures, used by tests in `ethereum/spec`, `storage` and `ethereum/statetransition`.

**Checked on 2026-12-01** at `9491e4a02`, with the spec's own interpreter. The first two, and `process_slots` to slot 9 without its timing or duty count, were run again at `cfb6959e4` on 2026-12-05 and at `3c1ea7b3a` on 2026-12-07, and hold:

- `eth_consensus_specs.eip8453.minimal` imports in under a second.
- `create_genesis_state(pq, …)` builds a 64-validator PQ genesis in half a second; `initialize_genesis_state`, `get_genesis_block` and `get_forkchoice_store` accept it, and the store is joined at genesis.
- `process_slots` to slot 9 takes 0.07 s and opens 16 duties per slot from slot 1 (two committees of eight).
- The helper's `get_vrf_proof(index, slot)` passes `is_valid_vrf_proof`.
- `get_head_vote_weight` at slot 1 gives 18 tickets among the 64 validators (16 expected).
- Committee slots in round 0 are `[0, 0, 1, 1, 2, 2, 3, 3]`.

So the approach works without touching the spec repository.

Two things the scripts must do themselves:

- **Override the config** so every fork epoch is 0 (`spec.config = spec.config._replace(…)`). The default has `EIP8453_FORK_EPOCH` far in the future, and functions such as `get_head_vote_weight` return nothing before the fork epoch.
- **Build blocks by hand** from the spec's own functions (`process_slots`, the `validator.md` helpers, a `Store` for fork choice). The block-building helpers know PQ but not EIP-8453. Arguments must be SSZ-typed (`spec.Slot(1)`, `spec.ValidatorIndex(i)`), not plain integers.

### 6.2 Suites and gates

| Suite | Content | Gate for |
|---|---|---|
| `ssz` | per container: one default and one random instance, bytes and root | phase D |
| `helpers` | tables: leaf indices, committee slot schedule, lottery seat indices and ticket weights, `get_fg_rewards` over delays, validator weights | phase E |
| `genesis` | PQ genesis in; Pqdc genesis state root and genesis block root out | E12 |
| `operations` | pre-state, operation, post-state (or "invalid"): RANDAO, bid, proposer slashing, attester slashing, attestation, head vote | phase F |
| `epoch` | pre and post for each epoch step that changed | E9, E10 |
| `transition` | pre-state, blocks, post-state: empty slots; attestations that justify and finalize; a timeout advance; head votes and builder payment credit; a dynasty advance and a snapshot rollover; missed duties and inactivity | F11 |
| `fork_choice` | steps (tick, block, envelope, head vote) with expected head, checkpoints, locks, confirmation, prepared head, FG source | G9 |
| `validator` | decision tables for `get_height_vote`, `get_finality_vote`, `record_finality_attestation` | J8 |

### 6.3 Other checks

- **Independent input:** none at the moment. The Go-built `pq_genesis_minimal.ssz` on the port source has the PQ state layout from before the re-pin and no longer decodes (its first offset is 11,249 where the fixed part now ends at 11,157), so the roots this plan recorded for it at `9491e4a02` are void. Until a generator follows the new layout (5.9), E12 is checked against genesis states the executable spec builds itself. A spec-built 64-validator genesis is 21,629 bytes as a PQ state and 24,676 bytes after `initialize_genesis_state`; its roots depend on the helper's keys and are recorded with the fixture.
- **Known-answer tests for leanXMSS:** the spec's `xmss_kat.json` (verified only) and `xmss_pruned_kat.json`, a key and signature made by the spec's test helpers (A10). EthLib removed leanXMSS and its vectors on 2026-12-04, so the 46 vectors of A2 went with A10.
- **Real proofs (optional):** a leanVM proof made by the pyspec (`stark.leanvm_active = True`) verifies in Teku, and one made by Teku verifies in the pyspec.
- **End to end:** one node with its validators in process on the minimal preset, then two nodes.

### 6.4 What fixtures do not cover

Gossip rules, timing, persistence, key handling and the validator duty flow are tested by unit tests written from the spec text. Treat every such test as needing a second read against the spec at review.

---

## 7. Commit plan

106 commits for version 1 in 14 phases, roughly 70,000 lines, plus 7 deferred commits in phase O. Each entry: what the spec says, what it ports, what changes, what the tests are, and an estimated size.

| Phase | Commits | Ends when | Can overlap with |
|---|---|---|---|
| A. Crypto foundation | A1–A10 | leanXMSS known-answer tests pass; a leanVM proof verifies; ERC-8517's test cases pass | B, C |
| B. Milestone skeleton | B1–B5 | PQDC at genesis runs as Gloas | A, C |
| C. Groundwork in shared types | C1–C5 | no behaviour change; fixtures load | A, B |
| D. Containers | D1–D11 | every container's root matches the executable spec | |
| E. State transition helpers | E1–E12 | helper, epoch and genesis fixtures pass | |
| F. Block processing and switch | F1–F11 | operation and multi-block fixtures pass | G |
| G. Fork choice rules | G1–G9 | fork-choice fixtures pass on the standalone rules | F, J |
| H. Fork choice in the node | H1–H8 | an imported test chain has the right head and finality in `RecentChainData` | J |
| I. Pools and block production | I1–I6 | the node builds valid blocks from its pools | J |
| J. Keys and signing | J1–J8, without J6 | a validator signs every Pqdc message with real XMSS, with leaf protection | G, H, I |
| K. Validator duties | K1–K6 | duties run in process against a test beacon node | |
| L. Genesis start, one node | L1–L4 | one node with real crypto finalizes; restart behaves | |
| M. Networking | M1–M10 | gossip and status rules implemented and unit-tested | L |
| N. Two nodes | N1–N2 | two Teku nodes stay in consensus | |
| O. Deferred | O1–O7 | execution requests processed; keystores and key generation | any time after F |

Earliest end-to-end result: after phase L, without networking.

Fixtures grow with the code. A commit whose tests name a fixture suite also adds that suite's cases to its generator script (`gen_helpers.py`, `gen_operations.py`, `gen_epoch.py`), and those Python lines count toward the commit.

### Phase A. Crypto foundation

Fork-independent. A1 to A5 are ports; A6 wraps the library where the port had its own code. A7 and A8 follow pq-devnet-2 (section 1, "Devnet targets"). A9 follows the re-pin of 2026-12-05 and A10 that of 2026-12-07 (3.3).

**A1 · Add the leanXMSS module with its value types** (~450)
- Port: `infrastructure/xmss/build.gradle`, `XmssPublicKey`, `XmssSignature`, `XmssSecretKey`, `XmssConstants`, `XmssValueTypesTest` (#11652).
- Change: new Gradle module in `settings.gradle`; `io.github.crate-crypto:lean-pq:0.19.0` in `gradle/versions.gradle`. `XmssSignature.getLeafIndex()` reads the 4-byte little-endian prefix; `XmssSignature.empty()` is all zeros. It also carried the port's static test switch, `XmssConstants.verificationDisabled`, which A2 removes.
- Tests: sizes, leaf parsing, the empty signature, round trips.

**A2 · Sign and verify with leanXMSS** (~700 plus vectors)
- Spec: `xmss_sign`, `xmss_verify`, `xmss_get_leaf_index`; `utils/xmss.py`.
- Port: `Xmss`, `XmssSigningKey` without its cache code, `XmssTest`, `XmssEthLibVectorsTest`, the 46 EthLib vector files, `xmss_kat.json`.
- Change: `verify` checks the signature's leaf prefix before calling the library (A9 takes this out again); a key handle is closeable; `prepare(leaf)` builds the bottom tree ahead of signing. `XmssSignatureVerifier` (`LEAN_XMSS`, `NOOP`) replaces A1's static switch: `Xmss.verify` always verifies, and a caller that must not is given `NOOP` (5.11).
- Tests: every EthLib vector and the spec's known answer; a signature at another leaf is rejected; both verifiers.

**A3 · Save and reload signing-tree caches** (~300)
- Port: the cache half of `XmssSigningKey`, `XmssSigningKeyCacheTest` (#11710, #11758).
- Change: `cacheToBytes`; `Xmss.loadSigningKey(secretKey, publicKey, cache)`; `cachedBottomTrees`; a key keeps its last 4 bottom trees. The key reports each bottom tree it builds (`prepare`'s result, `onBottomTreeBuilt`), which is when J5 saves the cache. `Xmss.publicParameter` waits for its only user, O7.
- Tests: a reloaded key signs identically; a cache for another key or seed is refused, and so is a tampered or malformed one; a new bottom tree is reported once; the cache keeps the last four.

**A4 · Prove, merge and verify with leanVM** (~450)
- Spec: `utils/stark.py`, the leanVM branch.
- Port: `XmssAggregator`, `LeanVmAggregator`, `LeanVmAggregatorTest` (#11732).
- Change: it follows `stark.py` line by line. Claims are (public key, message) and a proof is of their set; `prove` takes one signature per claim; `merge` verifies every child, even a single one, and folds 16 at a time; nothing to prove means an empty proof; any library error while verifying means "does not verify" (the port threw unless the error text named the proof). Claims and signatures are typed (`XmssPublicKey`, `XmssSignature`). `protocolVersion()` is exposed and pinned by a test.
- Tests: prove and verify four signatures; merge two proofs; merge 17 children; a proof against fewer, more or other claims fails; the empty cases; the protocol version.

**A5 · Add the proof backend to the spec module** (~850)
- Spec: `stark_prove_aggregates`, the EIP-8453 `stark_merge_proofs(proofs, statements)`, `stark_verify_aggregates`; `XMSSAggregateStatement`.
- Port: `XmssAggregateStatement`, `LeanVmStark` and the stand-in, with their tests, into `spec/logic/versions/pqdc/crypto`. The port's `StarkProver` and `StarkProofVerifier` become one interface, `StarkBackend`, with the records `SignedStatement` and `ProvenStatements`. The port's `XmssSignatureVerifier` is not needed: A2's is used.
- Change: `StarkBackend.NOOP`, `concatenated(signatureVerifier)` and `leanVm(aggregator)` are the spec's three kinds (XMSS inactive, the stand-in, leanVM), handed to whoever proves or verifies. It is not the port's static switch (5.11). Statements and signatures are typed. The port's proof-size and mergeability hints wait for the pools that need them (phase I). `ethereum:spec` now exposes `infrastructure:xmss`, so the distribution carries the `lean-pq` jar (17 MB, with natives for Linux, macOS and Windows) from this commit on. Whether the leanVM kind's aggregator starts leanVM when the spec is built or on first use is decided in F1 **[verify]**.
- Tests: the stand-in over a fake signature check and over real signatures, with the hash of its proof taken from `stark.py`; statement-to-claim conversion; the no-op kind; a wrong leaf passes leanVM but fails the stand-in, which documents trap 4 (A9 takes this out again).

**A6 · Build VRF trees and proofs with lean-pq** (~450)
- Spec: `compute_vrf_secret`, `compute_vrf_leaf`, `compute_vrf_node`, `compute_vrf_root`, `compute_vrf_proof`, the walk in `is_valid_vrf_proof`.
- Change: `VrfTree` (derive from a seed, root, proof for a slot, cache out and in) and `Vrf.verify`, in `infrastructure/xmss` over `lean-pq`'s `VrfKey` and `vrfVerify`. This replaces the port's own tree, `VrfKeccak`, `VrfTree` and `VrfProver` (about 1,250 lines with tests), which predate the library's (decided 2026-12-02). `gen_vrf_kat.py`, in the test resources next to the `vrf_kat.json` it writes, takes the known answers from the executable spec.
- Tests: the verifier on the spec test helper's proof, with every chunk tampered in turn; a tree's secret and lowest siblings against `compute_vrf_secret` and `compute_vrf_node`, at slot 5 and at the last slot, 2^31 - 1; proofs open only their slot; the cache round trip, and a cache of another seed or root is refused. The tests derive trees of 64 slots, because the full tree is too slow for a test.
- What was checked against the executable spec:
  - The library's verifier accepts the spec test helper's proofs and rejects them for another slot, as `is_valid_vrf_proof` does. It rejects every slot from 2^31 on.
  - A key's secrets equal `compute_vrf_secret`, and its nodes equal `compute_vrf_node` wherever the subtree lies inside the key's slot range. Subtrees outside the range are padded, so a key over part of the slots has another root (its proofs are still valid under that root). A key must cover `[0, 2^31)` to have `compute_vrf_root`, and that is the only tree the public API derives.
  - Building a key is single-threaded and linear in its slots: 2.27 million slots per CPU second on an M4 Max core, measured from 2^20 to 2^28 slots on lean-pq 0.19.0. 0.19.2 is faster (A7).
  - The full tree was derived once through `VrfTree.derive`, outside the tests: 16.5 minutes on 0.19.0 (992 s of CPU, the same on the clock). Its cache is 1 MiB (8 bytes of range, then 2^15 nodes), reloads in 75 ms and gives a proof in 34 ms. Its proofs at slots 0, 5, 123456789 and 2^31 - 1 verify under its root and fail for the neighbouring slot.
  - The library's Python binding gives the same root for that seed, and there the proofs at those four slots carry the spec's secret and lowest eight siblings.
  - A cache of another seed, another root or with one bit flipped is refused.
- Not covered: the port's `VrfLeafZeroState`, the 1,028-byte state per validator that devnet tooling precomputes. The library has no counterpart, so J4 decides whether Teku still needs its own hashing for it.
- For J3: a tree over the first 2^20 slots derives in half a second and is valid under its own root. If a local devnet's genesis is ours to make, that gives it keys at once. The factory for such a tree is package-private for now, used by the tests.

**A7 · Update lean-pq to 0.19.2** (1 line, plus this plan)
- Port: #11872 on `origin/pq-devnet-2`.
- Change: the pin in `gradle/versions.gradle`. pq-devnet-2 runs leanVM v0.19.2 and accepts 0.19.0. 0.19.1 hashes VRF subtrees in batches; 0.19.2 fixes zkDSL compiler and Go binding bugs.
- Tests: none added. The 114 tests of `infrastructure:xmss` and of the proof backend pass unchanged on 0.19.2: every EthLib vector, the spec's known answers for signatures and VRF trees (taken with `py-lean-pq` 0.19.0), and the protocol version, still 1.
- Checked outside the tests on 2026-12-04, on an Apple M4 Max:
  - Teku's proof of the spec's known-answer signature is byte-identical to the one `stark.py` makes on `py-lean-pq` 0.19.0. Each side verifies the other's and rejects it for another message.
  - A VRF key builds at 4.9 million slots per CPU second, against 2.2 million on 0.19.0 in the same run (2^22 to 2^26 slots). It is still single-threaded. A full tree takes 7 minutes (422 s of CPU, the same on the clock).
  - pq-devnet-2's check values hold. For accounts 0 and 1 of ethereum-package's default mnemonic on chain 3151908, the seeds give the note's leanXMSS public keys through `Xmss.derivePublicKey` (about a second each) and the note's VRF roots through `VrfTree.derive`. The seeds came from ERC-8517 written over the JDK's own HMAC and PBKDF2, which also gives the ERC's five test cases.
  - `Xmss.derivePublicKey` gives the public key that ERC-8519's keystore vectors name for their leanXMSS seed.

**A8 · Derive key seeds from a mnemonic** (done; 669 lines)
- Spec: ERC-8517 at `c431c065`: the BIP-39 seed, the hardened HMAC-SHA512 tree under the master domain `Ethereum PQ seed`, the account seed at `m/5326/3600/<chain_id>/<role>/<account>`, and the two seeds expanded from it with HKDF over SHA-256.
- Port: `Erc8517`, `Erc8517Seed` and their tests (#11848 on `origin/pq-devnet-2`), in `infrastructure/bls-keystore`.
- Change: the two seeds come back as a pair of their own, `PqValidatorSeeds`. The port's `PqKeyStoreSecrets` belongs to #11675's keystore, which is not ported. The helper that reads the account from an EIP-2334 signing-key path stays, for J3. The parser of an ERC-8517 account path is left out: only the ERC-8519 keystore reads one, and it comes with that keystore. The code was read against the ERC's text at `c431c065` and its five test cases compared value by value.
- Tests: the ERC's five test cases, down to the master node; a seed outside 16 to 64 bytes, a chain ID outside `[1, 2^31)`, an unknown role and an account from 2^31 on are refused; whitespace around a mnemonic read from a file does not change the seed; the seeds do not print. 53 tests.

**A9 · Verify signatures at any leaf** (~300)
- Spec: `xmss_verify(pubkey, message, signature)`, `XMSSAggregateStatement(pubkeys, message)`, `utils/xmss.py` and `utils/stark.py` at `cfb6959e4` (3.3).
- Change: code of A2 and A5, which were written against `9491e4a02`. `XmssSignatureVerifier.verify` and `Xmss.verify` lose the leaf argument and the prefix comparison. `XmssAggregateStatement` loses `leafIndex`, and the stand-in stops passing it. `XmssSignature.stub()` is the spec's constant `0x11` bytes. `XmssSignature.getLeafIndex()` stays: the leaf record (J1) and logs read it.
- Tests: the spec's known answer and every EthLib vector still verify; "a signature at another leaf is rejected" and "a wrong leaf fails the stand-in" are removed; the stand-in's proof hash from `stark.py` is unchanged, since the proof is the same signatures.
- Not covered: `vrf_kat.json` still names `9491e4a02`. The VRF functions did not change; its generator is run again when the next fixture is added.

**A10 · Move to lean-pq 0.22.0** (done; about 250 lines added and 420 removed, plus the EthLib vector files)
- Spec: `py-lean-pq==0.22.0`, `utils/xmss.py`, `xmss_kat.json` at `3c1ea7b3a` (3.3).
- Change: code of A1 to A6. `lean-pq` 0.22.0 in `gradle/versions.gradle`. `XmssConstants.SIGNATURE_SIZE` is 1,556. `XmssSigningKey` loses bottom trees: `prepare`, the cached-tree set, `bottomTreeOf` and the cache-size setting go, since the library has none of them. A key is always built over a range, both ends included: `Xmss.loadSigningKey(secretKey, firstLeaf, lastLeaf)` and `Xmss.derivePublicKey(secretKey, firstLeaf, lastLeaf)`; there is no full-key load, which would take 19 hours. The key reports its range, and signing outside it is refused before the library is called. A cache is one blob that the library checks itself, so `cachedBottomTrees` and Teku's own layout checks go. `VrfTree.derive(seed)` is the library's full tree and the ranged one maps to `fromSeedPruned`, whose end is excluded. The protocol version the tests expect is 5.
- Tests: the spec's new known answer verifies (its key cannot be rebuilt, see 4.2); `xmss_pruned_kat.json`, written by `gen_xmss_pruned_kat.py` from the spec's test helpers, gives the public key and signature of a key over the first 1,024 leaves; a key signs at both ends of its range and refuses the leaves next to it; another range gives another public key; the cache round trip, and a cache of another range, seed or public key or with any bit flipped is refused; `vrf_kat.json` generated again (unchanged but for the commit) and the stand-in's proof hash from `stark.py` at the new pin. The 46 EthLib vectors and `XmssEthLibVectorsTest` are removed: EthLib dropped leanXMSS on 2026-12-04 and has no vectors for the 1,556-byte scheme. 54 tests in `infrastructure:xmss`, 16 in the proof backend.
- Not covered: a full-tree `VrfTree.derive(seed)` (7 minutes) is not run in the tests; byte-identity of leanVM proofs with `stark.py` on 0.22.0 (4.2).

### Phase B. Milestone skeleton

The model is `228779f8ba`, "Add barebone Heze fork" (#10398): 106 files and 2,444 added lines in one commit, split here into five.

The enum constant cannot land on its own (found when B1 was built, 2026-12-03). The build runs with `-Werror`, so every switch over the milestone has to name it. The REST API's version enum is generated from it. Tests that walk the enum would ask for a spec that does not exist yet. B1 carries that sweep and nothing else; the config follows in B2.

**B1 · Add the PQDC milestone** (~250 changed lines in 108 files, 61 of them one-line JSON fixtures)
- Change: `SpecMilestone.PQDC`, after `HEZE`. No config carries it yet: its fork version and epoch lookups are empty and `SpecVersion.create` makes no version for it, until B2 and B4.
- Switch arms: Pqdc joins the Gloas and Heze arm in `Spec.getMaxBlobsPerBlockAtSlot`, `Eth2P2PNetworkBuilder`, `MilestoneBasedEngineJsonRpcMethodsResolver` and `ForkAwareTimeBasedEventAdapter`, and in the test fixtures `DataStructureUtil` and `Eth2P2PNetworkFactory`. `TestSpecFactory.createMinimal` and `createMainnet` throw for it until B4. Test switches that build a spec per milestone reject it.
- Tests on every milestone stop at Heze (5.3): `TestSpecContext(allMilestones = true)` by one change in `TestSpecInvocationContextProvider`, the two property-test suppliers, and the 19 test classes that take their milestones from the enum (`@EnumSource`, `values()`, `getAllMilestonesFrom`, `getHighestMilestone`). The tests of the enum itself, of the schema registry and of `HeadV2Event` still walk all of it. Each line that names Heze where the last milestone was expected, and each arm that throws for Pqdc, has a TODO above it, 27 in all (review of B1, 2026-12-04). The `@EnumSource` exclusions name `PQDC` themselves and have none.
- REST: the version enum in 61 JSON fixtures gains `pqdc`.
- Tests: `SpecMilestoneTest` (last milestone, after Heze, no fork yet); `TestSpecInvocationContextProviderTest` (all milestones stop at Heze; a class that names Pqdc gets it); `SpecVersionTest` (no version yet).

**B2 · Add the PQ-layer config** (done; about 1,000 lines without the plan, 390 of them `SpecConfigPqdcImpl` and `PqdcBuilder`, which are one field after another, and 130 the four preset files)
- Spec: section 4.2; `fork.md` configs.
- Change: `SpecMilestone`'s fork version and epoch lookups for Pqdc; `SpecConfigPqdc`, `NetworkingSpecConfigPqdc`, `SpecConfigPqdcImpl`, `PqdcBuilder` and the `SpecConfigBuilder`, `SpecConfigReader`, `SpecConfigLoader`, `SpecConfig.toVersionPqdc()` wiring, following Heze's. `DelegatingSpecConfigHeze` is new, since Heze was the last config and had none. The config's getters are `getPqdcForkVersion` and `getPqdcForkEpoch`; the builder's setters are `eip8453ForkVersion` and `eip8453ForkEpoch`, because the reader takes a key's name from its setter, and comments in the builder say so. Keys: `EIP8453_FORK_VERSION`, `EIP8453_FORK_EPOCH`, the 11 preset keys in use (`PTC_SIZE_PQ` among them) and the configs `AGGREGATOR_DELAY_BPS` and `ATTESTATION_SUBNET_COUNT_PQ`, the last and `MAX_SIGNED_EXECUTION_PAYLOAD_BID_SIZE_PQ` on the networking config. The unused keys of 4.2 join `KEYS_TO_IGNORE`, with `AGGREGATION_CUTOFF_BPS` and `AGGREGATE_DUE_BPS_PQ`, which 4.2 had missed; the reader drops an ignored key before parsing, so the list `X_COMMITTEE_COUNTS` is no problem. Earlier forks left unscheduled are pulled to Pqdc's epoch in `SpecConfigBuilder`. `MiscHelpers.computeForkVersion`, a chain of fork epochs, gains Pqdc's. Presets `pqdc.yaml` for mainnet, minimal, gnosis, swift (the last two follow mainnet **[inferred]**). Teku's `mainnet.yaml` and `minimal.yaml` gain the four config keys; a network whose file has none of them cannot schedule Pqdc. `SpecFactory.create` and `Eth2NetworkConfiguration`'s per-fork epoch options do not know Pqdc yet: the first comes with B4, the second when a devnet needs it.
- Tests: both presets against the spec's `pq.yaml` and the two request limits of its `heze.yaml`; gnosis and swift equal mainnet; scheduling Pqdc at 0 puts every fork epoch at 0, from the builder and from the key `EIP8453_FORK_EPOCH` (that Pqdc is then the genesis milestone is tested in B4, which makes the spec version); a fork scheduled before Pqdc keeps its epoch; `computeForkVersion` before and from the Pqdc epoch; the ignored keys load in strict mode; equality. The REST fixture `mainnetConfig.json` gains the 15 keys.
- Not covered: the spec's own `minimal.yaml` is not loaded as a file. It also carries keys of features outside this lineage (`EIP8198_*`, `SLOT_DURATION_MS_EIP8198`, `MIN_BLOB_DATA_RETENTION_MS`, `CONFIRMATION_BYZANTINE_THRESHOLD`, `MIN_SLOTS_FOR_INCLUSION_LISTS_REQUESTS`) and the EIP-8453 config keys of B3b, which a strict load refuses and a normal load warns about. Its `INCLUSION_LIST_DUE_BPS` is 7,500 where Teku's Heze has 6,667; Heze is left alone (5.1).

**B3 · Add the decoupled-consensus presets** (done, ~710)
- Spec: section 4.3.
- Change: the 17 presets on `SpecConfigPqdc`, all `int`, the three size bounds on its networking config; each `pqdc.yaml` gains the spec's `eip8453.yaml`. `TIMEOUT_DELAY_SLOTS` and `AC_SNAPSHOT_CYCLE_LENGTH` are getters that derive from them. `PqdcBuilder` checks the five preset invariants when Pqdc is scheduled; an unscheduled Pqdc may have no presets at all (they are then zeros), so it is not checked. Gnosis follows mainnet; swift does too, except `SLOTS_PER_ROUND` 4, because it has 4 slots in an epoch **[inferred]**. This entry was split: the configs and constants are B3b, to stay under 1,000 lines.
- Tests: every key against the spec's `eip8453.yaml` for both presets; gnosis and swift; one test per invariant, and that an unscheduled Pqdc is not checked. The REST fixture `mainnetConfig.json` gains the 17 keys.

**B3b · Add the decoupled-consensus configs and constants** (done, ~400)
- Spec: section 4.3.
- Change: the 9 configs on `SpecConfigPqdc`, all `int`, in Teku's `mainnet.yaml` and `minimal.yaml`. `PqdcBuilder` refuses a proposer penalty weight without an attester one, scheduled or not. `PqdcConstants`: the flag indices, the three weights, `GENESIS_ROUND`, `FG_REWARD_WINDOW`, the `ACSnapshots` length, the lock windows, `INFINITE_TIME_MS`, and from the PQ layer `AGGREGATORS_PER_COMMITTEE`, `XMSS_DEPOSIT_PREFIX` and the two legacy domains. The four domains are in `Domain`, where every fork's are. The two caps that are multiples of `HEAD_VOTE_COMMITTEE_SIZE` are getters on the config (`getMaxHeadVoteCredentials`, `getMaxHeadVoteDeclarations`). Left where they are or for later: `XMSS_SIGNATURE_SIZE` and `VRF_TREE_DEPTH` are in the xmss module (A-phase), the VRF hash domains are inside lean-pq, the payload statuses are Gloas's enum, and each request type is a `REQUEST_TYPE` on its container, as in Electra and Gloas (phase D).
- Tests: every config against the spec's config files, for both presets; the penalty-weight rule; the domains are the spec's and clash with no other; the weights sum to 62 as the spec says. The REST fixture `mainnetConfig.json` gains the 9 keys.

**B4 · Create the PQDC spec version on Gloas logic** (done, ~720)
- Change: `SpecVersion.createPqdc`, `SpecFactory` (a scheduled Pqdc is the highest milestone), `SchemaDefinitionsPqdc` (extends Heze's, nothing added yet) with `SchemaDefinitions.toVersionPqdc()`, `SpecLogicPqdc` (a copy of Heze's wiring: Gloas logic with `EpochProcessorHeze` for EIP-8365's deposit rule, 5.1), an interim `PqdcStateUpgrade` (a copy of Heze's that sets the Pqdc fork version). `SchemaRegistryBuilder` needed nothing: every schema already runs to the last milestone. No `Spec` accessor was needed yet. `TestSpecFactory`: `createMinimalPqdc()`, `createMainnetPqdc()`, `createMinimalWithPqdcForkEpoch(epoch)`, and `create(PQDC, network)`, in place of B1's throwing arms; they set every fork epoch themselves, because mainnet's scheduled forks would otherwise stay after a Pqdc pulled to 0.
- B1's 27 TODOs: 5 resolved (`TestSpecFactory`'s two arms, the `SchemaDefinitionCacheTest` source, `StateUpgradeTransitionTest`, which now names Pqdc, and the REST helper `startRestAPIAtGenesisWithHighestSupportedMilestone`). The other 22 keep their line at Heze through the switch (5.3) and now read "once Pqdc runs its own logic". Two guards that B1 stopped at Heze cover every milestone again: `SchemaDefinitionCacheTest` and `MiscHelpersTest.computeForkVersion_seesAllForks`.
- Tests: `SpecVersionTest`; `PqdcSpecTest` (a config with only `EIP8453_FORK_EPOCH: 0` gives a schedule with Pqdc as the genesis milestone; an unscheduled Pqdc is not in the spec; the test factories; schemas and epoch processor are Heze's; the upgrade sets the fork version); `StateUpgradeTransitionTest` crosses Heze to Pqdc.
- Not covered: the EIP-8365 deposit rule is not run again on Pqdc, only that the epoch processor is Heze's.

**B5 · Add the network option** (done, ~80)
- Change: `--Xnetwork-pqdc-fork-epoch` in `Eth2NetworkOptions` and `pqdcForkEpoch` in `Eth2NetworkConfiguration`, as Heze's. Set to 0, it sets every earlier fork without an option of its own to 0 too. The rest of what this entry held (switch arms, all-milestones tests, REST fixtures) moved to B1. `TestFork` needs nothing: it names the forks that have reference tests, and Pqdc has none.
- Left out: `--Xnetwork-pqdc-fork-version`. No fork has a version option; the version comes from the config key `EIP8453_FORK_VERSION`, and a network that lacks that key lacks Pqdc's other configs as well (B2).
- Tests: the option at 0 on mainnet gives a spec that starts at Pqdc with every fork epoch 0; without the option the epoch is unset.

### Phase C. Groundwork in shared types

No behaviour change for existing forks. Each commit must leave the full test suite green.

**C1 · Make `Validator` an interface** (done, ~490 added and ~380 removed in 21 files, mostly moved code)
- Port: #11656: `Validator` (interface) and `ValidatorPhase0` (the packed class), both as in the port source; master's class had not changed since it branched, so `ValidatorPhase0` differs from the old `Validator` only in its name, `implements Validator` and the `@Override`s. Call sites that construct a validator or name its schema use `ValidatorPhase0`: `BeaconStateFields`, `GenesisGenerator`, `MiscHelpers`, `MiscHelpersElectra`, `SszObjectType`, the SSZ reference-test executor, `ValidatorBuilder` and 11 tests (`GloasStateUpgradeTest` is one the port source did not have). `StateValidatorDataBuilder` casts the BLS validator's JSON type to the interface's, as in the port source. The port's other call-site changes belong to `Builder` (C2) or to the PQ state (D).
- Tests: the existing validator and state tests, unchanged in meaning; `ValidatorTest` and `ValidatorPackedViewTest` run on `ValidatorPhase0`. No new test: nothing behaves differently.

**C2 · Make `Builder` an interface** (~350)
- Port: #11656: `Builder` (interface), `BuilderGloas`.
- Tests: existing builder tests on `BuilderGloas`.

**C3 · Let signed containers carry a BLS or an XMSS signature** (~750; seam: block and header, then the rest)
- Port: #11660 and #11659: `SszXmssSignature`, `SszXmssSignatureSchema`, `SszSignatures`; the signature field of `SignedBeaconBlock`, `SignedBeaconBlockHeader` (second static schema, also for `ProposerSlashing`), `SignedExecutionPayloadBid`, `SignedExecutionPayloadEnvelope`, `SignedProposerPreferences`; `PayloadAttestationMessagePq` as `PayloadAttestationMessagePqdc`.
- Change: the schema decides the signature type. `getSignature()` throws on an XMSS-signed object; `getXmssSignature()` is added. A self-built bid can be created with the empty signature of either kind. `BeaconBlockInvariants` and `ExecutionPayloadEnvelopeInvariants` read a slot from raw bytes to choose the schema (`Spec.deserializeSignedBeaconBlock`, `KvStoreDatabase`), and find the message by its offset: 4 + 96 behind a BLS signature, 4 + 2,404 behind an XMSS one. Both accept either, as on the branch (found in B1: `BeaconBlockInvariantsTest` walks the milestones).
- Tests: round trips for both kinds; the guards; BLS-signed objects serialize exactly as before; the slot read from the raw bytes of an XMSS-signed block and envelope.

**C4 · Add a `uint16` SSZ primitive** (~350)
- Change: `SszUInt16`, `SszPrimitiveSchemas.UINT16_SCHEMA` (two bytes little-endian, 16 per chunk), usable in `SszPrimitiveListSchema`, fixed and progressive.
- Tests: packing, bounds, round trip, a known root.

**C5 · Add the executable-spec fixture generator and loader** (~450)
- Change: a `generators` directory beside the fixtures (6.1) with `common.py` (imports, config override, XMSS off, genesis builder, writer), `gen_ssz.py` with its first case and `README.md` with the pin and commands; `PqdcFixtures` loader in the spec module's test fixtures.
- Tests: the loader reads the first fixture; every fixture's `meta.yaml` names the pinned commit.

### Phase D. Containers

Standalone: `SchemaDefinitionsPqdc` exposes them through their own getters until the switch (F9). Every container is checked against the `ssz` suite.

**D1 · Add XMSS-keyed `Validator` and `Builder`** (~800)
- Spec: PQ `Validator`, `Builder`.
- Port: `ValidatorPq` as `ValidatorPqdc`, `BuilderPq` as `BuilderPqdc`, with the packed view (#11757).
- Change: the key accessors return `XmssPublicKey`, not the port's `Bytes32`, since the verifier, the aggregator and the statements of phase A take typed keys.
- Tests: `ssz` fixtures; nine fields with `vrf_root` second; `getPublicKey()` throws.

**D2 · Add preregistration records and the new request containers** (~600)
- Spec: `ValidatorPreregistration`, `BuilderPreregistration`, `ValidatorPreregistrationRequest`, `BuilderPreregistrationRequest`, `VoluntaryExitRequest`.
- Port: the five classes (#11656, #11657), with `expiry_epoch` in place of `expiry_slot`.
- Tests: `ssz` fixtures.

**D3 · Add the Pqdc `ExecutionRequests` container and request types** (~750)
- Spec: PQ `ExecutionRequests` (width 10, no gaps), `get_execution_requests_list`; Heze's `ValidatorPQRegistrationRequest` and `BuilderPQRegistrationRequest`.
- Port: `ExecutionRequestsPq`, its schema, builder and fields as `…Pqdc`; the codec's types `0x07` to `0x09`. The two PQ registration request containers come from the branch's EIP8483 data structures (#11649), **[verify]** against 4.2: the builder's `pq_data` is 32 bytes.
- Change: the two PQ registration request lists stay at indices 5 and 6, which the branch's PQ container had as gaps. Nothing processes them.
- Tests: `ssz` fixtures; the empty container's root; encode and decode each request type, `0x05` and `0x06` included.

**D4 · Add `HeightCheckpoint`, FG `AttestationData` and `SingleAttestation`** (~600)
- Change: `HeightCheckpoint`, `AttestationDataPqdc`, `SingleAttestationPqdc`, with schemas.
- Tests: `ssz` fixtures; the empty checkpoint; sizes 81 and 1,661 bytes.

**D5 · Add FG `Attestation`, `IndexedAttestation`, `AttesterSlashing` and aggregate-and-proof** (~900)
- Change: `AttestationPqdc` (progressive, width 6, gap 2, `committee_bits` sized by the preset), `IndexedAttestationPqdc` (progressive, width 6, gap 2), `AttesterSlashingPqdc`, `AggregateAndProofPqdc`, `SignedAggregateAndProofPqdc` (shape from the branch's `AggregateAndProofPq`).
- Tests: `ssz` fixtures; the two gaps; limits.

**D6 · Add head vote containers** (~900; seam: the aggregate-and-proof pair)
- Change: `HeadVoteData`, `HeadVoteCredential`, `HeadVote`, `HeadVoteMessage`, `HeadVoteDeclaration`, `HeadVoteAggregateAndProof`, `SignedHeadVoteAggregateAndProof`, and the list schemas.
- Tests: `ssz` fixtures; sizes 41, 41 and 2,629 bytes; the credential limit.

**D7 · Add the state's new record types** (~700)
- Change: `FinalityRewardSlot`, `PendingFinality`, `AcSnapshot`, and the collection schemas of section 4.4.
- Tests: `ssz` fixtures.

**D8 · Add the Pqdc beacon state schema and read view** (~900)
- Port: the structure of `BeaconStateSchemaPq` (removed indices, replaced validator and builder lists, the aggregation committee window schema). The branch still has the four eth1 and deposit-index fields; they become gaps 8, 9, 10 and 28. `ptc_window` holds committees of `PTC_SIZE_PQ` members, not Gloas's `PTC_SIZE`.
- Change: `BeaconStateSchemaPqdc` with the layout of section 4.4, new `BeaconStateFields` entries, `BeaconStatePqdc`, `BeaconStatePqdcImpl`, typed getters, the two checkpoint adapters.
- Tests: indices and gaps equal section 4.4; round trip and root of a fixture genesis state; adapter values.

**D9 · Add the mutable Pqdc state** (~700)
- Change: `MutableBeaconStatePqdc(+Impl)`, setters, `toVersionPqdc()` and `toMutableVersionPqdc()`, the throwing accessors of section 5.5.
- Tests: each setter; each removed accessor throws with a clear message.

**D10 · Add the Pqdc block body and block schemas** (~900)
- Port: the structure of `BeaconBlockBodySchemaPq`, `BeaconBlockBodyPq`, `BeaconBlockBodyBuilderPq`.
- Change: the body of section 4.4 with its builder (VRF reveal, proof, head votes, support bits, declarations, FG attestations and slashings), block and signed-block schemas, `getPqdc…` getters on `SchemaDefinitionsPqdc`.
- Tests: `ssz` fixtures; the legacy getters of section 5.4; the genesis body.

**D11 · Read PQ genesis states** (~500)
- Spec: PQ `BeaconState`.
- Port: `BeaconStateSchemaPq` as `PqGenesisStateSchema`, read-only, with gaps 8, 9, 10 and 28 added. `pq_genesis_minimal.ssz` is not ported: it has the older layout (6.3).
- Tests: a spec-built PQ genesis deserializes and re-serializes byte for byte, with the root the executable spec reports; the Go-built fixture, in the older layout, fails to deserialize.

### Phase E. State transition helpers

Every class here is constructed directly in its tests, against states built from `BeaconStateSchemaPqdc`.

**E1 · Compute legacy keys and VRF proof validity** (~450)
- Spec: `compute_legacy_xmss_pubkey`, `compute_legacy_vrf_root`, `compute_deposit_pubkey`, `compute_deposit_vrf_root`, `is_legacy_pubkey`, `is_valid_vrf_proof`, `is_pending_validator`.
- Port: those parts of `MiscHelpersPq` and `PredicatesPq`.
- Change: `MiscHelpersPqdc`, `PredicatesPqdc`. The leaf computations are not here: since the re-pin they are the signer's (J2).
- Tests: legacy keys against the spec; VRF proofs of the spec's test keys.

**E2 · Compute rounds and attestation committee slots** (~450)
- Spec: `compute_round_at_slot`, `compute_start_slot_at_round`, `compute_attestation_committee_slot`, `compute_ptc` (of `PTC_SIZE_PQ` members), `compute_subnet_for_attestation`.
- Tests: the `helpers` schedule table; properties: a committee block visits every slot twice per `2 * SLOTS_PER_ROUND` rounds, and consecutive votes are `SLOTS_PER_ROUND − 1` to `+ 1` slots apart.

**E3 · Read attestation committees and duty positions** (~700)
- Spec: `get_attestation_committee`, `get_attestation_epoch`, `get_fg_duty_positions`, `get_aggregate_participants`, `get_attesting_indices`, `is_valid_aggregation_bits`, `get_current_round`, `get_previous_round`.
- Change: `BeaconStateAccessorsPqdc`, with per-epoch caches.
- Tests: registries with pending, active, exiting and exited validators; positions count active members only; the aggregate size bound.

**E4 · Compute aggregation committees and their window** (~800)
- Spec: `compute_aggregation_committee`, `compute_head_vote_aggregation_committee`, `compute_aggregation_committees`, `get_aggregation_committee`, `get_head_vote_aggregation_committee`, `process_aggregation_committee_window`, `initialize_aggregation_committee_window` (`pq/fork.md`).
- Port: the window shift from `EpochProcessorPq`; Gloas's balance-weighted selection is reused.
- Tests: a fixture genesis state's window equals the computed one; the head vote committee is the entry after the slot's attestation committees; the lookahead bounds; the shift at an epoch boundary against the `epoch` suite.

**E5 · Draw head vote lottery tickets** (~700)
- Spec: `compute_ac_snapshot_seat_indices`, `compute_ac_seat_indices`, `compute_ac_ticket_weight`, `is_last_ac_snapshot_dynasty`, `compute_next_ac_snapshot_index`, `get_ac_weights`, `get_head_vote_weight`.
- Change: `AcLottery`, caching each snapshot's total weight.
- Tests: the `helpers` lottery table (seat indices and weights across dynasties and a rollover); zero weight; an index beyond the snapshot; an invalid VRF proof gives weight 0.

**E6 · Add FG weights, quorum and attestation predicates** (~800)
- Spec: `get_validator_weight`, `get_total_weight`, `get_participating_weight`, `has_quorum`, `get_finality_delay`, `is_in_inactivity_leak`, `has_builder_payment_quorum`, the five attestation-data predicates, `is_slashable_attestation_data`, `is_eligible_for_activation`, `is_active_builder`, `is_previous_height_justified`.
- Change: `FgWeights`, `PredicatesPqdc`.
- Tests: quorum at the two-thirds edge with slashed and partly inactive validators; a truth table for slashable pairs, including "a timeout naming the finality pair's root does not conflict".

**E7 · Compute FG rewards** (~800)
- Spec: `get_round_base_reward_per_increment`, `get_fg_rewards`, `process_fg_rewards`.
- Change: `FgRewards`, with `UInt256` arithmetic.
- Tests: the `helpers` reward table for delays 0 to 16, with and without timeout, with zero and non-zero penalty weights; scenarios for prompt, late, carried-forward, timeout and slashed attesters.

**E8 · Settle and open FG duties every slot** (~800)
- Spec: modified `process_slot` and `process_slots`, `settle_fg_slot`, `open_fg_duties`, `process_inactivity_updates`.
- Change: `SlotProcessorPqdc`, called from `StateTransition.processSlot` and `processSlots` for a Pqdc state only.
- Tests: the target root is filled once; a missed block still charges the proposer; a row carries flags forward; the score falls or rises once per duty and ejects at `EJECTION_INACTIVITY_SCORE`.

**E9 · Apply deposits and registry changes with XMSS keys** (~800)
- Spec: PQ `apply_pending_deposit`, `process_pending_deposits` (with EIP-8453's finality by slot), `get_validator_from_deposit`, `add_validator_to_registry` (with EIP-8453's extra lists), `queue_excess_active_balance`, `process_preregistration_expiry`, `get_validator_preregistration`, `get_builder_preregistration`.
- Port: those parts of `EpochProcessorPq`, `BeaconStateMutatorsPq`, `BeaconStateAccessorsPq`, updated to `expiry_epoch` and the newer expiry rule.
- Change: `BeaconStateMutatorsPqdc`, the deposit half of `EpochProcessorPqdc`, a lookup of validators by XMSS key.
- Tests: `epoch` fixtures for pending deposits; a legacy deposit consumes churn and creates an exited validator; a deposit for a new key with BLS withdrawal credentials creates nothing; a new validator extends every per-validator list, pending finalities included; a preregistration survives until the latest payload's epoch reaches its expiry.

**E10 · Process epochs without Casper FFG** (~700)
- Spec: modified `process_epoch`, `process_builder_pending_payments`, `process_ac_snapshot_seed_update`, registry updates by `finalized_slot`.
- Change: the rest of `EpochProcessorPqdc`.
- Tests: `epoch` fixtures; the removed steps do not run; payments settle by distinct head voters; the seed is sealed in the snapshot's seed epoch only.

**E11 · Process height events** (~600)
- Spec: `process_height_events`, `advance_height`, `advance_dynasty`, `update_ac_snapshots`, `is_dynasty_ready_to_advance`.
- Change: `HeightEvents`.
- Tests: justify; finalize before justify in one block; justification withheld while the predecessor is justified and not finalized; timeout advance only after the delay; the pending window dropping its oldest entry; both `rewarded_flags` reset rules; dynasty advance and snapshot capture conditions.

**E12 · Build the genesis state and block** (~700)
- Spec: `fork.md`: `upgrade_to_eip8453`, `initialize_genesis_state`, `get_genesis_block`.
- Change: `PqdcGenesis`, from a `PqGenesisStateSchema` state to a Pqdc state.
- Tests: the two roots of section 6.3 on the Go-built fixture; the `genesis` fixture; the header's body root equals the genesis body's; `ptc_window` copied, aggregation window recomputed, snapshots 0 and 1 equal, target `(1, zero root)`.

### Phase F. Block processing and switch-over

**F1 · Verify block, bid, envelope and slashing signatures with XMSS** (~850)
- Spec: `verify_block_signature`, `verify_execution_payload_bid_signature`, `process_execution_payload_bid`, `verify_execution_payload_envelope_signature`, `process_proposer_slashing`.
- Port: those parts of `BlockProcessorPq`, `ExecutionPayloadVerifierPq`, `OperationSignatureVerifierPq`.
- Change: `BlockProcessorPqdc`, `ExecutionPayloadVerifierPqdc`, `OperationSignatureVerifierPqdc`. `SpecLogicPqdc` is built with its `XmssSignatureVerifier` and proof backend (5.11): `Spec.create` gains a way to name them, `SpecFactory` always passes the real ones, and `TestSpecFactory` lets a test choose. Block replay and block production, which pass `BLSSignatureVerifier.NOOP` today, must skip XMSS and proof checks too **[verify]**.
- Tests: each signature, and that it verifies at a leaf other than the layout's; a self-build bid needs the zero signature; the envelope's signer for self-build and for a builder; `operations` fixtures for bids and proposer slashings.

**F2 · Reveal RANDAO with a VRF proof** (~350)
- Spec: `process_randao`.
- Port: from `BlockProcessorPq`.
- Tests: `operations` fixtures; a proof for another slot or another validator fails; the mix is the hash of section 4.2.

**F3 · Build attestation statements and validate indexed attestations** (~700)
- Spec: `get_attestation_statements`, `get_indexed_attestation`, `is_valid_indexed_attestation`, attester slashing with FG data.
- Change: `AttestationUtilPqdc`.
- Tests: one statement per committee in order, the domain from `attestation.epoch`, `round` not part of the statement; the index bound; slashing of the intersection; `operations` fixtures for attester slashings.

**F4 · Process FG attestations** (~700)
- Spec: `process_attestation`.
- Tests: `operations` fixtures; a live vote for the current target; a previous-target vote with a pending pair; a non-live vote that only earns a reward; rejections for malformed data, a future round or epoch, a wrong epoch, wrong bits, and no effect.

**F5 · Check head vote payload status and declarations** (~600)
- Spec: `is_head_vote_same_slot`, `is_head_vote_payload_status_valid`, `is_valid_head_vote_declarations`, `get_head_vote_statement`.
- Tests: PENDING only for the canonical same-slot block; the retained-roots window edges; duplicate declarations; declarations in the first slot.

**F6 · Process head votes and their rewards** (~750)
- Spec: `process_head_vote`, `process_head_vote_rewards`.
- Tests: `operations` fixtures; the dynasty and epoch windows; payment credit stops at the target and never repeats a voter; a conflicting voter earns nothing while the proposer is still paid per seat.

**F7 · Process operations, the block proof and height events in block order** (~750)
- Spec: `process_operations`, `process_stark`, `process_block`, PQ `process_parent_execution_payload`.
- Change: limits; the proof over attestation statements then head vote statements; `parent_slot` passed through; height events last; no sync aggregate. The parent's execution requests are checked against the bid's root and must be empty in version 1 (open question c), with a clear failure otherwise.
- Tests: each limit; statement order; an empty block with an empty proof; a block with a non-empty request list is rejected with the version-1 message.

**F8 · Guard generic readers of removed fields** (~500)
- Change: the callers found by searching for the throwing accessors of sections 5.4 and 5.5 outside the logic Pqdc replaces, each skipping a Pqdc state or block. No behaviour change for other milestones.
- Tests: each guarded path with a Pqdc state.

**F9 · Switch the milestone to its own containers and state transition** (~700)
- Change: `SchemaDefinitionsPqdc` returns the new schemas as the milestone's defaults; `SpecLogicPqdc` wires the classes of phases E and F and reports no sync committee or light client util. The interim state upgrade is replaced by one that fails with "Pqdc starts at genesis only", and tests that scheduled Pqdc after genesis are removed or moved to genesis.
- Tests: a spec with Pqdc at genesis deserializes a fixture genesis and processes an empty slot to the fixture's root; an upgrade into Pqdc fails with the message.

**F10 · Build Pqdc genesis states and chains in tests** (~900)
- Port: `PqTestKeys` as `PqdcTestKeys`, brought to the spec helper's current shape (shared subtree of depth 16, the helper's public keys).
- Change: a test genesis from the spec-built fixture; `ChainBuilder`, `BlockProposalTestUtil` and a generator for FG attestations, head votes with openings, declarations and stub proofs.
- Tests: the keys' VRF roots equal the fixture state's; a 64-validator chain with every validator attesting and voting justifies, finalizes and advances a dynasty within the expected slots.

**F11 · Run multi-block transition fixtures from the executable spec** (~700 plus fixtures)
- Change: `gen_transition.py` and its scenarios (section 6.2); a parameterised test that replays each.
- Tests: the suite. This is the gate for the state transition.

### Phase G. Fork choice rules

New code throughout. Nothing here touches `ForkChoice`, `RecentChainData` or protoarray.

**G1 · Add the block tree** (~850)
- Spec: Gloas `get_ancestor`, `is_ancestor`, `get_node_children`, `get_parent_payload_status`, `is_parent_node_full`, `is_payload_verified`, `payload_timeliness`, `payload_data_availability` (threshold: half the length of the block's vote array, which is `PTC_SIZE_PQ`), `is_previous_slot_payload_decision`, `should_build_on_full`, `get_payload_status_tiebreaker`; EIP-8453 `should_extend_payload`, `is_ancestor_root`, `get_deepest_node`, `is_compatible`, `get_subtree`.
- Change: `PqdcBlockTree` in the `storage` module. Per block: root, slot, parent, the bid's two hashes, payload verified, the post-state facts (target height, dynasty, justified and finalized height checkpoints), the two PTC vote arrays. Operations: add a block, mark a payload verified, record a PTC vote, drop everything outside the subtree of a new finalized block.
- Tests: hand-built trees with empty and full branches; each helper against the spec's wording; pruning.

**G2 · Add the store model, time and the joined rule** (~600)
- Spec: `local-store.md`: the new `Store` fields, `get_forkchoice_store`, `is_joined`, both receipt-time recorders, `restart_available_chain`; `available-chain.md`: `ACLock`, `ACVote`, the three timing getters.
- Change: `AcStore`, `AcLock`, `AcVote`, in `tech.pegasys.teku.statetransition.forkchoice.pqdc`.
- Tests: a store built from the genesis anchor (heights, the target-root assertion); joined from the next slot after a restart at a slot start and from the second slot after a restart mid-slot; a restart keeps locks and the confirmation and drops votes and receipt times.

**G3 · Add the finality gadget's frame and finality updates** (~600)
- Spec: `finality-gadget.md`, all of it.
- Change: `FinalityGadget`, `FgFrame`.
- Tests: viability at the maximum height, one below it, and through justified descent; each finalization condition failing alone.

**G4 · Add the head vote pool and ticket weights** (~800)
- Spec: `get_ac_vote`, `get_ac_tally_state`, `get_ac_vote_validator_index`, `compute_ac_opening_weight`, `compute_ac_vote_weight`, `has_ac_admission_ticket`, `sum_head_vote_weights`, `get_block_and_payload_receipt_time`, `get_vote_resolution_time`, `get_head_vote_messages_by_cutoff`, `get_head_votes_by_cutoff`, `compute_merged_view`, `get_equivocating_pubkeys`, `record_head_vote_message`.
- Change: `AvailableChain` (votes), with a key-to-index map per tally state.
- Tests: weight in the tally state's dynasty; an equivocator counted once at its largest weight; unresolved votes (unknown block, unverified full payload, outside the frame); both cutoffs.

**G5 · Walk to the head** (~700)
- Spec: `compute_ghost_head`, `compute_head_walk_score`, `is_eligible_for_head_walk`, `get_head_walk_anchor`, `get_head_in_tree`, `get_voter_subtree`, `compute_non_equivocating_support_weight`, `get_head`, `get_confirmed_node`, `get_confirmed_execution_block_hash`.
- Tests: the strict majority rule; a current-slot block is always eligible; the previous slot's payload decision; ties by root then the payload tiebreaker; the walk starts at the highest live lock; the genesis slot.

**G6 · Add locks, confirmation and unlock** (~900)
- Spec: `get_live_locks`, `get_viable_ancestor`, `get_highest_live_lock_node`, `conflicts_with_lock`, `compute_fast_lock_expiry`, `get_confirmed_head`, `compute_confirmed_lock`, `compute_fast_lock`, `compute_slow_lock`, `add_locks`, `update_locks_and_confirmation`, `update_confirmation`, `unlock`.
- Tests: the fast lock threshold; expiry extended and capped at the window; a slow lock needs the 31 previous confirmations and a common ancestor; a veto keeps the candidate and its compatible locks but not the confirmation; unlock moves a lock to its deepest ancestor below the threshold; a lock follows its viable ancestor when the frame changes.

**G7 · Prepare vote heads, proposals and FG sources** (~900)
- Spec: `get_declared_votes_and_readiness`, `get_ac_vote_head`, `get_ac_proposal`, `get_ac_frame`.
- Tests: early readiness; the deadline without readiness; one prepared head per slot; a declaration backed by two other votes; the proposal leaves the node's locks untouched; the declaration cap's ordering; the FG source from a fresh fast lock, from a deep ancestor, and none; nothing while not joined.

**G8 · Add the fork choice handlers** (~800)
- Spec: `on_tick`, the EIP-8453 branch of `on_block`, `on_execution_payload_envelope`, `on_payload_attestation_message`, `on_head_vote_message`, `is_valid_head_vote_opening`, `is_valid_head_vote_signature`.
- Change: `PqdcForkChoiceRules`.
- Tests: pool pruning windows; an early vote waits and is admitted in its slot; the two-vote limit; a scheduled timestamp acts exactly once; the tally root rises by `(dynasty, root)`.

**G9 · Run fork-choice fixtures from the executable spec** (~600 plus fixtures)
- Change: `gen_fork_choice.py` and a replaying test. Scenarios: full participation from genesis; competing proposals and view merge; an equivocating voter; lock and unlock; a slow lock over 32 slots; finality moving the frame; a restart in the middle.
- Tests: the suite. This is the gate for fork choice.

### Phase H. Fork choice in the node

**H1 · Let the store hold any block index** (~450)
- Change: an interface joining `BlockMetadataStore` and `ReadOnlyForkChoiceStrategy`. `Store`, `StoreBuilder`, `UpdatableStore` and `RecentChainData` hold it in place of protoarray's `ForkChoiceStrategy`, which implements it. `ForkChoice` asks for the protoarray strategy through a typed accessor that fails on any other index. No behaviour change.
- Tests: the existing storage and fork choice suites.

**H2 · Extract the chain import interface from `ForkChoice`** (~400)
- Change: an interface with `onBlock`, `onExecutionPayloadEnvelope`, `processHead`, `onTick`, `onPayloadAttestationMessage` and the optimistic-head subscription, implemented by `ForkChoice`. `BlockImporter`, `DefaultExecutionPayloadManager`, `DefaultSyncService`, `BeaconChainController` and its facade use the interface. `AttestationManager` keeps the class. No behaviour change.
- Tests: the existing suites.

**H3 · Back the store with the Pqdc block tree** (~800)
- Change: `PqdcBlockTree` implements the block index: `applyUpdate` from store transactions, the block walks, node data with the adapter checkpoints, chain heads, common ancestors, ancestors by slot. `Store` creates it when the genesis milestone is Pqdc. At startup it is rebuilt from the stored hot blocks; the post-state facts are recomputed by replaying those blocks from the finalized state. **[verify]** the replay cost and whether the facts should be stored with the block metadata instead.
- Tests: a store over a `ChainBuilder` chain answers every index query; a restart rebuilds the same tree.

**H4 · Add the Pqdc fork choice service** (~900; seam: block import, then payloads and the head)
- Change: `PqdcForkChoice` implements the chain import interface on the fork-choice thread. `onBlock`: pre-state from `RecentChainData`, state transition with the XMSS and proof verifiers, store transaction, then the rules' `on_block`. `onExecutionPayloadEnvelope`: verify, hand to the execution layer, the rules. `processHead`: the rules' `get_head`, then `recentChainData.updateHead`. Head votes and PTC messages go to their handlers.
- Tests: `PqdcForkChoiceTest` with a storage system: the head follows head votes; a competing branch loses; an invalid block leaves no trace.

**H5 · Dispatch scheduled fork choice ticks** (~500)
- Change: `SlotProcessor` dispatches slot start, head vote due and support cutoff for the current slot, once each, in order, with the scheduled time. Every message handler ticks the rules to the wall clock first. `getAttestationDueMillis` for the milestone is the support cutoff.
- Tests: a late timer skips older slots' duties; each timestamp once; at the support cutoff the confirmation update precedes the FG duty event.

**H6 · Write FG finality into the store** (~700)
- Change: when `update_finality` moves a checkpoint, set the store's justified and finalized `Checkpoint` through the adapter and prune the tree; audit the epoch-start users named in section 5.5 and fix or guard each.
- Tests: a block finalized mid-epoch prunes other branches and keeps its descendants; a block on another branch at or before the finalized slot is rejected; a restart after mid-epoch finalization loads the same chain.

**H7 · Persist the FG store and restart the available chain** (~600)
- Change: a small repository for the kept fields of section 5.8, written on change; at startup load, then `restart_available_chain(now)`; `isJoined()` available to duties.
- Tests: locks and the confirmation survive; head votes do not; receipt times reset; not joined until awake since the start of the previous slot.

**H8 · Send FG hashes to the execution engine** (~400)
- Spec: `fork-choice.md`, `notify_forkchoice_updated`.
- Change: for the milestone, the finalized hash is the finalized block's bid `parent_block_hash` and the safe hash is the confirmed node's.
- Tests: FULL and EMPTY confirmed nodes; an empty slot.

### Phase I. Pools and block production

**I1 · Add the FG attestation pool** (~900)
- Spec: `validator.md`, "Attestations".
- Change: `FgAttestationPool`: single attestations with their signatures by data, round, committee and attester; network aggregates with proofs, none a subset of another; aggregates stay after a block includes them; an entry is dropped only when no chain the node holds could include it.
- Tests: add, duplicate, superset; retention across inclusion and a re-org; the drop rule.

**I2 · Aggregate FG attestations and combine them for blocks** (~700)
- Spec: `get_aggregate_attestation`, `get_attestation_aggregation_bits`, `get_aggregate_stark`, `compute_on_chain_aggregate`, `should_broadcast_aggregate`.
- Change: `FgAggregator`.
- Tests: bit layout agrees with `get_aggregate_participants`; a split when the bound would be passed; majority data with the lowest root on a tie; committee order in the on-chain aggregate.

**I3 · Persist the FG attestation pool** (~500)
- Change: a file in the beacon data directory, loaded at startup, bounded in size.
- Tests: reload gives the same pool; a damaged file starts empty with a warning.

**I4 · Aggregate head votes and select them for blocks** (~800)
- Spec: `get_aggregate_head_vote`, `get_aggregate_head_vote_stark`, `should_broadcast_head_vote_aggregate`; `validator.md`, "Head votes".
- Change: `HeadVoteAggregatePool`: aggregates from gossip and the node's own; selection prefers voters not yet credited for the canonical block of their slot, within `MAX_HEAD_VOTES` and the credential cap, rechecking each credential on the including chain.
- Tests: ordered distinct signers; a credential with no weight on the including chain is left out; both caps.

**I5 · Produce blocks on the available chain's proposal head** (~850)
- Spec: `validator.md`, "Preparing for a `BeaconBlock`", "Attestations", "Randao reveal", "Signed execution payload bid"; `should_build_on_full`.
- Port: #11690: the VRF reveal in `BlockProductionContext`, the self-built bid with the empty XMSS signature.
- Change: a block factory for the milestone: head, declarations and support bits from `get_ac_proposal`; no proposal while not joined; attestation selection (votes adding target, progress or pending-finality participation first, then votes that only pay a reward). Version 1 puts no attester slashings in its own blocks but processes them in received ones.
- Tests: a produced block passes the state transition; selection order; nothing while not joined.

**I6 · Merge the block proof and prepare the payload and envelope** (~800)
- Spec: `validator.md`, "Proof", `prepare_execution_payload`.
- Change: merge the aggregates' proofs in the order `process_stark` builds its statements, ahead of the slot where possible; prepare the payload on the full or empty parent; build the self-built envelope for signing.
- Tests: statement order; with real leanVM, one block with attestations and head votes verifies (slow test).

### Phase J. Keys and signing

**J1 · Take every leaf from a saved counter** (~450)
- Spec: `validator.md`: `XMSSLeafCounter`, `get_next_xmss_leaf_index`, "Protection best practices".
- Change: `XmssLeafCounter`, one file per key holding the next unused leaf. `next()` writes and syncs the advanced value before it returns the leaf, so a crash can skip a leaf but never repeat one. It starts at the first leaf of the key's range and refuses to go past the last (4.8). Calls for one key are serialised by the signer's single thread, not by a lock. The port's per-leaf record (`XmssLeafRecord`, `LocalXmssLeafProtector`, #11673) is not ported: it guarded a layout the spec no longer has.
- Tests: leaves come out once and in order; a reload continues after the last one handed out, also when the signature was never made; the end of the range is refused with a message that names the key; a missing or damaged file stops signing and is not replaced by a counter at zero.

**J2 · Sign Pqdc messages with XMSS** (~850)
- Spec: `get_head_vote_signature`, `get_attestation_signature`, `get_head_vote_aggregate_and_proof_signature`, `get_aggregate_and_proof_signature`, the PQ signatures for blocks, PTC messages, preferences and envelopes.
- Port: the structure of `XmssSigner` and `LocalXmssSigner`; `SigningRootUtil` additions.
- Change: one method per message Pqdc signs (block, envelope, preferences, PTC message, head vote, FG attestation, the two aggregate-and-proofs), `computeVrfProof(slot)` and the slot's secret alone. Every method takes its leaf from J1's counter. There is no leaf layout.
- Tests: the domain per message; two signatures of one message use two leaves; one real head vote and one real attestation verify with `Xmss.verify`.

**J3 · Derive devnet validator keys from a mnemonic** (~800)
- Spec: ERC-8517, through A8.
- Port: #11702: the derived path of `PqValidatorKeyLoader`, `PqKeyLoadingConfig`, the XMSS signer on the client's `Validator`. #11848 on `origin/pq-devnet-2`: the mnemonic file, and the account taken from the validator's EIP-2334 path `m/12381/3600/<i>/0/0`. #11702's derivation from the BLS secret key is not ported.
- Change: `--Xvalidators-pqdc-mnemonic-file`; the chain ID is the network's `DEPOSIT_CHAIN_ID` and the passphrase is empty; the client creates the leaf counters when Pqdc is scheduled. Keys are built over the leaf range of 5.11.
- Tests: accounts 0 and 1 of ethereum-package's default mnemonic on chain 3151908 give the seeds A8 checks. The public keys in pq-devnet-2's note are of lean-pq 0.19.2 and do not hold after A10, so the expected keys come from the executable spec's library; a keystore whose path is not EIP-2334's, or a chain ID that ERC-8517 refuses, stops the load with a message. **[verify]** which mnemonic and chain ID the Go-built genesis fixture was made with, and then test its validator 0 too.

**J4 · Load VRF trees from saved and precomputed states** (~850)
- Port: #11704: the VRF cache file next to the key and the loader's checks. The cache is A6's (`VrfTree.cacheToBytes`, `fromCache`), which already refuses another seed or root. `VrfLeafZeroState`, with its test and resource, only if devnet tooling still publishes that state and nothing else: it needs Teku's own Keccak hashing of leaves and nodes **[verify]**. pq-devnet-2 keeps pq-devnet-1's `.vrf` format, so it still does; the alternative is 7 minutes per key on one core (A7).
- Change: `--Xvalidators-pqdc-vrf-state-url`, also accepting a local path.
- Tests: a saved tree is reused; a tree for another seed is rejected and rebuilt.

**J5 · Cache signing keys between starts** (~500)
- Port: #11710: `XmssTreeCacheFile`, the key-file naming, the loader's use of A3.
- Change: the cache is of the whole pruned key (16 kB for 2^20 leaves), not of a top tree and bottom trees.
- Tests: a second start builds no key; a cache for another key or another leaf range is ignored.

**J6 · (dropped, 2026-12-07)** It prepared bottom trees ahead of duties (#11700: `XmssLeafLayout`, `XmssKeyWarmer`). lean-pq 0.22.0 has no bottom trees and the spec has no leaf layout.

**J7 · Find owned validators by XMSS key** (~500)
- Port: the in-process half of #11694.
- Change: `ValidatorApiChannel.getValidatorIndicesByXmssKey`, implemented in `ValidatorApiHandler`; `ValidatorIndexProvider` and `OwnedValidators` resolve indices through it on a Pqdc network.
- Tests: indices for owned keys; an unknown key has none.

**J8 · Keep the finality signing record and choose FG votes** (~800)
- Spec: `FinalitySigningRecord`, `is_finality_pair_permitted`, `get_finality_vote`, `get_height_vote`, `get_finality_attestation_data`, `record_finality_attestation`.
- Change: `FinalitySigningRecord` (`targets`, `timeouts`, `finality_locks`; no `rounds`), a per-key file store written before signing, `FinalityVoteSelector`. The same store keeps the last slot and head the key voted for, which the leaf used to record (5.8).
- Tests: the `validator` fixture tables; a vote is cast again only when not recorded; a second target becomes a timeout; an interrupted duty is not signed again with other data.

### Phase K. Validator duties, in process

**K1 · Add in-process duty APIs and timing events** (~850; seam: the API, then the events)
- Change: the `ValidatorApiChannel` methods and `ValidatorTimingChannel` events of section 5.10, implemented in `ValidatorApiHandler`. Each returns nothing while the node is not joined.
- Tests: one handler test per method against a test chain.

**K2 · Attest for the finality gadget** (~700)
- Change: `FinalityAttestationDuty` and its scheduler: the committee's slot in each round, at the support cutoff; with no source, retry until the committee's next slot; publish and process locally.
- Tests: duty tests with `@TestSpecContext`, as the existing attestation duty has.

**K3 · Cast head votes** (~800)
- Change: `HeadVoteDuty`: on "head prepared", each owned validator opens its secret for the slot, asks its weight, and the winners build the VRF proof, sign and send, once per slot. The VRF subtree for the current slots stays cached so a proof does not rebuild 2^16 leaves.
- Tests: no vote without a ticket; one vote per slot; the leaf record blocks a second head.

**K4 · Aggregate head votes** (~500)
- Change: `HeadVoteAggregationDuty`: duties from the window; request the aggregate at the cutoff, sign at offset 6, send at the due time unless a received aggregate covers the signers.
- Tests: staggering by position; the skip rule.

**K5 · Aggregate FG attestations** (~500)
- Change: `FinalityAggregationDuty`, the same shape, signed at offset 1 of the network aggregate slot, after any head vote aggregate of the slot.
- Tests: staggering; the skip rule; the order when both duties fall in one slot.

**K6 · Propose blocks and sign envelopes, PTC messages and preferences with XMSS** (~800)
- Port: #11697 (VRF reveal and XMSS block signature in `BlockProductionDuty`, envelope signing in `ExecutionPayloadDuty`), the signing parts of #11703.
- Change: the PTC duty and the preferences publisher use the XMSS signer on a Pqdc network; preferences are signed once per slot; every duty does nothing while not joined, with one log line per slot.
- Tests: each duty's signature leaf; each duty while not joined.

### Phase L. Genesis start, one node

**L1 · Start a Pqdc network from a PQ genesis state** (~600)
- Spec: `fork.md`, "Genesis".
- Change: initial-state loading as in section 5.9; the store built from the genesis anchor; the startup refusals of section 2.
- Tests: loading the Go-built fixture; each refusal's message.

**L2 · Start only what a Pqdc network uses** (~600)
- Change: `BeaconChainController` builds `PqdcForkChoice`, the pools of phase I and their managers, and skips the components of section 5.12, by genesis milestone. leanVM starts by default and its protocol version is logged; aggregation and block production fail clearly when it is unavailable.
- Tests: controller wiring for a Pqdc spec and for a Heze spec; the leanVM default.

**L3 · Test one node end to end** (~700)
- Change: an in-JVM test with a manual clock: fork choice, pools, the in-process validator API and duties, a stub execution layer, minimal preset, 64 validators.
- Tests: heights advance, a target is justified and finalized, a dynasty advances, balances rise. A variant with real XMSS and leanVM runs as a slow test.

**L4 · Test restarts** (~500)
- Tests: after a restart no duty runs until joined; the pool, locks and confirmation are back; signing records prevent a second vote; a vote the chain lost is cast again in the next round.

### Phase M. Networking

**M1 · Add the Pqdc gossip topics and encodings** (~800)
- Spec: `p2p-interface.md`, topics table and SSZ bounds.
- Change: `GossipForkSubscriptionsPqdc`; gossip managers for `head_vote`, `head_vote_aggregate`, `attestation_aggregate`, `attestation_{subnet_id}`; none for the removed topics; the size bounds.
- Tests: topic names per fork digest; bounds; the topic filter; the subscription limits hold for Pqdc's topics (`GossipTopicsTest` checks them up to Heze since B1).

**M2 · Validate blocks on gossip** (~700)
- Spec: `validate_beacon_block_gossip`, `verify_block_body_operation_limits`, `is_finalized_ancestor`.
- Port: the XMSS check of #11677 (`GossipValidationHelper`).
- Tests: the proposer's signature; a block at or below the finalized slot; malformed declarations; the zero finalized root at genesis.

**M3 · Validate envelopes, bids, preferences, PTC messages and slashings on gossip** (~850)
- Spec: the five modified validators, `validate_attester_slashing_gossip`, `is_bid_compatible_with_head`, `get_max_payload_gas_limit`.
- Port: #11677, #11679.
- Change: XMSS signatures, with no leaf check; states read through the new fork choice; the bid deadline rule of section 3.3.
- Tests: each signature; a bid before the deadline is ignored; an attester slashing with FG data.

**M4 · Validate FG attestations on gossip** (~800)
- Spec: `validate_attestation_gossip`, `get_latest_attestation_committee_slot`, `is_duty_attestation_data`; the two attestation seen sets.
- Tests: every IGNORE and REJECT; the previous-target seen key is separate from the round's; an attestation sent again under a later round is accepted there (4.11, item 10).

**M5 · Validate FG aggregates on gossip** (~700)
- Spec: `validate_attestation_aggregate_gossip`; `aggregator_rounds`, `aggregate_bits`.
- Tests: one committee and one round; the superset rule; the aggregator's signature at the network aggregate slot; the proof.

**M6 · Validate head votes on gossip** (~800)
- Spec: `validate_head_vote_gossip`, `verify_head_vote_payload_status`; `head_vote_validator_slots`.
- Change: a valid vote goes to the rules' `on_head_vote_message`.
- Tests: the slot window with clock disparity; the two-vote limit; no admission ticket is IGNORE; a bad opening or signature is REJECT.

**M7 · Validate head vote aggregates on gossip** (~700)
- Spec: `validate_head_vote_aggregate_gossip`; `head_vote_aggregator_slots`, `head_vote_aggregate_voters`.
- Tests: sorted distinct voters; the superset rule; every voter has a ticket on the voted head; aggregator membership and signature; the proof.

**M8 · Subscribe to the 16 attestation subnets** (~500)
- Spec: `pq/p2p-interface.md`: `compute_subscribed_subnet`, `compute_attestation_subnet_prefix_bits`, `MetaData` and `GetMetaData` v4, the ENR without `syncnets`.
- Port: #11681.
- Change: stable subnets, the ENR and metadata bits, peer subnet tracking and scoring use 16 subnets on a Pqdc network; a validator's subnet is fixed by its committee. `MetaData` without `syncnets` on `/metadata/4/`, and no `syncnets` entry in the ENR; **[verify]** the size against the ~500 estimate and split the metadata version out if it does not fit.
- Tests: only the first 16 bits are ever set; the stable subnet computation; the v4 metadata round trip.

**M9 · Add `Status` v3 with the finalized slot** (~700)
- Spec: `Status` v3.
- Change: the message and schema, the handler, and peer comparison by finalized slot; block types for by-range and by-root follow the fork digest.
- Tests: encoding; a peer on another finalized chain is disconnected; the same chain is accepted.

**M10 · Sync a Pqdc chain from genesis** (~500)
- Change: sync target selection by finalized slot and head; imported blocks go through `PqdcForkChoice`.
- Tests: a node syncs a `ChainBuilder` chain from a peer and is joined one full slot after it starts handling messages.

### Phase N. Two nodes

**N1 · Test two nodes** (~600)
- Change: a two-node test (in-memory network first; an acceptance test if the DSL can load a custom genesis **[verify]**).
- Tests: both propose, their heads agree, finality advances on both; one node restarts and rejoins.

**N2 · Document running a Pqdc devnet** (~300)
- Change: a runbook in `docs/pqdc/` (config, genesis, keys, flags), and this plan's status brought up to date.

### Phase O. Deferred

Not needed for the first devnet. Each can be scheduled any time after phase F.

**O1 · Process preregistration and voluntary exit requests** (~700)
- Spec: `process_validator_preregistration_request`, `process_builder_preregistration_request`, `process_voluntary_exit_request`.
- Port: those parts of `ExecutionRequestsProcessorPq`, with the newer rules of section 3.3. The two PQ registration request lists are bounded by their limits and otherwise ignored.

**O2 · Process deposit, withdrawal and consolidation requests with deposit keys** (~800)
- Spec: PQ `process_deposit_request`, `process_withdrawal_request`, `process_consolidation_request`, `is_valid_switch_to_compounding_request`, `initiate_validator_consolidation`.

**O3 · Process builder deposit and exit requests, and lift the empty-requests rule** (~600)
- Spec: PQ `process_builder_deposit_request`, `add_builder_to_registry`, `process_builder_exit_request`, `apply_parent_execution_payload`.
- Change: F7's version-1 restriction goes.

**O4 · Add ERC-8519 keystores** (~700)
- Spec: ERC-8519 at `c3874cb5`: the EIP-2335 keystore with version 5, `aes-256-ctr`, a 64-byte decryption key, scheme `leanxmss`, and the ERC-8517 account seed as its secret.
- Port: `Erc8519KeyStore`, `Erc8519KeyStoreData`, the `KeyStore`, `CipherFunction` and `KeyStoreData` changes, and the ERC-8517 path parser it adds to `Erc8517` (#11873 on `origin/pq-devnet-2`). #11675's own format (`PqKeyStore`, `PqKeyStoreData`, `PqKeyStoreSecrets`) is not ported.
- Tests: the ERC's scrypt and PBKDF2 vectors; a version 4 keystore, another scheme, a 32-byte decryption key and a wrong password are refused.

**O5 · Add the key generation command** (~900). Port: `GeneratePqKeysCommand`, `PqKeyGenerator` (#11675). Change: it writes ERC-8519 keystores from a mnemonic, where the port's still writes #11675's format.

**O6 · Load validators from ERC-8519 keystores** (~900)
- Port: the keystore path of `PqValidatorKeyLoader`, the `LocalValidatorSource` changes and `XmssOnlySigner` (#11873 on `origin/pq-devnet-2`).
- Tests: the public key derived from the decrypted seed must equal the keystore's `pubkey`, as the ERC requires (its vectors' key was checked in A7); a keystore whose path names another chain ID is refused.

**O7 · Add the devnet XMSS cache source and benchmarks** (~900). Port: `DevnetXmssCacheSource` (#11719, #11721, and #11854 on `origin/pq-devnet-2` for key sets of up to 2^20 keys) with `Xmss.publicParameter`, `XmssBenchmark`, `LeanVmBenchmark`. pq-devnet-2 keeps the `.bin`, `.vrf` and `.xmss` file formats of pq-devnet-1.

---

## 8. Risks and open questions

1. **Size.** About 70,000 lines in 106 commits before the first devnet, of which the PQ foundation (phases A, C, parts of D to F, J) is roughly a third. The first runnable result comes late, after phase L. Phases A to C and G can be reviewed in parallel with the state transition to shorten the path.
2. **Spec churn.** `dc-pq-yolo` is one commit on a research branch that changes daily. Every fixture names its commit, so a re-pin shows up as failing fixtures rather than silent drift. Re-read `git diff <old> <new> -- specs/_features/eip8453 specs/_features/pq` before each re-pin.
3. **Port drift.** The port source follows an older PQ spec (section 3.3) and was written for other milestones. A port that compiles is not thereby correct: each is re-read against the spec, and the PQ-layer rules get their own fixtures (`operations`, `epoch`).
4. **The finalized-checkpoint adapter** (section 5.5) is the largest integration risk. If the audit in H6 finds more than a handful of epoch-start assumptions, the fallback is to carry the finalized slot explicitly through the store.
5. **The storage seam** (H1, H3). The block index interface is small today, but `ProtoNodeData` and `BlockCheckpoints` carry Casper FFG shapes, and the tree's post-state facts are not in the stored block metadata. H3 decides whether to replay at startup or store them.
6. **Proving against the slot timeline.** One proof at a time per process. Head vote aggregates must be proven between 40% and 60% of the slot and FG aggregates between 60% and 80%; on minimal that is 1.2 s each. Measured on the port source: 64 signatures in 68 ms, merging 4 proofs in 221 ms. Fine for a small devnet; a node with many validators in several committees will collide.
7. **Key material.** A VRF tree takes about 7 minutes on one core to derive (16 before lean-pq 0.19.1), and since lean-pq 0.22.0 a signing key takes 17 s for 2^20 leaves and about 19 hours for all 2^32. Devnets depend on pruned keys, whose range the genesis tooling must share (5.11), with saved or precomputed trees (J3 to J5). Without them a 64-validator node needs a long first start.
8. **Head vote openings every slot.** Each validator needs its secret for every slot (one hash) and a full VRF proof when it wins (K3).
9. **Cost of the spec's loops.** `has_quorum` walks the active set three times per block; `get_attestation_committee` and `get_fg_duty_positions` walk the registry; the lottery sums a snapshot's weights. Caches are planned where the spec suggests them (E3, E5). Measure before optimising further.
10. **Genesis agreement.** Other clients must derive the same genesis from the same PQ genesis. Compare state and block roots before anything else on a shared devnet.
11. **The in-process weight query** hands a validator's slot secret to the beacon node. Acceptable in one process, not for a remote validator client.
12. **No Beacon API.** Explorers, health checks and Kurtosis tooling that read REST will not follow a Pqdc chain in version 1.
13. **Interim spec rules.** `should_extend_payload` is marked *TODO*, and the PTC votes are outside the view merge. Implement as written and expect change.
14. **Fork choice cost when finality stalls.** The tree grows with the unfinalized chain, and each evaluation is O(nodes × votes). Add memoisation of ancestry and subtree weights if a stall test shows it matters.
15. **Empty execution requests in version 1** (open question c). A network with a real execution layer that emits requests needs phase O first.

---

## 9. Appendix

### 9.1 Commands

```bash
# What the spec branch adds to upstream pq
git -C /Users/work/projects/consensus-specs diff fe2a31bd5 cfb6959e4 --stat

# PQ-layer changes since the port source's pin
git -C /Users/work/projects/consensus-specs diff 4c296784 fe2a31bd5 -- \
  specs/_features/pq presets/minimal/pq.yaml presets/mainnet/pq.yaml

# Read a file on the port source, or list what a PR changed
git show origin/pq-devnet-1:infrastructure/xmss/src/main/java/tech/pegasys/teku/xmss/Xmss.java
git log --oneline --grep '#11652' origin/pq-devnet-1
git show --stat <hash>

# Review a port against its source
git diff --no-index <(git show origin/pq-devnet-1:<old path>) <new path>

# Rebuild the executable spec
cd /Users/work/projects/consensus-specs
make pyspec

# Size of the commit being prepared
cd /Users/work/projects/teku
git diff --cached --shortstat

# Format, then test the modules a commit touched
./gradlew spotlessApply
./gradlew :infrastructure:xmss:test
./gradlew :ethereum:spec:test
./gradlew :storage:test
./gradlew :ethereum:statetransition:test
```

### 9.2 Where each part of the port source goes

| PR on `origin/pq-devnet-1` | Content | Plan commits |
|---|---|---|
| #11652 | leanXMSS module | A1, A2 |
| #11710, #11758 | signing-tree caches | A3, J5 |
| #11732 | leanVM in process | A4, A5 |
| #11702 | Keccak VRF hashing, keys derived from BLS keys | J3 (the hashing is not ported, see A6; the derivation is replaced by #11848's) |
| #11673 | VRF tree, leaf protection, signer | J1, J2 (the tree is not ported, see A6) |
| #11704 | precomputed VRF states | J4 |
| #11700 | bottom-tree warm-up | not ported (J6 dropped) |
| #11656 | `Validator` and `Builder` interfaces, XMSS variants, preregistration records, PQ state schema | C1, C2, D1, D2, D8, D11 |
| #11657 | execution requests | D2, D3 |
| #11659, #11660 | XMSS signature type, signed wrappers, PTC message, block body | C3, D10 |
| #11664, #11666, #11667 | helpers, epoch and block processing | E1, E4, E9, F1, F2 |
| #11665 | request processing | O1, O2, O3 |
| #11674 | test keys and test chains | F10 |
| #11677, #11679 | XMSS in gossip checks | M2, M3 |
| #11681 | 16 attestation subnets | M8 |
| #11690, #11697, #11703 | block production and XMSS-signed duties | I5, K6 |
| #11694 | validators found by XMSS key | J7 |
| #11675 | key generation (its keystore format and loading are not ported) | O5 |
| #11719, #11721 | devnet XMSS cache source | O7 |
| #11872 (`pq-devnet-2`) | lean-pq 0.19.2 | A7 |
| #11848 (`pq-devnet-2`) | ERC-8517 seeds; devnet keys from a mnemonic file | A8, J3 |
| #11873 (`pq-devnet-2`) | ERC-8519 keystores and their loading | O4, O6 |
| #11854 (`pq-devnet-2`) | devnet XMSS cache for larger key sets | O7 |
| not used | the EIP8483 and PQ milestones and upgrades (#11649, #11654, #11668, #11669), PQ attestations, pool and aggregate gossip (#11678, #11680, #11689, #11692, #11695, #11696, #11711, #11713, #11714, #11722, #11734), fork choice glue (#11676, #11726), REST, events and remote client (#11682 to #11685, #11691, #11693, #11739, #11740), reference tests (#11671, #11687), sidecar and timing (#11705 to #11709, #11712), spec pin bump (#11737) | |

### 9.3 Names used in this plan

| Name | Meaning |
|---|---|
| Pqdc | the fork: post-quantum signatures with decoupled consensus, consensus-specs `eip8453` |
| PQ layer | what EIP-8453 inherits from `specs/_features/pq/` |
| port source | `origin/pq-devnet-1` |
| FG | finality gadget |
| AC | available chain |
| height, target | FG step, and the block that opens it |
| finality pair | the `finality` checkpoint of an attestation, naming a pending justification |
| round | `SLOTS_PER_ROUND` slots; every active validator attests once |
| dynasty | AC counter that advances when a block of the current dynasty is finalized |
| ticket, seat | one win in the head vote lottery, and its index in the committee |
| lock (fast, slow) | a node the head walk must stay compatible with until it expires or is unlocked |
| frame | the subtree under the finalized block, with its viable heads |
| joined | awake since the start of the previous slot; required for every duty |
| the tree, the rules, the service | the three layers of the new fork choice (section 5.7) |
