# Navigation and adaptive layout

Purpose: define the Navigation 3 setup, the list-detail behaviour, the adaptive thresholds, and the measured traps.
Status: draft for 5.0.0, last reviewed 2026-12-29

## Rules
| ID | Rule | Status |
|---|---|---|
| ARCH-NAV-1 | Navigation 3 (stable 1.2.2) is used with one back stack per top-level destination, decorators per stack, and `@Serializable` keys implementing `NavKey`. A value class used inside a key is `@Serializable` too. | Decided |
| ARCH-NAV-2 | The four destinations are My VN list, Search, Explore, Settings, shown by `NavigationSuiteScaffold`. My VN list is the start destination. | Decided |
| ARCH-NAV-3 | `AppNavigator` owns the navigation state. Back pops the current stack, then goes to the start destination, then returns `false` so that the Activity finishes. Exception: the page of a link from outside (`ARCH-NAV-15`). | Measured |
| ARCH-NAV-4 | Each top-level stack has its own list of entry decorators (saveable state holder and ViewModel store). With one shared list, a hidden tab's ViewModels are cleared. | Measured |
| ARCH-NAV-5 | The details are stacked: a tap on a VN card, or on a relation inside a detail, pushes a new detail, with one pane and with two. Back returns to the previous one. A detail that is already on top is not pushed again. | Decided (owner, 2026-12-30, review of the pull request 228; before: a card replaced the detail on top) |
| ARCH-NAV-6 | List-detail uses the Material `ListDetailSceneStrategy` with `BackNavigationBehavior.PopLatest`, plus a `BackHandler(enabled = atBase) { finish() }` declared after `NavDisplay`, where `atBase` means the start destination with a stack of one entry. Exception: the page of a link from outside has its own handler (`ARCH-NAV-15`). | Decided |
| ARCH-NAV-7 | Two panes start at 600 dp, through the directive "two panes on medium width" (`calculatePaneScaffoldDirectiveWithTwoPanesOnMediumWidth`). | Decided |
| ARCH-NAV-8 | Adaptive layout has two cases only: below 600 dp and from 600 dp. Cards must display well in the list pane of a list-detail layout from 600 dp. | Decided |
| ARCH-NAV-9 | Grids size their columns from the container width (`GridCells.Adaptive`), never from the window size class, because a window-class rule ignores the pane width. | Measured |
| ARCH-NAV-10 | Every screen is edge-to-edge and handles the insets itself. The manifest sets `enableOnBackInvokedCallback="true"` and `resizeableActivity="true"`. | Decided; Measured |
| ARCH-NAV-11 | A feature exposes its navigation entries as an extension function of `EntryProviderScope<NavKey>` that takes navigation callbacks. `:app` aggregates the entries and implements the callbacks with the navigator. | Decided |
| ARCH-NAV-12 | Text screens cap their content width and centre it. | Measured |
| ARCH-NAV-13 | Process-death restoration relies on `@Serializable` keys and the saved back stack, with no R8 keep rule. `@Serializable` is the `kotlinx.serialization` annotation: `NavKey` is only a marker, and `rememberNavBackStack` saves the keys with their generated serializers (official guide "Save and manage navigation state"). So `:app` and the `:feature` modules may depend on `kotlinx.serialization` for their keys; the Konsist guard `dtoStaysInTheRemotePackage` exempts a file that declares a `NavKey` from the import and annotation check, and keeps forbidding a DTO there (lot L2, errata E12). | Measured |
| ARCH-NAV-14 | The list-detail scaffold never moves the focus: its directive has `shouldAutoFocusCurrentDestination = false`. | Measured (bug reported by the owner, 2026-12-29) |
| ARCH-NAV-15 | A link to a page of VNDB that the app has opens it in the app, from a description and from outside. `deepLinkKey` of `:app` is the only function that knows these addresses. The intent filter claims only the addresses that the app can open, so nothing before API 31. A lot that opens an address adds its case and its path in the filter, with their tests, and updates [the addresses of VNDB](../product/vndb-links.md). On the page of a link from outside, Back returns to the app that held the link, and the button of the top bar goes up to My VN list ([ADR 0039](../decisions/0039-formatted-descriptions-and-vndb-links.md)). | Decided (owner, 2026-12-31) |

## Setup
- Libraries (all stable): Navigation 3 1.2.2, `lifecycle-viewmodel-navigation3` 2.11.1, `material3-adaptive-navigation-suite` 1.5.0, `adaptive` 1.3.0, `adaptive-navigation3` 1.3.0, `androidx.window` 1.5.1, `savedstate-compose` 1.5.0. See [dependencies](dependencies.md).
- Opt-in: `ExperimentalMaterial3AdaptiveApi` is required for `ListDetailSceneStrategy` and is allowed. Only non-stable library versions are forbidden, not experimental APIs.
- `NavigationState` holds the start destination, the current top-level destination, and one back stack per top-level destination. The stacks in use are the start stack and, when different, the current one. The start stack is always part of the displayed entries so that back exits through the start destination.
- `AppNavigator.navigate(route)` switches destination when the route is a top-level one, otherwise pushes on the current stack. `goBack()` follows `ARCH-NAV-3`. Back stacks are plain mutable lists, so the navigator is testable on the JVM (five tests passed in the spike).
- The navigation state is 100 % UI state (`ARCH-STATE-15`): it is a `mutableStateOf` saved with `rememberSaveable`, kept in `AppNavigator`, and tested on the JVM.
- A feature entry looks like: `entry<VnListKey>(metadata = ListDetailSceneStrategy.listPane(detailPlaceholder = ...)) { VnListRoute(onOpenDetail = onOpenDetail) }` and `entry<VnDetailsKey>(metadata = ListDetailSceneStrategy.detailPane()) { key -> VnDetailsRoute(key, onBack) }`.

## ViewModel lifetime
Measured on the spike (emulator, indicative):
- Two detail keys with different ids give two ViewModel instances. A rotation keeps the instance. Popping the entry clears it. Switching tabs clears nothing (per-stack decorators, `ARCH-NAV-4`).
- After a process kill, the back stack is restored (API 26 and API 36), a new ViewModel is created, and a value stored in `SavedStateHandle` comes back. This held for an R8 build with no keep rules other than attributes.
- Navigation 3 does not put the key's fields in the `SavedStateHandle`. The key is passed to the ViewModel with `parametersOf`. See [state and ViewModels](state-and-viewmodels.md).

## List-detail with the Material strategy
Measured (emulator API 36, indicative, width simulated with `wm size` and `wm density 160`):
- By default, two panes start at 840 dp (839 dp single pane, 840 dp list plus placeholder). With the medium-width directive, two panes start at 600 dp. Below 600 dp, a single pane.
- A placeholder is shown in the detail pane when nothing is selected. A detail opened from the Search tab is shown alone at full width and never paired with the list of another tab.
- Rotation, resizing across the threshold with a detail open, process death and an R8 build with empty keep rules all passed.
- The Material strategy is an experimental API. A stable hand-made scene of 103 lines (600 dp threshold, same pairing rule) was built and is kept as the fallback if the Material strategy causes problems in development. Status of the fallback: Measured to work in the navigation spike; its Back behaviour was only read in code, not re-run.

### The back traps and their workaround
| Trap | Measured behaviour | Rule |
|---|---|---|
| Default `backNavigationBehavior` (`PopUntilScaffoldValueChange`) | In two panes, `[List]` and `[List, Detail]` have the same scaffold value, so Back never pops the detail: the first press shows no change, the second leaves the app. | Use `PopLatest` (`ARCH-NAV-6`). |
| `PopLatest` at the base | At the base state (`[List]` plus placeholder) the third Back press is absorbed. The press does not reach `NavDisplay`'s `onBack`, so code written in `onBack` never runs there. | Add `BackHandler(enabled = atBase) { finish() }` after `NavDisplay`. |
| `enableOnBackInvokedCallback="false"` | Every Back sequence needed one extra press. | Keep the flag `true` (`ARCH-NAV-10`). |
| Soft keyboard on the list filter field | It swallowed the first Back or tap in the measurements. | No auto-focus at launch (see [UI principles](../product/ui-principles.md)). |
| Default `shouldAutoFocusCurrentDestination` (`true`, adaptive 1.3.0) | When it appears, the scaffold gives the focus to the current pane, so to its first text field: after a rotation of My VN list, the filter field had the focus and the keyboard opened. | Turn it off (`ARCH-NAV-14`) with the full constructor of `PaneScaffoldDirective`: its `copy` has no such parameter and turns it on again. |

Back sequence that works with `PopLatest` and the handler (900 dp): `[List, v1, v11]`, Back goes to v1, Back goes to the placeholder, Back leaves the app.
Not tested: a real back gesture and its predictive animation, API 26 with the Material scene, `finish()` compared with `moveTaskToBack`.

## Adaptive layout
- `NavigationSuiteScaffold` shows a bottom bar up to 599 dp and a rail of 80 dp from 600 dp (`ARCH-NAV-8`). The width alone decides, so `AppShell` passes `layoutType` explicitly (`navigationSuiteLayoutFor`, tested on the JVM). The library default (`calculateFromAdaptiveInfo`, material3-adaptive-navigation-suite 1.5.0) also switches to a bottom bar when the height class is compact (below 480 dp, a phone in landscape), so a 915 by 412 dp window got a bottom bar. This was missed in lot L1 pull request 3 until the owner saw it on a physical phone: every emulator run used a height of 1500 dp. Always check a width of 600 dp or more with a compact height (for example `wm size 915x412`, `wm density 160`).
- At a 600 dp window the rail leaves 520 dp for the content.
- `GridCells.Adaptive` measures its container, so inside a 360 dp list pane it gives one column of 336 dp. A window-size-class rule put three columns of 104 dp in the same pane (titles cut, chips wrapping) and is rejected (`ARCH-NAV-9`).
- Text screens: with a 640 dp cap and 16 dp padding, a 1280 dp window kept a 608 dp content width (about 70 characters per line at 16 sp). `widthIn(max = 640.dp)` includes the padding, so the readable column is the cap minus 32 dp.
- Cards were only seen at widths from 104 dp to 622 dp; 336 dp and 496 dp as single columns.

## Process death and testing notes
- `adb shell am kill` did not kill the process on the API 26 image. Use `kill -9` after Home on a rooted emulator.
- Emulate widths with `wm size` and `wm density 160` so that 1 px equals 1 dp. Read UI state with `uiautomator dump` a few seconds after an action. Disable the soft keyboards for Back tests.
- Do not run Gradle and the emulator at full load together when taking UI evidence.

## Open points
| Open point | Where |
|---|---|
| Pane widths of the list-detail layout were measured in lot L1 (emulator, indicative, `wm density 160`): at 600 dp the rail is 80 dp, the list pane 248 dp, the gap 24 dp and the detail pane 248 dp; at 700 dp 298 and 298 dp; at 840 dp 360 and 376 dp. The owner judged the 248 dp detail pane fine on a physical phone (2026-12-15). Lot L7 draws a compact card in a list narrower than 310 dp (ADR 0033). | Lots L1 (measured) and L7 |
| How does a hardware keyboard reach a detail that opens beside the list, and move between the list and the panel of the filters? Since `ARCH-NAV-14`, the focus stays in the list when a detail opens. | Lot L16 |
| Real gesture and predictive back animation, foldable postures, API 26 with the Material scene, the case `enableOnBackInvokedCallback="false"` with the handler: not verified in lot L1 (emulator API 36 only, three-button Back key). The Back key sequence at 900 dp, the rotation and the process death (`am kill`, API 36) were checked. | Lot L16 |
