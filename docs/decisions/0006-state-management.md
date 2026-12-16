# ADR 0006: State management: single source of truth, unidirectional flow, text field variant V2

Purpose: record how screen state is held and updated, and why a text field has its own synchronous `StateFlow`.
Status: Accepted
Date: 2026-12-14
Amended: 2026-12-15 (see "Amendments")

## Context
- Screens must have one source of truth and a predictable flow of data, with state that survives configuration changes and that previews and tests can build without a ViewModel.
- `TextFieldState` was considered and rejected by the project owner.
- In an earlier spike, a text field bound to a `uiState` produced by `combine` and `stateIn` once corrupted the typed text ("nnovel 2ovel 2") on the first typing, while the CPU of the emulator was saturated. About ten runs on a quiet emulator were clean. That is one corruption in about eleven runs, not a rate.
- The project owner decided how text fields work (variant V2) after reading the report. The decision has not been measured.

## Decision
Status: Decided.
- One single source of truth and unidirectional data flow. Parameters are held in one place (`ARCH-STATE-1`). `mutableStateOf` is allowed only for state that is 100 % UI (`ARCH-STATE-2`). The navigation state is 100 % UI state, so `mutableStateOf` with `rememberSaveable` stays in `AppNavigator` (`ARCH-STATE-15`).
- `TextFieldState` is rejected. No `rememberTextFieldState` and no `TextFieldState` anywhere. Text fields use `value` and `onValueChange` (`ARCH-STATE-3`).
- Text field, variant V2 (`ARCH-STATE-4`): the text lives in the ViewModel as its own public `StateFlow<String>`, updated synchronously (outside any coroutine), and always read directly by the Route for the field. A text field value is never private to the ViewModel and never a property of a `UiState`. The same `StateFlow` may also be an input of the `combine` that builds `uiState`, to derive data only (a filtered or searched list); that hop is accepted for derived data and never for the value shown in the field.
- In a ViewModel: one private `MutableStateFlow` per individually updated datum, updated with `flow.update { value }`, never `update { it.copy(...) }` (`ARCH-STATE-5`). One `uiState: StateFlow<XxxUiState>` built with `combine` (up to 5 flows) or the typed `combineMore` (6 to 8 flows), then `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialValue)` (`ARCH-STATE-6`).
- A `UiState` is an immutable data class or enum named `*UiState`, with `ImmutableList`, `ImmutableMap` or `ImmutableSet` for collections (`ARCH-STATE-7`). A one-shot message is a nullable field of the `uiState` plus `onMessageShown()` (`ARCH-STATE-8`).
- Route and Screen split, with a `@Preview` built from plain values (`ARCH-STATE-9`, `ARCH-STATE-13`). Formatting logic is outside composables (`ARCH-STATE-11`).
- Compose stability is strict: every composable parameter must be reported `stable` (`ARCH-STATE-12`).

Status: Measured (lot L1, pull request 4, 2026-12-16, emulator, indicative).
- The typing regression test passed on both variants (the direct field, and the field whose text also feeds the `combine` of `uiState`): 200 trials each at rest and under CPU load, zero failure, so each rate is under about 1.5 % at 95 % confidence. The method and the table are in [testing](../process/testing.md). Text fields may be used in other lots. Not verified on a physical phone or with a real software keyboard (lot L16).

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| `TextFieldState` / `rememberTextFieldState` | Rejected by the owner |
| Text as a property of `uiState`, produced by `combine` and `stateIn` | One corruption in about eleven runs under CPU saturation (spike). The asynchronous hop is what V2 removes from the field |
| Text private to the ViewModel, exposed only through `uiState` | Same asynchronous hop |
| Text never an input of the `combine` of `uiState`, even for derived data | Rejected by the owner on 2026-12-15: filtered data needs the text, and the extra hop is accepted for derived data only. The second variant of the typing test is the proof |
| `update { it.copy(...) }` on one `MutableStateFlow<UiState>` | Rejected by the owner: one flow per datum (`ARCH-STATE-5`) |
| `SharedFlow`, `Channel` or `LiveData` for one-shot messages | Rejected by the owner: a nullable `message` field in `uiState` (`ARCH-STATE-8`) |

## Consequences
- ViewModels are longer (one flow per datum) and a text field adds a public flow. In exchange, the state of a screen is a pure function of those flows.
- `ARCH-STATE-12` forces `ImmutableList` in `UiState` and composable parameters. A `kotlin.collections.List` is a violation.
- The strict stability check relies on a measured fact: the Compose compiler report writes no `unstable` prefix for `List<String>`, so the check requires the prefix `stable` on every parameter. ViewModel classes are reported `unstable`, which does not matter because a ViewModel is never a composable parameter.
- How a text value drives filtered or searched data (for example a debounced search) is specified in the lot that needs it (lot L7). The text may be an input of the `combine` of `uiState` for that purpose, never the source of the value shown in the field.
- ViewModel tests need `Dispatchers.setMain(UnconfinedTestDispatcher())` and `runTest(UnconfinedTestDispatcher())`. With the default dispatcher, a collector started in `backgroundScope` does not start until the test body suspends: four tests failed on this.
- The navigation state (`mutableStateOf` with `rememberSaveable`, in `AppNavigator`) is classed as 100 % UI state and respects `ARCH-STATE-2` (`ARCH-STATE-15`).

## Evidence summary
- Text field: one corruption in about eleven runs for the `uiState` binding (spike, emulator saturated by CPU load, indicative). In lot L1, the negative control that reads the field back from `uiState` failed on 3 of its first 3 trials under load (stopped there, not a rate), while V2 had 0 failures in 800 trials (emulator, indicative).
- A list screen with six sources needed `combineMore`, and it works with `stateIn`.
- A Konsist rule on `koinViewModel` placement failed on a violating sample (see [ADR 0013](0013-quality-gates.md)). The Route and Screen rules have not been exercised yet.
- Strong skipping does not make the stability rule redundant: an unstable class is compared with `===`, and a new equal instance triggers recomposition. A value class over `String` and an enum from a non-Compose module were inferred stable.

## Open points
- The typing regression test: passed in lot L1. Owner decision (2026-12-16): the pattern is assumed to keep working, so the test is not rerun in the lots that add a text field (L7, L11). The ViewModel tests of the pattern (the text is updated synchronously and does not change `uiState`) are the non-regression check. If a text field ever shows corrupted text, the test of lot L1 is rerun from the history of pull request 160 and this record is reopened.
- The pattern of a text value that derives filtered or searched data (debounce, source of the filtered list): lot L7.

## Amendments
### 2026-12-15, lot L1 (owner)
The owner decided to edit this record in place, not to supersede it, because the decision did not change: only two details that the record did not cover were added. This is an exception to the rule of the [README](README.md) that an accepted record is rewritten only for its status and for corrections of fact.
- `ARCH-STATE-4`: the text `StateFlow` is still read directly by the Route for the field, and the text is still never a property of a `UiState`. Added: it may also be an input of the `combine` of `uiState`, to derive data only. The earlier wording ("never combined into `uiState`") is replaced by this one. The second variant of the typing test of lot L1 is the proof of the added hop.
- `ARCH-STATE-2` and `ARCH-STATE-15`: the navigation state is 100 % UI state and stays a `mutableStateOf` with `rememberSaveable` in `AppNavigator`, tested on the JVM. The open point of the first text is closed.
- Evidence for the amendment: the decisions of the owner recorded in [the specification of lot L1](../specs/L1.md). Nothing new was measured.
