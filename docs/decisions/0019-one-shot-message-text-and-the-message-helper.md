# ADR 0019: A one-shot message carries a `UiText`, and one helper shows it

Purpose: record how the text of a one-shot message travels from a ViewModel to the snackbar without breaking `ARCH-STATE-11`, and which helper shows it.
Status: Accepted (owner, 2026-12-15)
Date: 2026-12-15

## Context
- `ARCH-STATE-8` says a one-shot message is a nullable field `message: XxxMessageUiState?` of the `uiState`, with `onMessageShown()` setting it to null. It does not say how the text is held.
- `ARCH-STATE-11` forbids formatting logic in composables (numbers, dates, plurals, strings assembly). `UI-8` repeats it and requires Android plural resources for plurals.
- A ViewModel has no `Context`, so it cannot resolve a string resource. A ViewModel test must be able to assert which message was produced.
- The L1 specification left this to pull request 2 ([L1](../specs/L1.md), open point "How a message text is carried") and asks for the answer in the owner document, [state and ViewModels](../architecture/state-and-viewmodels.md).
- Before this record, the document showed a `LaunchedEffect` that each screen would write for itself.

## Decision
Status: Decided (written by the agent of pull request 2; accepted by the owner at review, 2026-12-15).
- `:domain:designsystem` holds `UiText`: a sealed interface with `Plain(value)`, `Resource(@StringRes id, args)` and `Plural(@PluralsRes id, quantity, args)`. Arguments are strings that the ViewModel or a use case already formatted (`UI-8`). `UiText.asString()` only looks the resource up.
- A screen declares its own `XxxMessageUiState` (`ARCH-STATE-8`), typically a sealed interface with one object or data class per message, and it implements `MessageUiState`, whose single member is `val text: UiText`. A ViewModel test asserts the kind of message, not a resource id.
- One helper, `MessageEffect(message, snackbarHostState, onMessageShown, onAction)`, shows `message.text` in a snackbar. A screen does not write its own `LaunchedEffect` for messages.
- The message is consumed first: the helper calls `onMessageShown()` before it shows the snackbar, so the field of the `uiState` is already null while the snackbar is on screen (a rotation or a recomposition cannot show it twice). The snackbar runs in a scope of its own, so clearing the field does not cancel it.
- A snackbar can be dismissed by the user (a dismiss action is shown by default).
- An action is optional. `MessageUiState.actionLabel` is plain data like `text` (a `UiText?`, no default body, so no code in the state); a message with a non-null label shows a button, and `onAction(message)` is called when the user presses it. The default `onAction` does nothing. A message with an action stays for the long duration of Material, and one without for the short duration (added on 2026-12-30: the default of Material keeps a snackbar with an action until the user removes it).
- A message that arrives while another is on screen dismisses the first one and shows the new one.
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
- `UiText` and `MessageUiState` are annotated `@Immutable`. See "Stability" below.

## Evidence summary
- JVM tests of the helper's logic with a real `SnackbarHostState` and a virtual-time test dispatcher: the message is consumed before the snackbar shows and the snackbar stays on screen; a dismiss action is shown and no action by default; `onAction` runs when the action is performed and not when the snackbar is dismissed; a new message replaces the old one.
- Not tested: the timeout of a snackbar (the timer lives in the `SnackbarHost` composable, not in the state), and `MessageEffect` itself inside a real composition. Both are covered by the first screen that shows a message, on the emulator.

## Stability
Measured (Kotlin 2.5.0, this project, Compose compiler reports):
- A sealed interface or sealed class of stable data classes is not inferred stable without an annotation. A parameter of that type has no `stable` prefix, and a data class holding it is reported `Uncertain`. Each data class or object that implements it is stable by itself, but the sealed type is not.
- `@Immutable` on a sealed interface gives a `stable` parameter. The annotation is inherited: `sealed interface XxxMessageUiState : MessageUiState`, where `MessageUiState` is `@Immutable`, is `stable`, and a `UiState` holding an `XxxMessageUiState?` is reported `stable`.
- Consequence: a feature does not need to repeat the annotation on its message types. `ARCH-STATE-7` is not extended to sealed interfaces in general; `MessageUiState` and `UiText` stay explicit exceptions.

## Open points
- None. The wording of `ARCH-STATE-7` (a `*UiState` is a data class or an enum) stays as it is: a message type is not a `UiState`, and the measured stability result above does not call for a change.
