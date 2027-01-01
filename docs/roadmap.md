# Roadmap

Purpose: list the lots of VNDBA 5.0.0 in order, with their dependencies, the critical path, the lots that can run in parallel, the gates and the acceptance recipe.
Status: draft for 5.0.0, last reviewed 2026-12-14

The numbering of the lots is fixed. Lots are never merged, renumbered or reordered, with one exception decided by the owner on 2026-12-26: the telemetry lots T1 to T6, their acceptance recipe and LL became the one lot LT, which comes right after L6. The lots L17, L18 and L19 were added on 2026-12-31 (owner, review of the pull request 234): they come before L16, and L16 keeps its number. The lots L20 and L21 were added on 2026-12-31 (owner): they also come before L16, and L21 is finished before L20 starts, because it may add lots to 5.0.0. L20 and L16 also wait for L11 to L14 (owner, 2026-12-31). The scope, questions, acceptance criteria and tests of each lot are in [lots](process/lots.md). How a lot is run is in [workflow](process/workflow.md).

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
| LE | CI emulators | L5 | - | Critical |
| L6 | Settings and Preferences | L1, LE | - | Critical |
| LT | Telemetry: consent, crash reports, remote configuration, privacy policy | LA, L1, L2, L5, L6 | G4 | Critical |
| L7 | My VN list | L5, LT | - | Critical |
| L8 | VN details: core | L7 | - | Critical |
| LP | Description parser | L8 | - | Critical |
| L9 | VN details: tabs | L8, LP | - | Critical |
| L10 | List editing | L9 | - | Critical |
| L11 | Search | L1, L2 | - | Parallel |
| L12 | Rankings | L1, L2 | - | Parallel |
| L13 | Statistics | L1, L2 | - | Parallel |
| L14 | Explore (hub) | L11, L12, L13 as drawn in the graph below | - | Parallel |
| L15 | Recommendations (candidate for a cut) | L14 | - | Parallel |
| L17 | Quotes | L9 | - | Critical |
| L18 | Producer and staff pages | L9 | - | Critical |
| L19 | Tag and trait pages, link to the list of the user | L9 | - | Critical |
| L21 | Analysis of the missing features | LP | - | Critical |
| L20 | UI and UX optimisations | L10, L11, L12, L13, L14, L17, L18, L19, L21 | - | Critical |
| L16 | Delivery of 5.0.0 | L10, L11, L12, L13, L14, L17, L18, L19, L20, L21, LT | G3 (real app) | Critical |

LT is specified in [docs/specs/LT](specs/LT/README.md). Its rules are in the [telemetry foundation](telemetry/00-foundation.md).

## Dependency graph
```
Docs D1-D4 -> L0 -> L1 ---> LA (also feeds LT)
            L0 -> L2 ---+
            L0 -> L3 ---+
            L1 ---------+-> L4 -> L5 -> LE -> L6 -> LT -> L7 -> L8 -> LP -> L9 -> L10 -> L20 -> L16
            L9 -> L17, L18, L19 (in any order) -> L20
            LP -> L21 (at any time before L20) -> L20
            L2 + L1 -> L11, L12, L13 -> L14 (Explore) -> L20
            L14 -> L15 (recommendations, optional)
```

## Critical path
D1-D4 -> L0 -> L1 -> LA -> L2 -> L3 -> L4 -> L5 -> LE -> L6 -> LT -> L7 -> L8 -> LP -> L9 -> L10, L17, L18 and L19 (in any order) -> L20 -> L16. L21 runs at any time after LP and before L20, and L11 to L14 are merged before L20.

## Lots that can run in parallel
L11, L12, L13, L14 and L15. L11 to L14 are merged before L20 starts. Parallel does not mean unspecified: each lot still needs its specification and its own discussion.

## Gates
Defined in [quality gates](architecture/quality-gates.md); repeated here with the lot that checks each one and the fallback.

| Gate | What | Checked in | If it fails | Status |
|---|---|---|---|---|
| G1 | The F-Droid scanner finds nothing on the full stack | Before the rewrite | - | Passed |
| G2 | A local `fdroid build` works; platform 37.2 is downloadable | L0 | Older Compose BOM; `sudo:` lines in the recipe for the JDK | Passed on the skeleton (2026-12-15); the build server's JDK and platform stay Open until L16 |
| G3 | Reproducible build on the skeleton, then on the real app | L0, then L16 | Track down the source of the difference | Skeleton: Passed (2026-12-15); real app: Open |
| G4 | The PostHog event upload works under OkHttp 5.5.1 | LT | Pin OkHttp 4.12.1 | Passed (2026-12-26, LT step 4 on a local server, then step 7 on the real service) |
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
- L20 and L16: do they also wait for L15, if it is kept? To settle with the decision on L15.
- L21: the features that it keeps for 5.0.0 become lots of this roadmap, placed before L20. Their number is not known.
- L4 ships its own minimal Settings hub with one row, the VNDB account; L6 adds the Preferences rows (Decided by the owner, 2026-12-21, [L4](specs/L4/README.md)).
- L14: the graph draws L11, L12 and L13 as the needs of L14. Whether Search (L11) is needed by Explore, or only Rankings and Statistics, is to settle when L14 is specified.
- LA is placed after L1 and is needed by LT, which adds the third reaction; L5 registers the first reaction ([ADR 0027](decisions/0027-list-synchronisation-by-a-full-read.md)), L6 adds the second ([ADR 0031](decisions/0031-preferences-image-levels-and-theme-at-startup.md)). L4 is independent of LA (Decided by the owner, 2026-12-16, [LA](specs/LA.md), [ADR 0020](decisions/0020-startup-reactions-in-the-app-view-model.md)); L4 adds no reaction ([ADR 0025](decisions/0025-session-token-storage-and-logout.md)).
