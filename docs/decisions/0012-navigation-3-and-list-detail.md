# ADR 0012: Navigation 3, four destinations, Material list-detail, 600 dp rule

Purpose: record the navigation library, the top-level destinations, the list-detail strategy and the width threshold of the adaptive layout.
Status: Accepted. Amended 2026-12-29 (the scaffold does not move the focus) and 2026-12-30 (the details are stacked)
Date: 2026-12-14

## Context
- The app needs one back stack per top-level destination, a list-detail layout on wide windows, and correct Back behaviour in a single pane and in two panes.
- The project owner wants two adaptive cases only: below 600 dp and from 600 dp, and a stable library set (experimental APIs are allowed, non-stable versions are not).
- The Material `ListDetailSceneStrategy` is an experimental API. A hand-made scene was built as an alternative.
- The project owner changed the adaptive grid strategy after the first measurements: a window-size-class rule was replaced by a container-width rule.

## Decision
Status: Decided; Measured on the navigation spike unless stated.
- Navigation 3 (stable 1.2.2) with one back stack per top-level destination, entry decorators per stack, and `@Serializable` keys implementing `NavKey` (`ARCH-NAV-1`, `ARCH-NAV-4`).
- Four destinations: My VN list, Search, Explore, Settings, shown by `NavigationSuiteScaffold`. My VN list is the start destination (`ARCH-NAV-2`). The default bottom bar up to 599 dp and a rail of 80 dp from 600 dp are kept (`ARCH-NAV-8`).
- `AppNavigator` owns the state. Back pops the current stack, then goes to the start destination, then returns `false` so that the Activity finishes (`ARCH-NAV-3`).
- List-detail uses the Material `ListDetailSceneStrategy` with `BackNavigationBehavior.PopLatest`, plus `BackHandler(enabled = atBase) { finish() }` declared after `NavDisplay` (`ARCH-NAV-6`).
- Two panes start at 600 dp, with `calculatePaneScaffoldDirectiveWithTwoPanesOnMediumWidth` (`ARCH-NAV-7`).
- The scaffold does not move the focus by itself: `shouldAutoFocusCurrentDestination` is `false` (`ARCH-NAV-14`, bug reported by the owner on 2026-12-29). With the default, the filter field of My VN list took the focus after a rotation, and the keyboard opened.
- Grids size their columns from the container width (`GridCells.Adaptive`), never from the window size class (`ARCH-NAV-9`).
- The details are stacked: a tap on a VN card, or on a relation inside a detail, pushes a new detail, and Back returns to the previous one (`ARCH-NAV-5`). Amended by the owner on 2026-12-30, in the review of the pull request 228. Before: with two panes, a card replaced the detail on top. The sample detail of lot L1 already stacked, and the evidence below was measured on such a stack. The cost is accepted: with two panes, the placeholder comes back after one Back per page opened.
- Every screen is edge-to-edge. The manifest sets `enableOnBackInvokedCallback="true"` and `resizeableActivity="true"` (`ARCH-NAV-10`).
- A feature exposes its entries as an extension function of `EntryProviderScope<NavKey>` taking callbacks. `:app` aggregates the entries (`ARCH-NAV-11`).

Status: Recommended.
- The hand-made scene (stable, 103 lines, same 600 dp threshold and pairing rule) is the fallback if the Material strategy causes problems in development.

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| Default Material threshold (840 dp for two panes) | The owner wants two panes from 600 dp |
| `PopUntilScaffoldValueChange` (default back behaviour) | In two panes `[List]` and `[List, Detail]` share a scaffold value, so Back never pops the detail |
| A hand-made scene as the primary choice | Kept as the fallback. Its Back behaviour was only read in code, not run |
| A window-size-class rule for grid columns | Ignores the width of the pane: three 104 dp columns in a 360 dp list pane |
| One shared list of entry decorators for all stacks | A hidden tab's ViewModels are cleared |
| Three or more adaptive cases | The owner wants two |

## Consequences
- The Material strategy needs `ExperimentalMaterial3AdaptiveApi`: allowed, because only non-stable versions are forbidden.
- At the base state (`[List]` plus placeholder) `PopLatest` absorbs the third Back press before it reaches `onBack`, so the explicit `BackHandler` is mandatory.
- `enableOnBackInvokedCallback="false"` needed one extra Back press in every sequence, so the flag stays `true`.
- The soft keyboard on the list filter field swallowed the first Back or tap in the measurements, so no auto-focus at launch.
- At a 600 dp window the rail leaves 520 dp for the content, shared by two panes. Cards must display well in a list pane of about 360 dp or less (`ARCH-NAV-8`).
- Text screens cap their content width (`ARCH-NAV-12`). Process-death restoration relies on `@Serializable` keys, with no R8 keep rule (`ARCH-NAV-13`).

## Evidence summary
Emulator API 36 (indicative), width simulated with `wm size` and `wm density 160`.
- Default Material directive: two panes at 840 dp (839 dp single pane). Medium-width directive: two panes at 600 dp.
- Back sequence at 900 dp with `PopLatest` and the handler: `[List, v1, v11]`, Back goes to v1, Back goes to the placeholder, Back leaves the app.
- Two detail keys with different ids gave two ViewModel instances. A rotation kept the instance. Popping cleared it. Switching tabs cleared nothing with per-stack decorators.
- After a process kill the back stack was restored on API 26 and API 36, with an R8 build with attribute keep rules only.
- Rotation, resizing across the threshold with a detail open and an R8 build with empty keep rules passed. The navigator logic passed five JVM tests.
- Grid: in a 360 dp list pane `GridCells.Adaptive` gave one column of 336 dp; a window-class rule gave three columns of 104 dp with cut titles.
- Text width: a 640 dp cap with 16 dp padding gave a 608 dp content width at a 1280 dp window (about 70 characters per line at 16 sp).
- The 600 dp rule with a hand-made scene was measured. The container-width grid rule was measured. The final grid strategy and the pane widths at 600 dp were not.

## Open points
- Pane widths at 600 dp (520 dp shared between two panes): measure before fixing the card design. If the detail pane is too narrow, the threshold is reopened during development: lots L1 and L7.
- Real back gesture and predictive back animation, foldable postures, API 26 with the Material scene, and `enableOnBackInvokedCallback="false"` with the handler: lot L1.
- `ARCH-STATE-15` is decided (owner, 2026-12-15): the navigation state is 100 % UI state, so `mutableStateOf` with `rememberSaveable` stays in `AppNavigator` ([ADR 0006](0006-state-management.md), amendments).
