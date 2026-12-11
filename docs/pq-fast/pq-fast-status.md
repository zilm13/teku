# PQ fast path status (2026-12-11)

The plan is [pq-fast-plan.md](pq-fast-plan.md); this page says how far it got.

**Where it stands**

- Branch `pq-fast` on master `dab62cc901`. Phase A (crypto) is done; no consensus code yet.
- 9 of 73 version-1 plan entries are done (A1–A9). Phase U (live upgrade) has 10 more entries and phase O (deferred) has 7.
- Spec pin: consensus-specs `pq-orbit` at `60cdd0746` (2026-12-11), `lean-pq` 0.23.0-beta.3.
- Prysm: `pq-fast-path` and `pq-orbit` still pin upstream `pq` `a4d16c5be5`, so no client to interoperate with on `pq-orbit` yet (plan 3.4).

**What works today**

- **leanXMSS (`infrastructure/xmss`):**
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

**Measured** (lean-pq 0.23.0-beta.3, this machine, 14 cores)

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

1. B1: add the PQ milestone (the template is `pq-dc-yolo`'s `525ed97de3`, with PQDC renamed to PQ).
2. B2–B5: config and presets, constants, spec version, fork epoch option.
3. C1: cherry-pick `18a4165c3a` (`Validator` as an interface) without its plan-doc hunk.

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

A1–A7 are cherry-picks from `zilm/pq-dc-yolo`, each without its hunks to `docs/pqdc/` and its leanVM and `pqdc/crypto` files. That branch's leanVM commits are not taken.

</details>

<details>
<summary>Phases</summary>

| Phase | Entries | State |
|---|---|---|
| A. Crypto foundation | A1–A9 | done |
| B. Milestone skeleton | B1–B5 | not started |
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
