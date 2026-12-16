# PQ fast path status (2026-12-16)

The plan is [pq-fast-plan.md](pq-fast-plan.md); this page says how far it got.

**Where it stands**

- **Branch:** `pq-fast` on master `2e9ff22110`, merged in at `40d98ef593`.
  - Phase A (crypto) is done, at 160 bits since S1 and S2.
  - B1–B5 added the PQ milestone, its config, presets and constants, a spec version that runs Heze's logic, and the fork epoch option.
  - There is no PQ consensus logic yet.
- **Progress:** 14 of 73 version-1 plan entries are done (A1–A9, B1–B5), and 2 of phase S's 3 (S1, S2).
  - Two later entries now come before M: U3 and O1 (plan 3.7).
  - Phase U (live upgrade) has 10 entries and phase O (deferred) 8.
- **Spec pin:** `pq-orbit` at `eda0e51e`, orb-devnet-0's (plan decision 4).
  - The crypto is at the pin: `lean-pq` 0.24.0-beta.1 (160-bit leanXMSS), built from leanVM's pre-release `bindings-v0.24.0-beta.1`.
  - B2 and B3 still hold the old pin `60cdd0746`'s values, which S3 moves:
    - B2: the config's `CORE_SIZE` 6,144 and `ORBIT_SIZE` 2,048, the `MAX_EFFECTIVE_BALANCE_PQ` preset, and no `MAX_ORBIT_ATTESTATION_SIGNATURES_PER_BLOCK`;
    - B3: `PqConstants`' 144-bit sizes, which disagree with `XmssConstants` until then (only `PqConstantsTest` reads them); its 12-byte deposit prefix; and its weight names.
  - Plan 4.11 lists the other rule changes at `eda0e51e` and the entries they touch.
- **orb-devnet-0** ([its page](https://notes.ethereum.org/@ethpandaops/orb-devnet-0), a draft) starts at PQ genesis on `eda0e51e` with 160-bit leanXMSS and 24,000 validators.
  - Teku is in it through `pq-fast-yolo`, unreviewed, on `origin` as `orb-devnet-0` (image `ethpandaops/teku:orb-devnet-0`).
  - It was tested on 2026-12-16 and is fully compliant.
- **What the devnet changes for `pq-fast`** (plan 3.6, 3.7):
  - **Config:** it comes from egg and `eth-beacon-genesis`, with no FOCIL keys, as FOCIL is declined for Hegotá. Master's Heze refuses a config without them once Heze is scheduled, which PQ forces. So U3, FOCIL out of Heze (yolo's `b22ee6a064`), runs before M.
  - **Keys:** they come as ERC-8519 keystores of ERC-8517 account seeds, over XMSS leaves 0:65535 and VRF slots 0:1048575, for validators that have no BLS key. So O1 (yolo's `4c5df5172a`) runs before M, after J3.
  - **Telemetry:** every client is asked for `--telemetry-events=cl,orbit,cl-attestation`. That is O8 (yolo's `771df6b629`, `815f388b45`, `1a6fa96f47`).
  - **Interop keys:** Prysm and Lodestar take them from an ERC-8517 mnemonic, so M4 needs Teku's interop validators from one too.
- **Security** (plan 4.10): "160-bit" names the 20-byte hashes.
  - `ethereum/lean-xmss` proves 159-bit SUF-CMA in the random permutation model.
  - That is a classical bound, and it holds with one signature per leaf.
  - It states no level against a quantum adversary; generic Grover search would leave about 80 bits **[inferred]**.
  - The scheme is under audit.
- **Other clients** (checked 2026-12-15):
  - Prysm's `orb-devnet-0` follows `pq-orbit` with leanVM 0.24 and the new core and orbit sizes, and orders PQ after Heze. It has been updated since.
  - Lodestar's `nflaig/orb-devnet-0-impl` (PR 11176) implements `pq-orbit` at `03107a1c5` as the fork `izar`. It finalized together with `pq-fast-yolo` on the mainnet preset. Its own minimal preset caps orbit signatures at 32, where the spec has 16.
  - Lighthouse's `pq-fast` (`52478e1581`) follows `pq-orbit` up to `ff59f2288`, before the 160-bit sizes.

**What works today**

- **PQ milestone (B1, `34696a9211`):** `SpecMilestone.PQ` after Heze, in every exhaustive switch and the REST version enum.
- **Config and presets (B2, `b267b14d13`):** `SpecConfigPq` with PQ's presets on four networks and its configs, `PQ_FORK_VERSION` and `PQ_FORK_EPOCH`, earlier unscheduled forks pulled to PQ's epoch, PQ's fork version in `computeForkVersion`. Values of `60cdd0746`. It reads every PQ key egg writes.
- **Constants (B3, `79eb7f70e8`):** `PqConstants` and `Domain.ORBIT`. The participation weights are read per milestone through `MiscHelpersAltair.getParticipationFlagWeights()`. Values of `60cdd0746`.
- **Spec version (B4, `92ca229f7a`):**
  - A config that schedules PQ builds a PQ spec.
  - `SpecLogicPq` and `SchemaDefinitionsPq` are Heze's for now, and an interim `PqStateUpgrade` sets the PQ fork version.
  - Tests get `TestSpecFactory.createMinimalPq()` and friends, and the REST integration tests start at PQ genesis.
- **Fork epoch option (B5, `eafad169f2`):** `--Xnetwork-pq-fork-epoch`.
- **leanXMSS (`infrastructure/xmss`), 160-bit since S1 (`9393a48267`):**
  - `lean-pq` 0.24.0-beta.1, whose `LeanPq.protocolVersion()` is 9.
  - Keys are 40 bytes and signatures 2,264, with the 4-byte leaf index first. Messages must be 40 bytes, the spec's padded signing roots.
  - Signing works over a pruned leaf range, and signatures verify at any leaf.
  - Signing-key caches save and reload.
  - Checked at `eda0e51e` against:
    - the spec's `xmss_kat.json`;
    - a pruned key built the way the spec's test helpers build theirs;
    - the spec's 8 `xmss/verify` cases (`XmssVerifySpecTest`, until C5 runs the vectors).
- **VRF (`infrastructure/xmss`), 40-byte nodes since S2:**
  - Trees are depth 32 over SHAKE256, with 33-part proofs of 1,320 bytes; tree caches save and reload.
  - lean-pq's tree is the spec's:
    - secrets and low siblings equal `compute_vrf_secret` and `compute_vrf_node`;
    - its proofs pass the spec's `is_valid_vrf_proof`;
    - one full tree's root agrees three ways: the spec's rules, lean-pq natively, and Teku's `VrfTree`. The Teku check is an opt-in test: `TEKU_XMSS_FULL_VRF_TREE=true`, about 17 minutes.
- **SHAKE256:** `Hash.shake256(input, outputLength)` in `infrastructure/crypto`, checked against the spec's `shake256` at 40 bytes.
- **ERC-8517:** XMSS and VRF seeds derived from a mnemonic (`infrastructure/bls-keystore/.../pq/`), the derivation orb-devnet-0's key tool uses (to check against its `pq-seeds` output before J3).

**Measured** (lean-pq 0.24.0-beta.1, this machine, one thread; 0.23.0-beta.3's figures in brackets; plan 5.9)

| Operation | Cost |
|---|---|
| XMSS key build | 49,000 leaves/s (60,600): 21.4 s for 2^20 leaves (17 s), about 24 h for a full key (20 h) |
| XMSS sign / verify | 26.7 ms (25) / 14.3 µs (12) |
| XMSS cache of 2^20 leaves | 20,488 bytes (18 KB), loads in 1.6 ms (under 1 ms) |
| Full VRF tree | 1,040 s, about 17 min (16 min) |
| VRF proof / verify | 0.28 ms from a tree pruned to 2^20 slots / 0.0072 ms (0.006) |

A full mainnet block's 1,152 signatures take about 16 ms to verify on one core. The devnet's key tool measured leanVM 0.24 on an Apple M5 Max at 1.25 s for 2^16 leaves on one core. A 160-bit one-time key costs 266 Keccak permutations, against 237.

**Open decisions** (defaults in plan section 0)

| # | Question | Default |
|---|---|---|
| a | Milestone name | `PQ` |
| b | How the first devnet starts | PQ at genesis, as orb-devnet-0 does; the Heze upgrade later (phase U) |
| c | Heze | Master's Heze without FOCIL (U3, before M). The rest of the catch-up (EIP-8015, EIP-8483) only for phase U, agreed with the Teku team |
| d | Genesis attesting sets | Settled by the spec: `initialize_attesting_sets`. Check the genesis tool's and Prysm's roots before M1 |
| e | Devnet keys | ERC-8517 seeds from a mnemonic, over XMSS leaves 0:65535 and VRF slots 0:1048575, loaded from ERC-8519 keystores (O1, before M) |
| f | Fast confirmation | Refused on PQ in version 1 |
| g | Beacon API | Read-only PQ JSON only |
| h | Teku on an orb devnet before `pq-fast` reaches M | Through `pq-fast-yolo`, unreviewed: on `origin` as `orb-devnet-0`, tested and fully compliant (plan 3.7, risk 14) |

**Next**

1. S3: `PqConstants`, the configs and the presets at `eda0e51e`.
2. C1–C5 at the new pin. C1 is `18a4165c3a` without its plan-doc hunk, as `13ac7d19a6` on `pq-fast-yolo`. C5 also runs the `xmss/verify` vectors, which `XmssVerifySpecTest` holds until then.
3. Before M, besides D–L: U3 (FOCIL out of Heze) and O1 (ERC-8519 keystores), from `pq-fast-yolo`.
4. Watch:
   - the final leanVM 0.24 release, and lean-xmss's audit;
   - orb-devnet-0's final spec pin and preset;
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
| `d4071f0356` | | Re-pin the PQ fast plan to orb-devnet-0's spec |
| `40d98ef593` | | Merge branch 'master' into pq-fast (master `2e9ff22110`) |
| `eafad169f2` | B5 | Add the PQ fork epoch option |
| `9393a48267` | S1, S2 | Move to the 160-bit lean-pq and pq-orbit eda0e51e's XMSS and VRF sizes |

A1–A7 are cherry-picks from `zilm/pq-dc-yolo`, each without its hunks to `docs/pqdc/` and its leanVM and `pqdc/crypto` files. That branch's leanVM commits are not taken. B2–B4 are `pq-fast-yolo`'s `041d9bb1fd`, `d424b0314b` and `7d96ed0f54`, reviewed against the spec at `60cdd0746`. B5 is its `b9148ce478` unchanged. S1 and S2 take the crypto hunks of its `dc25b7cae1`, and add `XmssVerifySpecTest`.

</details>

<details>
<summary>Phases</summary>

| Phase | Entries | State |
|---|---|---|
| A. Crypto foundation | A1–A9 | done (160-bit since S1 and S2) |
| B. Milestone skeleton | B1–B5 | done (B2 and B3 at `60cdd0746`; S3 moves them) |
| S. 160-bit leanXMSS and the devnet pin | S1–S3 | S1, S2 done; S3 next |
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
| U. Live upgrade from Heze | U1–U10 | not started; U3 before M |
| O. Deferred | O1–O8 | not started; O1 before M |

</details>
