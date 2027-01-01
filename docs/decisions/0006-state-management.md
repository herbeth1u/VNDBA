# ADR 0006: State management: single source of truth, unidirectional flow, text field variant V2

Purpose: record how screen state is held and updated, and why a text field has its own synchronous `StateFlow`.
Status: Accepted
Date: 2026-12-14
Amended: 2026-12-15 (see "Amendments"), and by [ADR 0026](0026-text-field-state-in-the-view-model.md) on 2026-12-22: `TextFieldState` is now the only way to hold the state of a text field (`ARCH-STATE-3`, `ARCH-STATE-4`), and by [ADR 0031](0031-preferences-image-levels-and-theme-at-startup.md) on 2026-12-25: `ARCH-STATE-8` covers every use of `Channel`, `LiveData` and `SharedFlow`. Amended by the owner on 2026-12-29 (review of the pull request 220): `@Immutable` across modules (`ARCH-STATE-12`), and the `key` and `contentType` of a lazy list (`ARCH-STATE-23`). Amended by the owner on 2027-01-01 (lot L9): `@Immutable` on a sealed interface of stable classes (`ARCH-STATE-12`)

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
- Compose stability is strict: every composable parameter must be reported `stable` (`ARCH-STATE-12`). `@Immutable` is allowed on a class of another module that breaks the stability only because it is in a separate module: the compiler infers such a class at runtime only (owner, 2026-12-29). It is also allowed on a sealed interface when each of its nested classes is immutable and is reported `stable` without the annotation: the compiler never infers the stability of an interface (owner, 2027-01-01). Every lazy list considers `key` and `contentType` (`ARCH-STATE-23`).

Status: Measured (lot L1, pull request 4, 2026-12-16, emulator, indicative).
- The typing regression test passed on both variants (the direct field, and the field whose text also feeds the `combine` of `uiState`): 200 trials each at rest and under CPU load, zero failure, so each rate is under about 1.5 % at 95 % confidence. The method and the table are in [the section below](#typing-regression-test-lot-l1). Text fields may be used in other lots. Not verified on a physical phone or with a real software keyboard (lot L16).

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

## Typing regression test (lot L1)
Acceptance criterion of lot L1 (`ARCH-STATE-4`): fast typing through `adb`, at least 200 trials at rest and 200 under CPU load, each with zero mismatch, on both the direct field and the variant whose text also feeds the `combine` of `uiState`. It had to pass before text fields were used in other lots. It passed (lot L1, pull request 4, 2026-12-16).

### Method, and what is not in the repository
The measurement used a debug-only fixture Activity and a script that ran on the device. The owner decided, once the results were confirmed, not to keep either in the repository: they were removed in the last commits of pull request 160. They remain in the history of that pull request, in the commit `test(app): add the debug typing fixture and the adb typing regression script`, if the test ever has to be rerun. The method, so that a rerun is comparable:
- Everything is pinned to the emulator (`-s emulator-5554`), and nothing else heavy runs meanwhile.
- The fixture hosts a variant in an Activity of the debug build, launched with `adb shell am start`: `direct` (the real Search screen), `combined` (the same field, whose text also feeds the `combine` of a `uiState` on another dispatcher), and `bound` (a negative control: the field shows the text that came back through `uiState`, the pattern that `ARCH-STATE-4` rejects).
- `load` is one busy loop per CPU core, started on the device for the whole run.
- Each trial clears the field, types a string of letters, digits and spaces in two bursts of `input text`, waits 0.5 s, and reads the text back with `uiautomator dump`. A mismatch is read again after 2 s: it is a failure only if it persists; a mismatch that settled is counted as `late` and reported.
- A run ends with the counts of trials, passes, failures, late reads and unreadable dumps.

### Result
Emulator, indicative: Pixel 10 Pro AVD, API 36, x86_64, 4 cores, software GPU, debug build, `emulator-5554`; nothing else heavy ran. Load is 4 busy loops (one per core). A trial is one clear, two bursts and one read-back; every run is 200 trials after a cold launch of the fixture Activity (no separate warm-up, the fields are typed into at once).

| Variant | Mode | Trials | Failures | Late | Unreadable | Duration |
|---|---|---|---|---|---|---|
| `direct` | rest | 200 | 0 | 0 | 0 | 14 min 41 s |
| `combined` | rest | 200 | 0 | 0 | 0 | 14 min 36 s |
| `direct` | load | 200 | 0 | 0 | 0 | 22 min 24 s |
| `combined` | load | 200 | 0 | 0 | 0 | 23 min 13 s |

Zero failures in 200 trials bounds each failure rate under about 1.5 % at 95 % confidence (rule of three). The negative control `bound` failed on its first 3 of 3 trials under load (for example `steins gate` read back as `tensges`) and was stopped there; this is not a rate, but it shows that the harness can see corruption. A run before these was lost when the emulator stopped after 40 trials (no failure); it is not counted. This is not a proof for a physical phone, a hardware keyboard or a real IME: `input text` injects key events, it does not go through a software keyboard.

### Pitfalls (measured, 2026-12-16)
- Stopping the `adb` client does not stop a script that runs on the device, nor its busy loops. Stop them on the device (with a `pkill -f` pattern written so that it does not match its own command line, for example `'name-of-scrip[t]'`) and check that the CPU is idle.
- A freshly booted software-GPU emulator can show a "System UI isn't responding" dialog that hides the field: the field is then missing from the dump. Dismiss it (Wait), then rerun.
- An emulator that stops mid-run (the host went to sleep) loses the run: start again from trial 1.

## Open points
- The typing regression test: passed in lot L1. Owner decision (2026-12-16): the pattern is assumed to keep working, so the test is not rerun in the lots that add a text field (L7, L11). The ViewModel tests of the pattern (the text is updated synchronously and does not change `uiState`) are the non-regression check. If a text field ever shows corrupted text, the test of lot L1 is rerun from the history of pull request 160 and this record is reopened.

## Amendments
### 2026-12-15, lot L1 (owner)
The owner decided to edit this record in place, not to supersede it, because the decision did not change: only two details that the record did not cover were added. This is an exception to the rule of the [README](README.md) that an accepted record is rewritten only for its status and for corrections of fact.
- `ARCH-STATE-4`: the text `StateFlow` is still read directly by the Route for the field, and the text is still never a property of a `UiState`. Added: it may also be an input of the `combine` of `uiState`, to derive data only. The earlier wording ("never combined into `uiState`") is replaced by this one. The second variant of the typing test of lot L1 is the proof of the added hop.
- `ARCH-STATE-2` and `ARCH-STATE-15`: the navigation state is 100 % UI state and stays a `mutableStateOf` with `rememberSaveable` in `AppNavigator`, tested on the JVM. The open point of the first text is closed.
- Evidence for the amendment: the decisions of the owner recorded in [the specification of lot L1](../specs/L1.md). Nothing new was measured.
