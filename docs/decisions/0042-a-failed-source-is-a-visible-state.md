# ADR 0042: A source that fails is a visible state, and a content stays on the screen

Purpose: record what a screen shows when one of its sources throws, and how a ViewModel turns the exception into a state.
Status: Accepted. Amends [0020](0020-startup-reactions-in-the-app-view-model.md) and [0021](0021-flows-run-on-io-and-uncaught-exceptions-are-reported.md)
Date: 2027-01-01

## Context
- The page of a visual novel and My VN list stayed on their shimmer for ever when the layout of the database had changed without a new version: Room throws at the open (`ARCH-DATA-10`).
- [ADR 0021](0021-flows-run-on-io-and-uncaught-exceptions-are-reported.md) had accepted this: "A failing `stateIn` is reported but leaves a frozen state". The exception reaches the handler, the sharing coroutine is over, and a return to the foreground starts nothing.
- [ADR 0020](0020-startup-reactions-in-the-app-view-model.md) relied on sources that never throw. The store of the session has no fallback, and the three others only have one for an `IOException`.
- The exception was reported once, at the first failure. The later visits of a frozen screen that was still alive wrote nothing in Logcat.

## Decision
Status: Decided (owner, 2027-01-01).
- When a content is already on the screen, an error banner is shown and the old content stays. An error screen is only for the case where there was no content.
- The loading state never outlives a failure, and the user can always retry.

Status: Recommended, for the choices of the architect.
- `readReporting` of `:core:logging` gives a `ReadResult`: the last value, and the failure or null. It reports the failure, then reads the source again when `retries` changes or when the collection starts again. The last value survives a stop of the collection, so a failure at a return to the foreground also keeps the content.
- `orDefaultReporting` is for a source that the screen can do without: the preferences that change a text, the remote configuration.
- The gate of `AppViewModel` opens when a store cannot be read: with the last preferences or their defaults, and without the synchronisation of the session.
- `ReadFailedState` and `ReadFailedBanner` of `:domain:designsystem` are shared by the screens that have no error state of their own.
- The rule is `ARCH-STATE-25`, in [state and ViewModels](../architecture/state-and-viewmodels.md).

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| Show a generic error from the exception handler | The handler does not know the screen, and the sharing coroutine is already over: nothing could retry |
| Catch in each Repository | A Repository has no value to give instead, and an empty list would say that the user has no visual novel |
| Retry automatically, with a delay | A database that cannot be opened fails each time. It would fill the reports and hide the error |
| Recreate the database when its identity does not match | It hides a mistake of development, and a release build never recreates its database (`ARCH-DATA-10`) |

## Consequences
- `ARCH-STATE-17` and `ARCH-STATE-19` are amended, and `ARCH-STATE-25` is added.
- Every ViewModel with a source has a way to retry, and its tests break each source with `BreakableSource` of `:core:testing`.
- Architecture test 27 checks by name that a ViewModel with a `stateIn` uses one of the two functions. It cannot tell that every source does.
- When the preferences cannot be read at the start, the Welcome screen is shown, as it already was for an `IOException`. They are read again at a return to the foreground.
- A failure is reported at each read that fails, so a retry that fails is reported again.

## Evidence summary
Debug build, emulator, API 37.2, 2027-01-01 and 2027-01-02, without an account. Nothing is timed, so a debug build is enough.

| What was broken | What the app shows |
|---|---|
| The identity of the database, before the change | The page of v17 stays on its shimmer |
| The same, after the change | v17: an error screen with "Retry", 4 reports in Logcat, 8 after a retry that fails too. My VN list: "You are not logged in", 1 report |
| The tables of the page, while v17 is open | At the return to the foreground, the banner with "Retry" above the content, which stays. 1 report, `no such table: vn_details_blob` |
| The file of the session | The app opens. My VN list and Login: an error screen with "Retry". Settings: the banner, and its rows stay. After the repair, "Retry" of Login shows the form |
| Nothing: the database is restored | v17 is shown, 0 reports |

Proved by unit tests only: My VN list of a connected user (the emulator has no account), the screen Preferences, and the stores of the preferences and of the remote configuration.

## Open points
- None.
