# PQ fast path status (2026-12-14)

The plan is [pq-fast-plan.md](pq-fast-plan.md); this page says how far it got.

**Where it stands**

- Branch `pq-fast` on master `dab62cc901`. Phase A (crypto) is done and B1 added the PQ milestone; no consensus logic yet.
- 10 of 73 version-1 plan entries are done (A1–A9, B1). Phase S (160 bits) has 3 more entries, phase U (live upgrade) 10 and phase O (deferred) 7.
- **The crypto moves to 160 bits** (plan decision 3, 4.10, phase S). leanXMSS goes from 144-bit (18-byte hashes) to 160-bit (20-byte hashes): keys from 36 to 40 bytes, signatures from 1,894 to 2,260 plus the leaf index, signed messages from 36 to 40 bytes. `ethereum/lean-xmss` specifies it, under audit. Neither the spec nor lean-pq has it yet, so phase A, and every size on this page, is the 144-bit scheme's. (leanSPHINCS, the 6,772-byte stateless scheme of `ethereum/lean-sphincs`, is for transactions on the execution layer, not for Teku.)
- Spec pin: consensus-specs `pq-orbit` at `60cdd0746` (2026-12-11). The branch head, `db79612ac` (2026-12-12), is 8 commits on and computes the same: wording, and `get_core_target_balance` factored out of `process_justification_and_finalization`. A re-pin changes nothing.
- Crypto: `lean-pq` 0.23.0-beta.3. 0.23.0 (2026-12-11) is the same scheme and API (`VrfKey.fromSeedPruned(seed, first, last)`, renamed arguments) with a fix to the Linux x86-64 native libraries; the spec still pins `0.23.0b3`.
- `pq-fast-yolo`: an unreviewed prototype of B2–M6 on top of this branch's B1, with a commit for each entry (plan 3.6, rule 9). Every PQ vector Teku runs passes on it, and two Teku nodes on it finalize, alone and under Kurtosis.
- Prysm: `pq-fast-path` `8a2a327b8` and `pq-orbit` `93a26b21b` have not moved (checked 2026-12-14) and still pin upstream `pq` `a4d16c5be5`, so no client to interoperate with on `pq-orbit` yet (plan 3.4).

**What works today**

- **PQ milestone (B1, `34696a9211`):** `SpecMilestone.PQ` after Heze, in every exhaustive switch and the REST version enum.
- **leanXMSS (`infrastructure/xmss`), 144-bit:**
  - Keys are 36 bytes and signatures 1,894. Messages must be 36 bytes, the spec's padded signing roots.
  - Signing works over a pruned leaf range, and signatures verify at any leaf.
  - Signing-key caches save and reload.
  - Checked against the spec's `xmss_kat.json` and against a pruned key built the way the spec's test helpers build theirs.
- **VRF (`infrastructure/xmss`):**
  - Trees are depth 32 over SHAKE256, with 36-byte nodes and 33-part proofs; tree caches save and reload.
  - lean-pq's tree is the spec's:
    - secrets and low siblings equal `compute_vrf_secret` and `compute_vrf_node`;
    - its proofs pass the spec's `is_valid_vrf_proof`;
    - one full tree's root agrees three ways: the spec's rules, lean-pq natively, and Teku's `VrfTree`. The Teku check is an opt-in test: `TEKU_XMSS_FULL_VRF_TREE=true`, about 16 minutes.
- **SHAKE256:** `Hash.shake256(input, outputLength)` in `infrastructure/crypto`, checked against the spec's `shake256`.
- **ERC-8517:** XMSS and VRF seeds derived from a mnemonic (`infrastructure/bls-keystore/.../pq/`).

**Measured** (lean-pq 0.23.0-beta.3, 144-bit, this machine, 14 cores; S1 measures the 160-bit scheme)

| Operation | Cost |
|---|---|
| XMSS key build | 60,600 leaves/s: 17 s for 2^20 leaves, about 20 h for a full key |
| XMSS sign / verify | about 25 ms / 12 µs |
| XMSS cache of 2^20 leaves | 18 KB, loads in under 1 ms |
| Full VRF tree | about 16 min on one core, 2.4 MB cache |
| VRF proof / verify | about 0.05 ms / 0.006 ms |

**Open decisions** (defaults in plan section 0)

| # | Question | Default |
|---|---|---|
| a | Milestone name | `PQ` |
| b | How the first devnet starts | PQ at genesis; the Heze upgrade later (phase U) |
| c | Heze catch-up (EIP-8015, EIP-8483) | Only for phase U, agreed with the Teku team |
| d | Genesis attesting sets | Agree with the other clients and the genesis tool |
| e | Devnet keys | Seeds from the BLS secret key, as the genesis tool, Prysm and Lighthouse do |
| f | Fast confirmation | Refused on PQ in version 1 |
| g | Beacon API | Read-only PQ JSON only |

**Next**

1. B2–B5: config and presets, constants, spec version, fork epoch option. `pq-fast-yolo` has them as `041d9bb1fd` (B2, B3, to split), `d424b0314b`, `7d96ed0f54` and `b9148ce478` (plan 3.6).
2. C1–C5: C1 is `18a4165c3a` without its plan-doc hunk, as `13ac7d19a6` on `pq-fast-yolo`.
3. Phase S, once the spec pins a lean-pq with 20-byte hashes. Until then every size comes from the constants (`XmssConstants`, `Vrf.NODE_SIZE`, `PqConstants`), so that S3 is constants and fixtures.
4. Taking `lean-pq` 0.23.0 (same scheme) can wait for S1, unless a Linux x86-64 devnet needs its native-library fix first.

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

A1–A7 are cherry-picks from `zilm/pq-dc-yolo`, each without its hunks to `docs/pqdc/` and its leanVM and `pqdc/crypto` files. That branch's leanVM commits are not taken.

</details>

<details>
<summary>Phases</summary>

| Phase | Entries | State |
|---|---|---|
| A. Crypto foundation | A1–A9 | done |
| B. Milestone skeleton | B1–B5 | B1 done |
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
| S. 160-bit leanXMSS | S1–S3 | waits for the spec and lean-pq |
| U. Live upgrade from Heze | U1–U10 | not started |
| O. Deferred | O1–O7 | not started |

</details>
