# ADR 0020: Startup reactions are repository flows combined into the `uiState` of `AppViewModel`

Purpose: record how `AppViewModel` hosts the reactions that run at every app start, how its root state gates the splash screen, and how the root state shows a screen outside the four back stacks.
Status: Proposed (the mechanism was decided by the owner on 2026-12-16 in the specification of lot LA; the record is accepted at review)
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
- The reaction flow is built in the ViewModel with one helper of `:app` and is an input of the `combine` that builds `uiState`, directly or through an intermediate `combine` (`ARCH-STATE-6`: 5 flows, or 8 with `combineMore`). Nothing is collected in a separate coroutine: collecting `uiState` runs the reactions. `uiState` follows `ARCH-STATE-6` with no exception.
- Nothing runs in the background: when the UI stops collecting for more than 5 seconds, the reactions stop. At the next collection each flow restarts and replays its current value, so every effect is idempotent. An effect in progress when the collection stops is cancelled; the lot that owns a critical effect keeps it consistent, for example with `withContext(NonCancellable)`.
- The helper turns a source flow, a default value, an effect (`suspend (T) -> Unit`) and the local logger into a `Flow<T>` (shape: Recommended). Each value is emitted downstream first, then the effect runs, so a slow effect never delays the first state. Effects run in order, one at a time, none cancelled by a following value. An effect that throws, except `CancellationException`, is logged locally and the flow goes on. A source that throws before its first value is logged and replaced by its default value; a source that throws later is logged and keeps its last value. No effect touches the UI, navigates or opens a message, and a heavy effect switches dispatcher itself.
- The local logger is a one-method interface of `:app`, bound to `Log.e` in Koin and replaced by a fake in tests, because `android.util.Log` is not available on the JVM. Logs are never sent.
- The gate is the `combine`: it emits its first real state after every combined flow has emitted once, with no timeout. A flow of the gate comes from a persisted source (DataStore) that always emits its stored value or its default. Synchronisation and the network never take part in the gate. A reaction that must not hold the splash seeds its flow with its default value.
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
- Adding a reaction is one constructor parameter, one helper call and one input of the `combine` ([state and ViewModels](../architecture/state-and-viewmodels.md), `ARCH-STATE-17`).
- Every effect is replayed at each return to the foreground after more than 5 seconds. Every lot that adds a reaction states the idempotence of its effect.
- `AppViewModel` can become a catch-all and its `combine` grows. Each reaction stays one small flow and one use-case call; beyond 5 flows an intermediate `combine` or `combineMore` is used.
- T2 aligns the telemetry documents that say "navigates to `WelcomeRoute`".

## Evidence summary
- Not measured yet. Hypotheses H1 (no empty frame between the splash and the shell), H2 (two quick values run their effects in order) and H3 (an effect that never returns does not delay the first state) are specified in [LA](../specs/LA.md). H2 and H3 are checked by JVM tests in pull request 2; H1 is measured on the emulator in pull request 3 and its result is written in the specification.

## Open points
- H1: if one run shows an empty frame, the fallback goes to the owner before the lot continues and is recorded here.
