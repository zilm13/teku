# PQ fast path status (2026-12-15)

The plan is [pq-fast-plan.md](pq-fast-plan.md); this page says how far it got.

**Where it stands**

- Branch `pq-fast` on master `dab62cc901`. Phase A (crypto) is done, and B1–B4 added the PQ milestone, its config, presets and constants, and a spec version that runs Heze's logic. There is no PQ consensus logic yet.
- 13 of 73 version-1 plan entries are done (A1–A9, B1–B4). Phase S (160 bits and the devnet pin) has 3 more entries, phase U (live upgrade) 10 and phase O (deferred) 7.
- **The first devnet has a spec.** The page is [orb-devnet-0](https://notes.ethereum.org/@ethpandaops/orb-devnet-0) (ethPandaOps, a draft, read 2026-12-15).
  - It starts at PQ genesis on `pq-orbit` `eda0e51e` (tentative), with 160-bit leanXMSS and 24,000 validators.
  - Launch is targeted for 2026-12-16 with three clients, not yet named (plan 3.7).
  - Teku is not in it: `pq-fast` is at B4, and `pq-fast-yolo` is at the old pin and 144 bits.
- **The spec pin moves to `eda0e51e`** (plan decision 4), 240 commits after `60cdd0746` (117 of them merges). Besides the 160-bit sizes, these rules changed (plan 4.11 maps each to the entries it touches):
  - `CORE_SIZE` is 7,168 and `ORBIT_SIZE` 1,024.
  - `MAX_EFFECTIVE_BALANCE_PQ` is gone, so the maximum is Electra's 2,048 ETH.
  - Orbit signatures are capped at 128 a block.
  - Legacy deposit keys are bound to withdrawal credentials, and deposit requests naming a BLS key are ignored.
  - Core entry is charged by quorum drift.
  - The upgrade no longer merges consolidations.
  - Genesis attesting sets come from `initialize_attesting_sets`.
- **160 bits is available.** The spec pins `py-lean-pq==0.24.0b1`. Java `lean-pq` 0.24.0-beta.1 has been on Maven Central since 2026-12-15, built from leanVM's pre-release `bindings-v0.24.0-beta.1`.
  - Its public API is 0.23's, method for method; `protocolVersion()` is 9 (0.23: 6).
  - Sizes: keys 40 bytes, signatures 2,264 (leaf index first), messages 40, VRF nodes 40.
  - Phase S no longer waits; it runs after B5.
- **B2 and B3 hold the old pin's values.** These are `60cdd0746`'s, and S3 moves them:
  - B2: the config's `CORE_SIZE` 6,144 and `ORBIT_SIZE` 2,048, the `MAX_EFFECTIVE_BALANCE_PQ` preset, and no `MAX_ORBIT_ATTESTATION_SIGNATURES_PER_BLOCK`;
  - B3: `PqConstants`' 144-bit sizes, its 12-byte deposit prefix and its weight names.
- **Other clients** (checked 2026-12-15):
  - Prysm's `orb-devnet-0` (`d87cd43a37`) follows `pq-orbit` at `03107a1c5` with leanVM 0.24 and the new core and orbit sizes, and orders PQ after Heze.
  - Lighthouse's `pq-fast` (`52478e1581`) follows it up to `ff59f2288`, before the 160-bit sizes.
  - Lodestar has an `orb-devnet-0` branch, which is its `unstable` today.
- **Devnet keys:** orb-devnet-0's key tool (`eth2-val-tools` PR #4) derives ERC-8517 seeds from a mnemonic over key ranges set per network, not from the BLS secret key (plan decision e). The ranges are not published yet.
- `pq-fast-yolo` is an unreviewed prototype of B2–M6 on top of this branch's B1 (plan 3.6, rule 9), at `60cdd0746` and 144 bits. At that pin every PQ vector Teku ran passed on it, and two Teku nodes on it finalized, alone and under Kurtosis.

**What works today**

- **PQ milestone (B1, `34696a9211`):** `SpecMilestone.PQ` after Heze, in every exhaustive switch and the REST version enum.
- **Config and presets (B2, `b267b14d13`):** `SpecConfigPq` with PQ's presets on four networks and its configs, `PQ_FORK_VERSION` and `PQ_FORK_EPOCH`, earlier unscheduled forks pulled to PQ's epoch, PQ's fork version in `computeForkVersion`. Values of `60cdd0746`.
- **Constants (B3, `79eb7f70e8`):** `PqConstants` and `Domain.ORBIT`. The participation weights are read per milestone through `MiscHelpersAltair.getParticipationFlagWeights()`. Values of `60cdd0746`.
- **Spec version (B4, `92ca229f7a`):**
  - A config that schedules PQ builds a PQ spec.
  - `SpecLogicPq` and `SchemaDefinitionsPq` are Heze's for now, and an interim `PqStateUpgrade` sets the PQ fork version.
  - Tests get `TestSpecFactory.createMinimalPq()` and friends, and the REST integration tests start at PQ genesis.
- **leanXMSS (`infrastructure/xmss`), 144-bit until S1:**
  - Keys are 36 bytes and signatures 1,894. Messages must be 36 bytes, the old pin's padded signing roots.
  - Signing works over a pruned leaf range, and signatures verify at any leaf.
  - Signing-key caches save and reload.
  - Checked against the spec's `xmss_kat.json` and against a pruned key built the way the spec's test helpers build theirs (at `60cdd0746`).
- **VRF (`infrastructure/xmss`), 36-byte nodes until S2:**
  - Trees are depth 32 over SHAKE256, with 33-part proofs; tree caches save and reload.
  - lean-pq's tree is the spec's:
    - secrets and low siblings equal `compute_vrf_secret` and `compute_vrf_node`;
    - its proofs pass the spec's `is_valid_vrf_proof`;
    - one full tree's root agrees three ways: the spec's rules, lean-pq natively, and Teku's `VrfTree`. The Teku check is an opt-in test: `TEKU_XMSS_FULL_VRF_TREE=true`, about 16 minutes.
- **SHAKE256:** `Hash.shake256(input, outputLength)` in `infrastructure/crypto`, checked against the spec's `shake256`.
- **ERC-8517:** XMSS and VRF seeds derived from a mnemonic (`infrastructure/bls-keystore/.../pq/`), the derivation orb-devnet-0's key tool uses (to check against its `pq-seeds` output before J3).

**Measured** (lean-pq 0.23.0-beta.3, 144-bit, this machine, 14 cores; S1 measures the 160-bit scheme)

| Operation | Cost |
|---|---|
| XMSS key build | 60,600 leaves/s: 17 s for 2^20 leaves, about 20 h for a full key |
| XMSS sign / verify | about 25 ms / 12 µs |
| XMSS cache of 2^20 leaves | 18 KB, loads in under 1 ms |
| Full VRF tree | about 16 min on one core, 2.4 MB cache |
| VRF proof / verify | about 0.05 ms / 0.006 ms |

The devnet's key tool measured leanVM 0.24 on an Apple M5 Max at 1.25 s for 2^16 leaves on one core. A 160-bit one-time key costs 266 Keccak permutations, against 237 (plan 5.9).

**Open decisions** (defaults in plan section 0)

| # | Question | Default |
|---|---|---|
| a | Milestone name | `PQ` |
| b | How the first devnet starts | PQ at genesis, as orb-devnet-0 does; the Heze upgrade later (phase U) |
| c | Heze catch-up (EIP-8015, EIP-8483) | Only for phase U, agreed with the Teku team |
| d | Genesis attesting sets | Settled by the spec: `initialize_attesting_sets`. Check the genesis tool's and Prysm's roots before M1 |
| e | Devnet keys | ERC-8517 seeds from a mnemonic, over the network's ranges, as orb-devnet-0's key tool makes them |
| f | Fast confirmation | Refused on PQ in version 1 |
| g | Beacon API | Read-only PQ JSON only |
| h | Teku on an orb devnet before `pq-fast` reaches M | Not planned. `pq-fast-yolo` at `eda0e51e` would be an early, unreviewed way in (plan 3.7, risk 14) |

**Next**

1. B5: the `--Xnetwork-pq-fork-epoch` option, from `pq-fast-yolo`'s `b9148ce478` (template `0e6633e370`).
2. S1–S3, moving to `eda0e51e` and 160 bits:
   - S1: `lean-pq` 0.24.0-beta.1, the 160-bit `XmssConstants` and known answers, and the spec's `xmss/verify` cases.
   - S2: the 40-byte VRF and SHAKE256 lengths.
   - S3: `PqConstants`, the configs and the presets at `eda0e51e`.
3. C1–C5 at the new pin: C1 is `18a4165c3a` without its plan-doc hunk, as `13ac7d19a6` on `pq-fast-yolo`; C5 also runs the `xmss/verify` vectors.
4. Watch:
   - the final leanVM 0.24 release;
   - orb-devnet-0's final spec pin, key ranges and preset;
   - the draft spec PRs it lists (5989, 5991–5994).

Each step is left unstaged, and the user commits it as one commit (plan rule 6).

<details>
<summary>Commits on the branch</summary>

| Commit | Plan entry | Subject |
|---|---|---|
| `8ed78f7b7f` | | plan + status |
| `8c7599573d` | A1 | Add the leanXMSS module with its value types (from `4399c7cd46`) |
| `55a6a71183` | A2 | Sign and verify with leanXMSS (from `1fbd8072c4`) |
| `3ffa653bb3` | A3 | Save and reload signing-tree caches (from `ea2a53b04a`) |
| `b6c732cc87` | A4 | Build VRF trees and proofs with lean-pq (from `a9b0ff4b70`) |
| `aa98d3b05b` | A5 | Verify signatures at any leaf (from `a0b659939d`) |
| `ce04bd0d9c` | A6 | Move to lean-pq 0.22.0 (from `ad0c4a4a00`) |
| `38775eaf5c` | A7 | Derive key seeds from a mnemonic, ERC-8517 (from `f5408070d4`) |
| `ca2d76b718` | A8 | Move to lean-pq 0.23.0-beta.3 and pq-orbit's XMSS and VRF sizes |
| `d3582c53f8` | A8 | Add a full VRF tree root to the VRF known answers |
| `228f13f1e9` | A9 | Add SHAKE256 to the crypto hashes |
| `1173e015cc` | | Record phase A results in the PQ fast plan and status |
| `34696a9211` | B1 | PQ Milestone added |
| `538146b425` | | Plan the move to 160-bit leanXMSS and record what pq-fast-yolo found |
| `b267b14d13` | B2 | Add the PQ config and presets |
| `79eb7f70e8` | B3 | Add the PQ constants and read participation weights per milestone |
| `92ca229f7a` | B4 | Create the PQ spec version on Heze logic |

A1–A7 are cherry-picks from `zilm/pq-dc-yolo`, each without its hunks to `docs/pqdc/` and its leanVM and `pqdc/crypto` files. That branch's leanVM commits are not taken. B2–B4 are `pq-fast-yolo`'s `041d9bb1fd`, `d424b0314b` and `7d96ed0f54`, reviewed against the spec at `60cdd0746`.

</details>

<details>
<summary>Phases</summary>

| Phase | Entries | State |
|---|---|---|
| A. Crypto foundation | A1–A9 | done (144-bit; S1 and S2 move it) |
| B. Milestone skeleton | B1–B5 | B1–B4 done (at `60cdd0746`; S3 moves B2 and B3) |
| S. 160-bit leanXMSS and the devnet pin | S1–S3 | next after B5 |
| C. Groundwork in shared types | C1–C5 | not started |
| D. Containers | D1–D9 | not started |
| E. State helpers and epoch processing | E1–E7 | not started |
| F. Block processing and switch-over | F1–F8 | not started |
| G. Fork choice | G1–G4 | not started |
| H. Attestations without aggregation | H1–H3 | not started |
| I. Block production | I1–I3 | not started |
| J. Keys and signing | J1–J5 | not started |
| K. Validator duties | K1–K4 | not started |
| L. Networking | L1–L5 | not started |
| M. One node, then two | M1–M6 | not started |
| U. Live upgrade from Heze | U1–U10 | not started |
| O. Deferred | O1–O7 | not started |

</details>
