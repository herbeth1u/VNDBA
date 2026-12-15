# ADR 0019: A one-shot message carries a `UiText`, and one helper shows it

Purpose: record how the text of a one-shot message travels from a ViewModel to the snackbar without breaking `ARCH-STATE-11`, and which helper shows it.
Status: Proposed
Date: 2026-12-15

## Context
- `ARCH-STATE-8` says a one-shot message is a nullable field `message: XxxMessageUiState?` of the `uiState`, with `onMessageShown()` setting it to null. It does not say how the text is held.
- `ARCH-STATE-11` forbids formatting logic in composables (numbers, dates, plurals, strings assembly). `UI-8` repeats it and requires Android plural resources for plurals.
- A ViewModel has no `Context`, so it cannot resolve a string resource. A ViewModel test must be able to assert which message was produced.
- The L1 specification left this to pull request 2 ([L1](../specs/L1.md), open point "How a message text is carried") and asks for the answer in the owner document, [state and ViewModels](../architecture/state-and-viewmodels.md).
- Before this record, the document showed a `LaunchedEffect` that each screen would write for itself.

## Decision
Status: Recommended (written by the agent of pull request 2; the owner accepts or changes it at review).
- `:domain:designsystem` holds `UiText`: a sealed interface with `Plain(value)`, `Resource(@StringRes id, args)` and `Plural(@PluralsRes id, quantity, args)`. Arguments are strings that the ViewModel or a use case already formatted (`UI-8`). `UiText.asString()` only looks the resource up.
- A screen declares its own `XxxMessageUiState` (`ARCH-STATE-8`), typically a sealed interface with one object or data class per message, and it implements `MessageUiState`, whose single member is `val text: UiText`. A ViewModel test asserts the kind of message, not a resource id.
- One helper, `MessageEffect(message, snackbarHostState, onMessageShown)`, shows `message.text` in the snackbar and calls `onMessageShown()` when the snackbar is gone. A screen does not write its own `LaunchedEffect` for messages.
- The helper takes `MessageUiState?` and not a generic type, so that its parameters are reported `stable` by the Compose compiler (`ARCH-STATE-12`).
- The rule is `ARCH-STATE-16` in [state and ViewModels](../architecture/state-and-viewmodels.md).

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| The message type holds only the kind, and each Screen maps it to a string in a `when` with `stringResource` | Every screen repeats the mapping, the arguments of a message must still travel in the type, and the mapping is string logic in a composable |
| A plain `String` in `MessageUiState` | A ViewModel cannot resolve resources, and a literal in the ViewModel would be English text outside the resources and outside plurals |
| A generic helper `MessageEffect<T>(message: T?, toText: (T) -> UiText)` | An unconstrained generic parameter is not reported `stable`, and the mapper is again a function written in every screen |
| Resource id and `vararg Any` arguments | `Any` is not stable and invites formatting in the composable |
| `SharedFlow`, `Channel` or `LiveData` | Rejected by `ARCH-STATE-8` |

## Consequences
- `:domain:designsystem` exposes `kotlinx-collections-immutable` as `api`, because `UiText` has an `ImmutableList` in its public types. The library is already in the validated stack.
- Features implement `MessageUiState` in their own message types and put their strings in their own resources.
- The text of a message is final when it leaves the ViewModel, so a change of language while a message is on screen does not update it. The app is English only (`PROD-5`), so no cost today.
- An identical message is not shown twice in a row unless `onMessageShown()` ran in between, because the effect is keyed on the message. That follows from `ARCH-STATE-8`.

## Evidence summary
- JVM tests of the helper's logic with a real `SnackbarHostState` and a virtual-time test dispatcher: the text appears, `onMessageShown()` runs once when the snackbar is dismissed, and it does not run when a newer message cancels the older one.
- Not tested: the timeout of a snackbar (the timer lives in the `SnackbarHost` composable, not in the state), and `MessageEffect` itself inside a real composition. Both are covered by the first screen that shows a message, on the emulator.

## Open points
- `ARCH-STATE-7` says a `UiState` is an immutable data class or enum named `*UiState`. `MessageUiState` is an interface and an `XxxMessageUiState` is naturally a sealed interface with one object per message, which is outside that wording. The Konsist rule of `ARCH-STATE-7` inspects classes only, so it does not fail, and the Compose stability task passed. Whether `ARCH-STATE-7` should name message types explicitly, or message types must be data classes or enums: to settle with the owner at the review of this record.
- Whether a message with an action (for example "Retry") is needed, which `MessageUiState` would have to describe: to settle in the first lot that needs one.
