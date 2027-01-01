---
name: new-screen
description: Use when adding a screen or a destination to VNDBA (Route, Screen, ViewModel, UiState, preview, navigation entry), or when adding a text field, a list, a pull-to-refresh or a card to a screen. Do not use for a new Gradle module (use new-module).
---

# New screen

Read first: `AGENTS.md`, `docs/architecture/state-and-viewmodels.md`, `docs/architecture/navigation-and-adaptive.md`, `docs/product/ui-principles.md`, and the entry of the screen in `docs/product/navigation-and-screens.md`. The screenshots of the previous UI are in `docs/product/ui-reference/README.md`: inspiration only, the specification of the lot wins.
Check that the lot that owns the screen is specified (`docs/process/lots.md`). If a question of that lot is open, stop.

## Files to create in the feature module
- `XRoute`, `XScreen`, `XViewModel`, `XUiState` (and `XMessageUiState` if the screen shows one-shot messages).
- The navigation key and the entries extension of `EntryProviderScope` (`ARCH-NAV-11`). The feature receives navigation callbacks and does not know other features (`ARCH-MOD-8`).
- The feature Koin module with `viewModelOf` (`ARCH-MOD-9`).
- Previews and tests. A test gets the ViewModel from the Koin module of the feature, over shared fakes and mocks (`TEST-12`, `TEST-13`): section "Koin tests" of `docs/process/testing.md`.

## Route and Screen
- Split the screen in a `Route` and a `Screen` (`ARCH-STATE-9`).
- The `Route` gets the ViewModel from Koin, collects the state and passes state and callbacks down. A navigation key is passed with `parametersOf` (`ARCH-STATE-10`, `ARCH-STATE-14`).
- The `Screen` has no ViewModel parameter, a `Scaffold`, and no Koin import. A ViewModel is never a composable parameter (`ARCH-STATE-10`).
- No formatting of numbers, dates, plurals or strings, and no filtering, sorting or mapping of data, in composables: the ViewModel prepares one value per variant (`ARCH-STATE-11`, `UI-8`). The labels, lengths, votes, dates, platforms and languages of VNDB are formatted by `:domain:vnformatting`, called from the ViewModel or a function that it calls.
- No type of `:data` or `:support` in a composable, a `*UiState` or a `*Ui` class: declare a UI enum, and convert it in a `XPresentation.kt` file without a composable (`ARCH-STATE-24`).
- Every text is in the `strings.xml` of the module, units and separators included (`UI-14`).

## State
- One source of truth and a unidirectional flow (`ARCH-STATE-1`). `mutableStateOf` only for 100 % UI state (`ARCH-STATE-2`).
- ViewModel: one private `MutableStateFlow` per datum, `update { value }`, one `uiState` through `combine` and `stateIn` (`ARCH-STATE-5`, `ARCH-STATE-6`). Complex formatting goes in an intermediate flow, and a `UiState` is never completed with `copy` (`ARCH-STATE-21`, `ARCH-STATE-22`).
- Every source goes through `readReporting(errorReporter, retries)`, or `orDefaultReporting` when the screen can do without it. Without a content, a failure is an error screen; with one, a banner above the content, which stays. Both have "Retry", and `Loading` never outlives a failure (`ARCH-STATE-25`, `UI-15`). Test each source with `BreakableSource` and preview the two states.
- `UiState` is immutable, with `ImmutableList` and not `List`, and every composable parameter is stable (`ARCH-STATE-7`, `ARCH-STATE-12`). An immutable class of another module that is not `stable` only for that reason gets `@Immutable`, and so does a sealed interface whose nested classes are all immutable and `stable` without it.
- A one-shot message is a field of `uiState` with `onMessageShown()`. No `Channel` and no `LiveData`, for any use, and no `SharedFlow` that the owner has not validated (`ARCH-STATE-8`).
- Text field: a `TextFieldState` owned by the ViewModel, in its own `StateFlow` read directly by the Route, never a property of a `UiState` (`ARCH-STATE-3`, `ARCH-STATE-4`). It is the only state of the field: no `value` with `onValueChange`, no `TextFieldValue`, no `rememberTextFieldState`. Data derived from the text comes from `snapshotFlow`, which may feed the `combine` of `uiState`. A field that holds a secret has more rules: `docs/decisions/0026-text-field-state-in-the-view-model.md`.

## Preview
- Every Screen has a `@Preview` built from final `UiState` values, without a formatting function (`ARCH-STATE-13`). Preview the states the screen has, including its loading state (`UI-9`), and both cases of the adaptive rule.

## Cache, refresh and offline
- A screen backed by a cache has a pull-to-refresh that forces the refresh of its own data (`UI-6`, `API-CLI-10`).
- Offline, the screen shows its cached copy, or an offline state if it has none (`API-CLI-11`). Every screen has a presentable loading state (`UI-9`).
- Edits are online only and disabled offline and in read-only mode (`PROD-3`, `API-EDIT-2`).

## UI rules
- Edge-to-edge, with the insets handled by the screen and both system bars transparent (`ARCH-NAV-10`, `UI-1`).
- A screen with a text field stays above the keyboard with the modifiers of `UI-11`, in the order of that rule. It never corrects the insets itself: `AppShell` does it.
- A colour is a token of the theme, read with `MaterialTheme.colorScheme` or `VndbaTheme.colors`, never a literal or a primitive (`UI-12`). A missing role is a new token of `:domain:designsystem`.
- An element that floats over content that scrolls or over an image uses the shared glass, and a bar or a panel never does (`UI-13`).
- Adaptive: two cases only, below 600 dp and from 600 dp (`UI-2`, `ARCH-NAV-8`). Cards must read well in a list pane. Grids size columns from the container (`ARCH-NAV-9`). Text screens cap and centre their width (`UI-7`).
- Long lists have the fast scroller of `:core:ui` (`UI-5`). Every lazy list considers `key` and `contentType` (`ARCH-STATE-23`).

## Checks to run
Once the commands are documented in `docs/process/testing.md`: the ViewModel tests with `UnconfinedTestDispatcher` (`docs/process/testing.md`), the Konsist rules, the Compose stability task, Spotless and Detekt, then all tests.
Verify layout and insets by screenshot on the emulator, not only by the layout dump.

## Stop and ask the owner if
- The screen is not specified or the lot has an open question.
- A rule would be broken (a ViewModel parameter, a text in `uiState`, a `List` in a `UiState`).
- You need a library, a new module, or a shared component that is not in the design system.
