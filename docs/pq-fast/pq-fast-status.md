# PQ fast path status (plan written 2026-12-11)

The plan is [pq-fast-plan.md](pq-fast-plan.md); this page says how far it got.

**Where it stands**

- Branch `pq-fast` on master `dab62cc901`. Only the plan and this page exist; no code yet.
- 0 of 73 version-1 plan entries are done (phases A to M), plus 10 for the live upgrade (U) and 7 deferred (O).
- Spec pin: consensus-specs `pq-orbit` at `60cdd0746` (2026-12-11), `lean-pq` 0.23.0-beta.3.
- Cherry-pick source: `zilm/pq-dc-yolo` at `0427f1c10c` (A1–A7, C1). Port sources: `origin/pq-devnet-2` and its siblings, read against the spec before anything is taken.
- Prysm: `pq-fast-path` and `pq-orbit` still pin upstream `pq` `a4d16c5be5`, so there is no interop target on `pq-orbit` yet (plan 3.4).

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

1. Settle decisions b, d and e with the devnet coordinators and Prysm.
2. A1–A7: cherry-pick from `zilm/pq-dc-yolo` in order (A1 first), without its leanVM commits.
3. A8: move to lean-pq 0.23.0-beta.3 and `pq-orbit`'s sizes. Check that lean-pq's VRF matches the spec's `compute_vrf_*`.
4. B1–B5 from `pq-dc-yolo`'s templates, while C2–C5 proceed.

<details>
<summary>Phases</summary>

| Phase | Entries | State |
|---|---|---|
| A. Crypto foundation | A1–A9 | not started |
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
