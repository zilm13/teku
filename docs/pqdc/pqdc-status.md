# Pqdc status (paused 2026-12-09)

Work on EIP-8453 in Teku is paused after plan entry **C1**. The plan is [pqdc-plan.md](pqdc-plan.md); this page says how far it got.

**Where it stands**

- Branch `pq-dc-yolo`, 19 commits on master `bda22420b4`, last commit `18a4165c3a`. Nothing is uncommitted.
- 17 of about 106 plan entries are done: phases A and B, and C1.
- Spec pin: consensus-specs `dc-pq-yolo` at `3c1ea7b3a`, `lean-pq` 0.22.0.
- No Pqdc consensus logic exists yet. A node with Pqdc scheduled runs Heze logic under the Pqdc fork version.

**What works today**

- **Crypto (phase A):** leanXMSS signing and verifying over a leaf range, signing-key caches, leanVM proofs (prove, merge, verify), VRF trees and proofs, and ERC-8517 seed derivation. All are checked against the spec's known answers and the EthLib vectors.
- **Milestone (phase B):** `SpecMilestone.PQDC` after Heze, its config, presets and constants with the spec's invariants checked at load, `SpecLogicPqdc` and `SchemaDefinitionsPqdc` as copies of Heze's, and `--Xnetwork-pqdc-fork-epoch`.
- **Shared types (phase C):** `Validator` is an interface; the BLS-keyed class is `ValidatorPhase0`.

**Next when resumed**

1. Check that the spec pin is still `3c1ea7b3a`; if the spec moved, update section 3.3 of the plan first.
2. C2: make `Builder` an interface (port #11656, the same split as C1).
3. Then C3 to C5, and phase D (containers).

<details>
<summary>Commits on the branch</summary>

| Commit | Plan entry | Subject |
|---|---|---|
| `005c7d40ed` | | PQ-DC plan added |
| `4399c7cd46` | A1 | Add the leanXMSS module with its value types |
| `1fbd8072c4` | A2 | Sign and verify with leanXMSS |
| `ea2a53b04a` | A3 | Save and reload signing-tree caches |
| `2caadb9f76` | A4 | Prove, merge and verify with leanVM |
| `2372514f17` | A5 | Add the proof backend to the spec module |
| `a9b0ff4b70` | A6 | Build VRF trees and proofs with lean-pq |
| `525ed97de3` | B1 | Add the PQDC milestone |
| `013077b536` | | update plan according to spec updates |
| `a0b659939d` | A9 | spec changes (verify at any leaf) |
| `9ebb424a6f` | | plan updated |
| `ad0c4a4a00` | A10 | Move to lean-pq 0.22.0 + follow-ups |
| `f5408070d4` | A8 | Derive key seeds from a mnemonic, ERC-8517 |
| `f381238e7a` | B2 | Add Pqdc after-HEZE fork config |
| `e365f20eec` | B3 | Add the decoupled-consensus presets |
| `4dce41054d` | B3b | Add the decoupled-consensus configs and constants |
| `9a3d5f056e` | B4 | Create the Pqdc spec version on Gloas logic |
| `0e6633e370` | B5 | Add the Pqdc fork epoch option |
| `18a4165c3a` | C1 | Make Validator an interface |

A7 (lean-pq 0.19.2) has no commit of its own: A10 moved the pin to 0.22.0.

</details>

<details>
<summary>Phases left</summary>

| Phase | Entries | State |
|---|---|---|
| C. Groundwork in shared types | C2–C5 | C1 done |
| D. Containers | D1–D11 | not started |
| E. State transition helpers | E1–E12 | not started |
| F. Block processing and switch-over | F1–F11 | not started |
| G. Fork choice rules | G1–G9 | not started |
| H. Fork choice in the node | H1–H8 | not started |
| I. Pools and block production | I1–I6 | not started |
| J. Keys and signing | J1–J8 | not started |
| K. Validator duties | K1–K6 | not started |
| L. Genesis start, one node | L1–L4 | not started |
| M. Networking | M1–M10 | not started |
| N. Two nodes | N1–N2 | not started |
| O. Deferred | O1–O7 | not started |

The first end-to-end result (one node finalizing) comes after phase L.

</details>

<details>
<summary>Decisions and things to remember</summary>

- Teku's Heze is not changed for this work; Pqdc builds on top of it. Small differences from the spec are noted in the plan entry that has them.
- Pqdc logic is built standalone and switched on in F9. Until then tests over all milestones stop at Heze unless they name Pqdc; 22 `TODO`s in 18 test files say "once Pqdc runs its own logic".
- The swift preset sets `SLOTS_PER_ROUND` to 4, since its epochs have 4 slots and the mainnet value 8 breaks a preset invariant.
- There is no `--Xnetwork-pqdc-fork-version` option; no other fork has one.
- Request types are left for phase D, as `REQUEST_TYPE` on each container.
- `origin/pq-devnet-1` and `-2` are port sources only; each port is re-read against the spec.
- C1's reference tests and the integration tests of `:validator:remote` were compiled but not run.
- `RestApiInterfacesIntegrationTest` fails on the development machine with a bind error whatever the change.

</details>
