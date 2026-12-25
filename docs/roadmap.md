# Roadmap

Purpose: list the lots of VNDBA 5.0.0 in order, with their dependencies, the critical path, the lots that can run in parallel, the gates and the acceptance recipe.
Status: draft for 5.0.0, last reviewed 2026-12-14

The numbering of the lots is fixed. Lots are never merged, renumbered or reordered. The scope, questions, acceptance criteria and tests of each lot are in [lots](process/lots.md). How a lot is run is in [workflow](process/workflow.md).

## Rules of the roadmap
| ID | Rule | Status |
|---|---|---|
| ROAD-1 | One lot is one or more discussions and one or more pull requests against `v5`. A lot that is not specified is not started. | Decided |
| ROAD-2 | A lot starts only when the lots it needs (column "Needs") are merged, unless this document marks it as parallelizable. | Recommended |
| ROAD-3 | While working, run the tests that concern the change. Before a pull request, run all tests and all guards. | Decided |
| ROAD-4 | Every new decision of a lot is recorded as a decision record ([decisions](decisions/README.md)). | Decided |
| ROAD-5 | A gate is checked in the lot that lists it. If a gate fails, the fallback of the gate table applies and the owner is told before the lot continues. | Recommended |
| ROAD-6 | Measurements are reported with the unit and "emulator, indicative" when taken on an emulator. No physical phone is available. | Decided |

## Ordered list of lots
Group "Critical" means the lot is on the critical path. Group "Parallel" means the lot can run beside the critical path once its needs are merged.

| Lot | Title | Needs | Gates checked | Group |
|---|---|---|---|---|
| L0 | Skeleton and guards | Documentation steps D1 to D4 | G2, G3 (skeleton), G5 | Critical |
| L1 | Design system and shell | L0 | G6 | Critical |
| LA | App state and startup reactions | L1 | - | Critical |
| L2 | VNDB API client | L0, LA | - | Critical |
| L3 | Local database | L0, L2 | - | Critical |
| L4 | Login and session | L1, L2, L3 | - | Critical |
| L5 | Synchronisation | L4 | - | Critical |
| LE | CI emulators | L5 | - | Parallel |
| L6 | Settings and Preferences | L1, LE | - | Parallel |
| L7 | My VN list | L5 | - | Critical |
| L8 | VN details: core | L7 | - | Critical |
| LP | Description parser | L0 | - | Parallel |
| LL | Privacy policy | L0 | - | Parallel |
| L9 | VN details: tabs | L8, LP | - | Critical |
| L10 | List editing | L9 | - | Critical |
| L11 | Search | L1, L2 | - | Parallel |
| L12 | Rankings | L1, L2 | - | Parallel |
| L13 | Statistics | L1, L2 | - | Parallel |
| L14 | Explore (hub) | L11, L12, L13 as drawn in the graph below | - | Parallel |
| L15 | Recommendations (candidate for a cut) | L14 | - | Parallel |
| L16 | Delivery of 5.0.0 | L10, LL, T6, the acceptance recipe | G3 (real app) | Critical |
| T1 | Telemetry: masking of messages | L0 | - | Parallel |
| T2 | Telemetry: consent, welcome screen | LA, L1, L6, LL | - | Parallel |
| T3 | Telemetry: PostHog adapter, crash capture | T1, T2, L2 | G4 | Parallel |
| T4 | Telemetry: withdrawal of consent | T3 | - | Parallel |
| T5 | Telemetry: remote configuration | T3 | - | Parallel |
| T6 | Telemetry: delivery and trace deobfuscation | T1 to T5, just before L16 | - | Critical (before L16) |
| Recette | Acceptance recipe of the telemetry (invariants `TEL-I1` to `TEL-I13`) | T1 to T6, just before L16 | - | Critical (before L16) |

T1 to T6 are the six telemetry lots. They are designed in the [telemetry documents](telemetry/README.md); the foundation there is a prerequisite of T1.

## Dependency graph
```
Docs D1-D4 -> L0 -> L1 -+-> L6 (parallel; L6 and LA also feed T2)
                        +-> LA
                  L0 -> T1
                  L0 -> LL -> T2 (the URL of the privacy policy), and LL -> L16
            L0 -> L2 ---+
            L0 -> L3 ---+
            L1 ---------+-> L4 -> L5 -> L7 -> L8 -> L9 -> L10 -> L16
            L5 -> LE (CI emulators) -> L6
                 LP (from L0) -----------------------------> L9
            L2 + L1 -> L11, L12, L13 -> L14 (Explore) -> L15 (recommendations, optional)
            T3 after T1, T2 and L2; T4 and T5 after T3          T6 and the acceptance recipe just before L16
```

## Critical path
D1-D4 -> L0 -> L1 -> L2 -> L3 -> L4 -> L5 -> L7 -> L8 -> L9 -> L10 -> L16, with T6 and the acceptance recipe before L16.

## Lots that can run in parallel
LP, LL, LE, L6, L11, L12, L13, L14, L15 and T1 to T5. Parallel does not mean unspecified: each lot still needs its specification and its own discussion.

## Gates
Defined in [quality gates](architecture/quality-gates.md); repeated here with the lot that checks each one and the fallback.

| Gate | What | Checked in | If it fails | Status |
|---|---|---|---|---|
| G1 | The F-Droid scanner finds nothing on the full stack | Before the rewrite | - | Passed |
| G2 | A local `fdroid build` works; platform 37.2 is downloadable | L0 | Older Compose BOM; `sudo:` lines in the recipe for the JDK | Passed on the skeleton (2026-12-15); the build server's JDK and platform stay Open until L16 |
| G3 | Reproducible build on the skeleton, then on the real app | L0, then L16 | Track down the source of the difference | Skeleton: Passed (2026-12-15); real app: Open |
| G4 | The PostHog event upload works under OkHttp 5.5.1 | T3 | Pin OkHttp 4.12.1 | Open |
| G5 | Every guard fails on a faulty sample | L0 | Fix the rule | Open |
| G6 | `@Preview` renders in Android Studio | L1 | A dedicated test module | Design system: Passed (2026-12-15, L1 pull request 2: every preview of `:domain:designsystem` rendered in Android Studio, light and dark); Shell: Passed (2026-12-15, L1 pull request 3: the previews of the four feature modules rendered in Android Studio, light and dark); Fast scroller: Passed (2026-12-16, L1 pull request 5: `FastScrollerPreview` and `ThumbAndBubblePreview` rendered in Android Studio, light and dark) |
| G7 | Results of the design-verification spikes | Done | - | Passed |

Other checks that lot L0 carries, without a gate number: Detekt 1.23.8 on Kotlin 2.5 syntax, and platform 37.2 (part of G2).

## Risks of the plan
- No physical phone is available: every runtime measurement comes from an emulator and is indicative.
- Reproducibility was proven only on a small app (gate G3 repeats it on the real app).
- The JDK and platform of the F-Droid build server are unknown (gate G2).
- Detekt 1.23.8 on Kotlin 2.5 is only partly tested (lot L0).
- The GitHub Actions durations of `checks` (8 to 15 minutes) and `release-build` (8 to 12) are estimates, not measurements. The jobs of `release` were measured (reproducibility 4 min 46 s on 2026-12-15, [release](process/release.md)).
- The F-Droid scanner does not inspect `.so` files.

## Open points
- L4 ships its own minimal Settings hub with one row, the VNDB account; L6 adds the Preferences rows (Decided by the owner, 2026-12-21, [L4](specs/L4/README.md)).
- L14: the graph draws L11, L12 and L13 as the needs of L14. Whether Search (L11) is needed by Explore, or only Rankings and Statistics, is to settle when L14 is specified.
- LA is placed after L1 and is needed by T2; L5 registers the first reaction ([ADR 0027](decisions/0027-list-synchronisation-by-a-full-read.md)), L6 adds the second ([ADR 0031](decisions/0031-preferences-image-levels-and-theme-at-startup.md)). L4 is independent of LA (Decided by the owner, 2026-12-16, [LA](specs/LA.md), [ADR 0020](decisions/0020-startup-reactions-in-the-app-view-model.md)); L4 adds no reaction ([ADR 0025](decisions/0025-session-token-storage-and-logout.md)).
- LL is needed by T2 only for the URL of the privacy policy and by L16 for the published page. Whether T2 can start with the URL fixed and the page still a draft is to settle when T2 is specified.
- T2 needs L6 for the Preferences row of the consent. T2 delivers the row, in the screen that L6 creates.
