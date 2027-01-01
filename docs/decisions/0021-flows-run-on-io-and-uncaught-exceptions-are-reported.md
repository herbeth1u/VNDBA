# ADR 0021: Flows and coroutines run on the IO dispatcher by default, and an uncaught exception is reported

Purpose: record that every flow and coroutine of the app runs on an injected IO dispatcher by default and that every coroutine scope reports an uncaught exception to `ErrorReporter` instead of crashing the app.
Status: Accepted (decided by the owner on 2026-12-16 in the review of pull request 2 of lot LA). Amended by [0042](0042-a-failed-source-is-a-visible-state.md) (a failing source is a state, never a frozen screen)
Date: 2026-12-16

## Context
- The main thread draws the UI. A repository read, a DataStore read or the effect of a startup reaction ([ADR 0020](0020-startup-reactions-in-the-app-view-model.md)) that runs on it can drop frames or hold the splash.
- A coroutine that throws and has no handler crashes the app. The app must not crash because of an exception in a coroutine, and every such error must be logged.
- A flow that is moved with a hard-coded `Dispatchers.IO` cannot be controlled by `runTest`: a test that reads `uiState.value` right after the first collection would see the initial value, and the tests of `TEST-3` rely on that read.
- `ARCH-STATE-6` fixes the shape of `uiState` (`combine`, then `stateIn(viewModelScope, WhileSubscribed(5_000), initialValue)`).
- [modules](../architecture/modules.md) already lists "dispatchers" among the content of `:core:common`.

## Decision
Status: Decided (owner, 2026-12-16), except where a sentence says Recommended.
- Every `Flow` and coroutine of the app runs on the IO dispatcher by default, unless a good reason is written where it does not. The dispatcher is never the `Dispatchers.IO` object: it is `AppDispatchers.io` (`:core:common`), injected, so that a test replaces it with a test dispatcher. In a ViewModel, `flowOn(dispatchers.io)` goes upstream of `stateIn`, so that the repository reads and the effects of the reactions run off the main thread; a coroutine is started with `launch(dispatchers.io)`.
- The exceptions are named where they apply: UI state and Compose stay on the main dispatcher, and work that is CPU-bound with no blocking call may use `AppDispatchers.default` (Recommended).
- Every coroutine scope has a `CoroutineExceptionHandler` that reports to `ErrorReporter`: `errorReportingExceptionHandler` of `:core:logging`. In a ViewModel, `stateIn(viewModelScope + exceptionHandler, ...)` and `launch(exceptionHandler)`. The report runs in a scope that carries the IO dispatcher, because a handler cannot suspend.
- The handler is the last net, not a way to ignore errors (it reports neither an expected failure nor an instance that was already reported, [ADR 0023](0023-expected-failures-are-never-reported-unexpected-ones-once.md)): errors that can be handled are still caught where they happen (`onEachReporting` for the effect of a reaction). A coroutine that failed is over: a `stateIn` whose upstream failed stops updating and keeps its last value.
- The rules are `ARCH-STATE-18` and `ARCH-STATE-19`, in [state and ViewModels](../architecture/state-and-viewmodels.md), and a row in `AGENTS.md`.

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| Hard-coded `Dispatchers.IO` | Tests lose control of time and of the first value (`TEST-3`); an injected `AppDispatchers` costs one constructor parameter |
| `Dispatchers.Default` as the default | The owner chose IO: most of the app waits on DataStore, Room or the network, and `Default` is kept for CPU-bound work |
| A global `Thread.setDefaultUncaughtExceptionHandler` | It does not stop the crash of a coroutine without a handler and cannot tell a coroutine from a thread |

## Consequences
- Every ViewModel takes `AppDispatchers` and `ErrorReporter`, and every test gives it `TestAppDispatchers`, created after `Dispatchers.setMain` so that the dispatchers share the scheduler of `Main`.
- Room and DataStore reads rely on the ViewModel for the dispatcher (owner, 2026-12-16): a repository does not switch dispatcher itself.
- A call that is already main-safe (a Room or DataStore `suspend` function) makes one extra hop. It is harmless and kept for the sake of one rule.
- A failing `stateIn` is reported but leaves a frozen state: if it happens before the first value, the splash stays. The gate rule of `ARCH-STATE-17` (a source never throws) stays the main protection.
- Two architecture tests check the rules (Konsist, `:app`, each with a faulty sample, `QUAL-7`): `Dispatchers.IO` appears only in the file of `AppDispatchers`, and every use of `viewModelScope` in a ViewModel carries a handler. The second check is by name: the expression must contain an identifier that holds `handler`, so any handler passes, and it cannot tell that the identifier really is a `CoroutineExceptionHandler`. A `launch` that is not on `viewModelScope` is not checked.

## Evidence summary
- JVM tests in `:core:logging`: an uncaught exception of a launched coroutine is reported and the scope stays alive; an exception of a `stateIn` upstream is reported and the state keeps its initial value. Pull request 2 of lot LA applies both to `AppViewModel`.
- Not measured: the cost of the extra hop, and the behaviour on the emulator. Not tested: a `stateIn` that fails after a first value in a real ViewModel.

## Open points
- A scope other than `viewModelScope` (an application scope, a `CoroutineScope(...)` built in a class) is not covered by the guard. To settle when the first one appears.
