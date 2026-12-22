# ADR 0026: The state of a text field is a `TextFieldState`, owned by the ViewModel in its own `StateFlow`

Purpose: record why a text field uses `TextFieldState` instead of a `String` with a callback, and what this changes for the ViewModel, the tests and a secret text.
Status: Accepted
Date: 2026-12-22

## Context
- [ADR 0006](0006-state-management.md) rejected `TextFieldState` (`ARCH-STATE-3`) and kept the text of a field in a public `StateFlow<String>`, updated by a callback and read directly by the Route (`ARCH-STATE-4`).
- Compose 1.13 deprecates `VisualTransformation` and `PasswordVisualTransformation`. Their replacements (`OutputTransformation`, `SecureTextField`, `OutlinedSecureTextField`) exist only for the fields built on `TextFieldState`. The token field of lot L4 needs a mask, so the old rule forced a suppressed deprecation.
- The owner asked for the change in the review of the pull request 185, on the condition that the behaviour is tested first.

## Decision
Status: Decided by the project owner on 2026-12-22: the first two points. The others are what the first two imply in the code, and the owner validates them by merging the pull request 185.
- `TextFieldState` is the only acceptable way to hold the state of a text field (`ARCH-STATE-3`). A field is called with the named argument `state`. The overloads with `value` and `onValueChange`, and `TextFieldValue`, are rejected.
- The flow keeps its role (`ARCH-STATE-4`): the ViewModel exposes the state in its own public flow, `val query: StateFlow<TextFieldState>`, the Route reads it directly, and it is never a property of a `UiState`. There is no `onQueryChange`: the field edits the state itself.
- `rememberTextFieldState` stays rejected: the ViewModel owns the state, and that function saves the text in the saved instance state.
- Data derived from the text comes from `snapshotFlow { query.value.text.toString() }`, which may be an input of the `combine` of `uiState`. A reaction to an edit (for example clearing an error) collects the same kind of flow in the ViewModel.
- A `TextFieldState` is edited on the main thread only.
- The app allows password managers on the token field (decided by the project owner on 2026-12-23): nothing blocks autofill. The mask below does not affect them, because Compose gives autofill `inputText` and `fillableData`, not `editableText` (read in the source of Compose 1.13.1).
- A field that holds a secret has four more rules (`SEC-2`), because a `TextFieldState` keeps and shows more than a `String` did:
  1. Its `toString()` holds the text, so it is never logged.
  2. After `clearText()`, `undoState.clearHistory()` is called, or an undo brings the text back.
  3. The mask is `TextObfuscationMode.Hidden`, because the default can show the last character typed.
  4. While the text is masked, the semantics property `editableText` is replaced by the mask, because a secure field gives its clear text to the accessibility services.

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| Keep `StateFlow<String>` and suppress the deprecation | Rejected by the owner in the review |
| `TextFieldState` for the token field only | It contradicts "the only acceptable way": the search field of lot L1 moves in the same pull request |
| `rememberTextFieldState` in the Route | The ViewModel would no longer own the text, and the token would be written in the saved instance state (`SEC-2`) |

## Consequences
- This record amends ADR 0006: `ARCH-STATE-3` is reversed and `ARCH-STATE-4` changes the type of its flow. The rest of ADR 0006 stands, and its reason too: the field never waits for an asynchronous hop to show its text.
- The flow of a field never emits a second value, because the `TextFieldState` in it is what changes. A `combine` on the flow itself sees no edit: it needs `snapshotFlow`.
- The ViewModel can no longer refuse an edit. A field that must not change during an operation is disabled, and the ViewModel reads the text once, when the operation starts.
- A JVM test edits the state with `setTextAndPlaceCursorAtEnd`, then calls `Snapshot.sendApplyNotifications()`: without a UI nothing else sends the notification that `snapshotFlow` waits for.
- The architecture test 6 is inverted: it rejects a text field without `state =`, `rememberTextFieldState` and `TextFieldValue`, with a faulty sample for each (`QUAL-7`).

## Evidence summary
Emulator, indicative: Pixel 10 Pro AVD, API 36, debug build, `emulator-5554`. The fixture and the script are those of [ADR 0006](0006-state-management.md#typing-regression-test-lot-l1), adapted to `TextFieldState`; they are not in the repository either.

Typing regression test (2026-12-22), two bursts of `input text` per trial, then the text is read back. "Load" is one busy loop per core (4). `direct` and `combined` are fixture fields; `login` is the real Login screen, with the text shown.

| Variant | Mode | Trials | Failures | Late | Unreadable | Duration |
|---|---|---|---|---|---|---|
| `direct` | rest | 60 | 0 | 0 | 0 | 4 min 38 s |
| `combined` | rest | 60 | 0 | 0 | 0 | 4 min 43 s |
| `login` | rest | 60 | 0 | 0 | 0 | 4 min 30 s |
| `direct` | load | 60 | 0 | 0 | 0 | 8 min 26 s |
| `combined` | load | 60 | 0 | 0 | 0 | 8 min 6 s |
| `login` | load | 60 | 0 | 0 | 0 | 7 min 1 s |

Limits of this run: 60 trials per series, not the 200 that lot L1 required (ADR 0006), because a trial under load takes about 8 s. No failure in 60 trials bounds the failure rate of a series at about 5 % (95 % confidence). The negative control of lot L1 (`bound`) was not run again. The project owner accepted this size on 2026-12-23, given the low risk of the change.

On the real Login screen, in the same fixture (2026-12-22):
- The text is masked, the eye icon shows it and hides it, and the text survives a rotation.
- The Done key logs in. A made-up token shows the failure and keeps the text; the next edit clears the failure.
- After a login with the test account the field is empty, and Ctrl+Z does not bring the token back. Ctrl+Z on another text typed afterwards does undo it, so the check can fail.
- Without the replacement of `editableText`, `uiautomator dump` read the clear text of the masked field. With it, the dump holds the mask only.

Not verified: a physical phone, a real software keyboard (`input text` injects key events), API 26, a screen reader.

## Open points
- A physical phone, a real software keyboard and a screen reader on a masked field: lot L16.
- Filling and saving the token with a real password manager is not observed yet. The ViewModel clears the text after a login, before the screen closes, so the offer to save may not appear. To check at the latest in lot L16.
- The pattern of a text that derives filtered or searched data (debounce, source of the filtered list): lot L7.
