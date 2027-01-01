# ADR 0020: Startup reactions are repository flows combined into the `uiState` of `AppViewModel`

Purpose: record how `AppViewModel` hosts the reactions that run at every app start, how its root state gates the splash screen, and how the root state shows a screen outside the four back stacks.
Status: Accepted (decided by the owner on 2026-12-16 in the specification of lot LA). Amended by [0032](0032-telemetry-in-one-lot.md). Amended by [0042](0042-a-failed-source-is-a-visible-state.md) (a source of the gate is guarded)
Date: 2026-12-16

## Context
- [ADR 0015](0015-consent-flow-and-welcome-screen.md) puts the chain `ConsentRepository -> AppViewModel -> UpdateTrackingWithConsentUseCase` in `AppViewModel` and says that it collects the flow "sequentially" and "navigates to `WelcomeRoute`". Lots T2, L4, L5 and L6 will add other reactions.
- `ARCH-STATE-6` requires one `uiState` built with `combine` and `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialValue)`, and `ARCH-STATE-1` forbids a second source of truth.
- `ARCH-NAV-1` fixes four back stacks and no key for a full-screen state.
- `PROD-7` and `PREF-1` forbid blocking startup; `PREF-2` asks that no screen flashes at start.
- The splash API (`installSplashScreen().setKeepOnScreenCondition`) reads its condition in `Activity.onCreate`, outside any composable.
- [Specification of lot LA](../specs/LA.md) lists the questions that this record answers.

## Decision
Status: Decided (owner, 2026-12-16), except where a sentence says Recommended.
- A reaction is a `Flow` of a `:data` module. Its repository and the use case that the reaction calls are constructor parameters of `AppViewModel`. There is no `AppReaction` object and no set collected by Koin.
- The reaction flow is built in the ViewModel and is an input of the `combine` that builds `uiState`, directly or through an intermediate `combine` (`ARCH-STATE-6`: 5 flows, or 8 with `combineMore`). Nothing is collected in a separate coroutine: collecting `uiState` runs the reactions. `uiState` follows `ARCH-STATE-6` with no exception. In lot LA the gate has no input yet, so `uiState` is a `map` of one flow that emits `Main`; the first reaction of a later lot adds the `combine`.
- Nothing runs in the background: when the UI stops collecting for more than 5 seconds, the reactions stop. At the next collection each flow restarts and replays its current value, so every effect is idempotent. An effect in progress when the collection stops is cancelled; the lot that owns a critical effect keeps it consistent, for example with `withContext(NonCancellable)`.
- The effect of a reaction is attached to its flow with `onEachReporting(errorReporter) { useCase(it) }` (`:core:logging`, generic), a plain `onEach` that reports a failure. There is one mode, decided by the owner on 2026-12-16 at the review of pull request 2: the effect always completes before the value goes downstream, so it holds the gate until it returns and must terminate (`PROD-7`). There is no helper with modes: no effect after the value, no parallel and no cancelling effect. A lot that needs more combines the conflicting effects into one use case. An effect may do anything; everything upstream of `uiState` runs on the injected IO dispatcher and an uncaught exception is reported ([ADR 0021](0021-flows-run-on-io-and-uncaught-exceptions-are-reported.md)). This replaces the three "case by case" points of the first version of this record.
- A failing effect is reported and the flow goes on: an effect that throws, except `CancellationException`, is passed to the `ErrorReporter`, never reaches the UI and the next value is processed. The source flow is not guarded: it comes from a persisted source that always emits and never throws (gate rule below), so a source error is a bug of its repository, not a case to hide.
- Every class that reports an error holds `ErrorReporter`, an interface of the new generic module `:core:logging` (`ErrorReporter.capture`; `reload()` arrives with the telemetry lot that needs it, and there is no no-op implementation: tests use a fake). `:app` binds one `AppErrorReporter`, which owns the choice of backends: in a debug build it calls `Log.e` itself (it is in `:app`) and gives the error to no backend, so that debugging spends no telemetry quota; in any other build it dispatches to every `Analytics` backend that is bound, gathered with `getAll()`. `Analytics` is a second generic interface of `:core:logging`, with the same `capture`: the telemetry SDK of T3 (`PostHogAnalytics`) is one, and any number of others can be added. A backend is not an `ErrorReporter`, so that no backend can be bound in its place. Whether the build is a debug build comes from `AppInfo` (`isDebug`), an interface of the new generic module `:core:info` that `:app` implements. The local log does not follow the consent: it is not telemetry (owner, 2026-12-16). These modules were not in the specification of LA; the owner added them on 2026-12-16.
- The gate is the `combine`: it emits its first real state after every combined flow has emitted once, with no timeout. A flow of the gate comes from a persisted source (DataStore) that always emits its stored value or its default. Synchronisation and the network never take part in the gate.
- The root state is `AppUiState(screen: AppScreen)`, a data class, with `enum AppScreen { Loading, Main }`. T2 adds `Welcome`, L6 adds the theme. `AppRoute` collects `uiState` and switches on `screen`. A full-screen state outside the four stacks is a value of `AppScreen`: no fifth stack and no navigation key (`ARCH-NAV-1`). This refines ADR 0015: "navigates to `WelcomeRoute`" becomes "the root state shows the welcome screen".
- `MainActivity` gets the same `AppViewModel` with `by viewModel()` and reads `uiState.value.screen == AppScreen.Loading` in the splash keep condition. It does not collect. This is a written exception to `ARCH-STATE-10`, for this call only.
- L4 is independent of LA.
- The rule is `ARCH-STATE-17`; the exception is in `ARCH-STATE-10`; both are in [state and ViewModels](../architecture/state-and-viewmodels.md).

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| A set of `AppReaction` objects collected by Koin | One more abstraction for a few reactions; the repository and the use case are already the natural parameters |
| Reactions collected in `viewModelScope.launch` next to `uiState` | A second collection path that runs in the background after the UI stops, and a state that can differ from what the reactions saw |
| `SharingStarted.Eagerly`, or `Lazily`, for `uiState` | Breaks `ARCH-STATE-6`, and keeps reactions running with no UI |
| A timeout on the gate | Hides a flow that does not come from a persisted source; the rule that gate flows always emit makes it unnecessary |
| A fifth back stack or a `WelcomeRoute` key | Breaks `ARCH-NAV-1` |
| `MainActivity` collects `uiState` with `repeatOnLifecycle` | Kept as the fallback only if hypothesis H1 of the specification is false |

## Consequences
- Adding a reaction is one constructor parameter, one `onEachReporting` call and one input of the `combine` ([state and ViewModels](../architecture/state-and-viewmodels.md), `ARCH-STATE-17`).
- Every effect is replayed at each return to the foreground after more than 5 seconds. Every lot that adds a reaction states the idempotence of its effect.
- A slow effect delays the splash and every later value of its own flow. The effect of a lot is short, or it starts its long work elsewhere.
- `AppViewModel` can become a catch-all and its `combine` grows. Each reaction stays one small flow and one use-case call; beyond 5 flows an intermediate `combine` or `combineMore` is used.
- T2 aligns the telemetry documents that say "navigates to `WelcomeRoute`".

## Evidence summary
- JVM tests of pull request 2: the effect completes before the value goes downstream, a pending effect holds the value, a failing effect is reported and the next value is processed, a `CancellationException` is neither swallowed nor reported.
- Hypothesis H1 (no empty frame between the splash and the shell) is specified in [LA](../specs/LA.md). Pull request 3 measured the cold start on the emulator (API 36.1 and API 26) and wrote the figures in the specification: the difference is inside the noise on API 36.1 and about 257 ms on API 26 in one series. The agent could not check the frames; the owner checked the behaviour on a physical device and accepted it (2026-12-16), so H1 holds and the fallback is not used.

## Open points
- `reload()` stays in `ErrorReporter`, implemented by `AppErrorReporter`, which calls the `reload()` that the same lot adds to `Analytics`. To write in the specification of the telemetry lot that adds it (T2 or T3).
- H1: accepted by the owner on a physical device (2026-12-16). Should an empty frame appear later, the fallback goes to the owner and is recorded here.
