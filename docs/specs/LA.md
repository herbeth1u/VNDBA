# Lot LA - App state and startup reactions
Purpose: build the `AppViewModel` of `:app`, its root state, the splash gate and the pattern in which later lots register their startup reactions, with no concrete reaction yet.
Status: draft, last reviewed 2026-12-16

## Identification
Needs: L1 (merged into `v5`). Base: `v5`.
Consumes: the shell of [L1](L1.md) (`AppShell`, `installSplashScreen()` with no keep condition, `MainActivity`); [ADR 0015](../decisions/0015-consent-flow-and-welcome-screen.md) (the chain `ConsentRepository -> AppViewModel -> UpdateTrackingWithConsentUseCase`); [preferences](../product/preferences.md) (`PREF-1`, `PREF-2`); [state and ViewModels](../architecture/state-and-viewmodels.md); [lots, LA](../process/lots.md#la---app-state-and-startup-reactions).
Exposes, to T2, L4, L5 and L6 (names are Recommended, behaviour is Decided):
- `AppViewModel` in `:app`, with `uiState: StateFlow<AppUiState>`.
- `AppUiState(screen: AppScreen)`, a data class, and `enum AppScreen { Loading, Main }`. T2 adds `Welcome`, L6 adds the theme to `AppUiState`.
- `AppRoute` in `:app`: collects `uiState` and shows `AppShell` when `screen` is `Main`.
- One helper in `:app` that turns a repository flow into a reaction (see Behaviour).
- The splash contract: the splash stays while `uiState.value.screen == Loading`.
- A rule for adding a reaction (`ARCH-STATE-17`, added by the first pull request).

## Scope
In, in order:
1. Documentation: decision record 0020 (refines ADR 0015, does not supersede it), the rule `ARCH-STATE-17` (including the gate rule below), the exception to `ARCH-STATE-10` for the Activity, the closing of the L4 open point of the [roadmap](../roadmap.md), the catalog entry of Turbine 1.2.1 (already validated in [dependencies](../architecture/dependencies.md)).
2. `:app`: `AppUiState`, `AppScreen`, `AppViewModel`, the reaction helper, the Koin binding (`viewModelOf`), JVM tests.
3. `:app`: `AppRoute`, `MainActivity` keep condition, and the measurement of H1.

Out: every concrete reaction (consent T2, session L4, synchronisation L5, preferences snapshot L6); the welcome screen, `:feature:welcome` and the value `Welcome` (T2); the theme in the state (L6); any DataStore or network read.

## Modules touched
`:app` only. No new module edge (`ARCH-DEP-1`). Dependencies added to `:app` from the catalog: `koin-compose-viewmodel`, `androidx-lifecycle-runtime-compose`, and Turbine in tests. Any other module or library: stop.

## Rules applied
`ARCH-STATE-2`, `ARCH-STATE-5` to `ARCH-STATE-7`, `ARCH-STATE-9`, `ARCH-STATE-10`, `ARCH-STATE-12`, `ARCH-STATE-15` ([state and ViewModels](../architecture/state-and-viewmodels.md)); `ARCH-NAV-1`, `ARCH-NAV-3`, `ARCH-NAV-10` ([navigation and adaptive](../architecture/navigation-and-adaptive.md)); `ARCH-MOD-8`, `ARCH-MOD-9` ([modules](../architecture/modules.md)); `PROD-7`, `PREF-1`, `PREF-2` ([preferences](../product/preferences.md)); `DEPS-1`, `DEPS-3`; `QUAL-7`; `TEST-1` to `TEST-4`, `TEST-8` ([testing](../process/testing.md)); `UI-1`.

## Behaviour
Startup, in order: the splash of L1, then `MainActivity` calls `installSplashScreen().setKeepOnScreenCondition { viewModel.uiState.value.screen == AppScreen.Loading }`, with the ViewModel from Koin `by viewModel()`. The Activity holds no other logic and does not collect. `setContent { VndbaTheme { AppRoute() } }`. `AppRoute` gets the same instance (same `ViewModelStoreOwner`) with `koinViewModel()`, collects `uiState` with `collectAsStateWithLifecycle()` and switches on `screen`: `Loading` draws nothing (the splash still covers it), `Main` draws `AppShell`. The navigation state of `AppShell` is not touched (`ARCH-NAV-1`, `ARCH-STATE-15`).

States:
| State | LA behaviour |
|---|---|
| Loading | `uiState` before every flow of the gate has emitted once; the splash stays |
| Main | The shell. With no reaction yet, the gate is empty and the first collection turns `Loading` into `Main` |
| First run, offline, read-only, empty | Not applicable in LA (nothing is read). T2 adds the first-run state |
| Error | A failing reaction never reaches the UI (see below) |

The mechanism (Decided by the owner, 2026-12-16):
- A reaction is a `Flow` of a `:data` module. Its repository is a constructor parameter of `AppViewModel`, and so is the use case that the reaction calls. The reaction flow is built in the ViewModel with the helper, and is an input of the `combine` that builds `uiState`, directly or through an intermediate `combine`, because `ARCH-STATE-6` allows 5 flows (8 with `combineMore`) per `combine`. Nothing is collected in a separate coroutine: collecting `uiState` runs the reactions.
- `uiState` is built as `ARCH-STATE-6` says, with `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppUiState(Loading))`. No exception to the rule.
- Consequence: nothing runs in the background. When the UI stops collecting for more than 5 seconds, the reactions stop; at the next collection each flow restarts and replays its current value, so every reaction runs again. Every effect must be idempotent. An effect in progress when the collection stops is cancelled: the lot that owns a critical effect keeps it consistent, for example with `withContext(NonCancellable)`.
- The gate is the `combine` itself: it emits its first real state only after every combined flow has emitted once. There is no timeout (Decided). The rule that makes this safe: a flow in the gate is read from a persisted source (DataStore) that always emits its stored value or its default; synchronisation (L5) and the network never take part in the gate and always run asynchronously. A reaction that must not hold the splash seeds its flow with its default value.
- With no flow at all, `combine` of nothing never emits. In LA `uiState` is built from one flow that emits `Main` at once, and the first reaction added by a later lot joins the `combine`.

The helper turns a source flow into a reaction (Decided: behaviour; Recommended: shape). It takes the source flow, a default value, the effect (`suspend (T) -> Unit`) and the local logger, and returns a `Flow<T>` with these properties:
- Whether the effect holds the gate is decided per reaction, not by a rule (owner review, 2026-12-16). An effect that must finish before the app is shown (for example starting the telemetry SDK) completes before its value is emitted; another emits first and runs after. An effect that holds the gate must terminate (`PROD-7`).
- The order, parallelism and cancellation of effects are not fixed by the helper. Effects that conflict are combined into one effect by their lot (owner review, 2026-12-16).
- An effect that throws, except `CancellationException`, is reported and the flow goes on. Failure means no retry of its own: the replay of the next start or the next foreground return is the retry.
- A source flow that throws before its first value is reported and replaced by its default value, so the gate opens. A source that throws later is reported and its last value stays.
- No restriction is set on what an effect may do. A use case that does heavy work switches dispatcher itself (no blocking work on the main thread).

The logger is a one-method interface of `:app`, bound in Koin, with a fake in tests, because `android.util.Log` is not available on the JVM (Decided). In a debug build it logs locally (`Log.e`) only; in any other build it reports to the telemetry logger (PostHog, behind `ErrorReporter`, with the consent) (Decided, owner review, 2026-12-16). Until T3 delivers `ErrorReporter`, the non-debug binding does nothing.

`by viewModel()` in `MainActivity` is an exception to the spirit of `ARCH-STATE-10` (Decided): the splash API reads its keep condition in `onCreate`, outside any composable, so the Activity has no other way to reach the state. The exception is written in `ARCH-STATE-10`, for this call only.

## Data and API
None. No VNDB call, no Room, no DataStore. `AppViewModel` has no repository yet.

## Questions answered
| Question | Answer | Status |
|---|---|---|
| Reactions: constructor parameters or `AppReaction` objects | Constructor parameters. A reaction is a repository flow with an effect, combined into `uiState` | Decided (owner, 2026-12-16) |
| What stops reactions in the background | `WhileSubscribed(5_000)` as everywhere. They restart and replay at the next foreground return, so they are idempotent | Decided (owner, 2026-12-16) |
| Root state and the full-screen welcome screen outside the four stacks | `AppUiState(screen)` data class plus enum; `AppRoute` switches. No fifth stack, no key (`ARCH-NAV-1`) | Decided (owner, 2026-12-16) |
| `AppViewModel` and the splash | `MainActivity` reads `uiState.value` through `by viewModel()` for the keep condition and does not collect; `AppRoute` collects | Decided (owner, 2026-12-16) |
| What a failing reaction does | Reported (local log in debug, telemetry logger otherwise), no crash, the reaction goes on; a source that throws opens the gate with its default | Decided (owner, 2026-12-16; logger revised at review) |
| Maximum duration of the gate | No timeout: gate flows come from persisted sources that always emit; synchronisation never gates | Decided (owner, 2026-12-16) |
| Does L4 need LA | No, L4 is independent of LA | Decided (owner, 2026-12-16) |
| `by viewModel()` against `ARCH-STATE-10` | Written as an exception, by design of the splash API | Decided (owner, 2026-12-16) |
| Effect cancelled by the 5-second stop | Each lot makes its critical effect consistent (for example `withContext(NonCancellable)`) | Decided (owner, 2026-12-16) |
| LA enum members; state emitted before the effect; logger; test seam | `Loading` and `Main` (T2 adds `Welcome`); no rule, case by case (revised at review: PostHog must start before the gate opens); a small interface of `:app`; none, the helper is tested alone and each lot adds its reaction to `AppViewModelTest` | Decided (owner, 2026-12-16; revised at review) |

### Hypotheses
- H1: with the keep condition reading `.value` and the first collection started by `AppRoute`, the splash is released with no visible empty frame between the splash and the shell, on API 26 and API 36. False if one run shows such a frame. Fallback if false: `MainActivity` also collects with `repeatOnLifecycle(STARTED)`; this goes to the owner before the lot continues and is recorded in ADR 0020.
- H2 and H3 (ordered effects, none cancelled; an effect that never returns does not delay the first state) are withdrawn: the owner review of 2026-12-16 made both case by case. They come back as tests of each mode once the shape of the helper is answered (open point).
Measurement of H1 (`TEST-8`): cold start on an emulator pinned with `ANDROID_SERIAL` (never the owner's phone), one warm-up discarded, at least 10 runs per API level, `am start -S -W` `TotalTime`, median and p95, against the same measure on `v5` before LA; the frames are checked on a screen recording. "Emulator, indicative". No threshold is set: the owner judges the difference.

## Open points
- Shape of the helper after the review of 2026-12-16: how a lot chooses between an effect that holds the gate and one that runs after the value, and between ordered, parallel and cancelling effects (a parameter, two helpers, or no helper for such an effect). To answer with the owner before pull request 2.
- The non-debug logger needs `ErrorReporter` (T3). LA binds a no-op; T3 replaces it. Is that acceptable, or must LA define the logger interface in a way that T3 can implement without touching `:app`?
- ADR 0015 and the telemetry documents say that `AppViewModel` "navigates to `WelcomeRoute`". ADR 0020 refines this to "the root state shows the welcome screen"; T2 aligns the telemetry documents.

## Acceptance criteria
- The splash stays until `uiState` is not `Loading`; the app never shows a frame that the first emission would replace (H1 measured).
- With no reaction, `uiState` is `Main` after the first collection and `Loading` before it.
- The helper: each mode that the open point below retains is tested (an effect that holds the gate delays the value until it completes; one that does not, never delays it); an effect that throws is reported and the next value is processed; a source that throws before its first value yields its default; a `CancellationException` is not swallowed.
- Rotation keeps the `AppViewModel` and does not show the splash again.
- `AppShell` and `AppNavigator` are unchanged; `MainActivity` has one keep-condition line and no other logic.
- `checkComposeStability --strict`, `checkModuleGraph`, the architecture tests, Spotless and Detekt pass.

## Tests required
JVM tests of the helper and of `AppViewModel` with fake flows and a fake logger, `runTest(UnconfinedTestDispatcher())` with `Dispatchers.setMain`, collected in `backgroundScope` (`TEST-3`); Turbine only where the order matters. A Koin test that `AppViewModel` resolves (`appModule`). A test that `uiState` is `Loading` before the first collection. A new guard, if any, has a faulty sample (`QUAL-7`). The cold-start measurement above, on the emulator.

## Gates
None.

## Known risks
- The class can become a catch-all: each reaction stays one small flow and one use-case call, the logic stays in the use case.
- The `combine` grows with the lots: beyond 5 flows, use an intermediate `combine` or `combineMore` (up to 8).
- Re-running reactions at every foreground return can repeat a costly effect: every later lot states the idempotence of its effect.
- A flow in the gate that does not come from a persisted source could hold the splash: the gate rule above forbids it, and each lot checks it.
- H1 may fail; the fallback is above.

## Pull requests
1. Documentation: ADR 0020, `ARCH-STATE-17`, the `ARCH-STATE-10` exception, the roadmap open point, Turbine catalog entry.
2. State and reactions: `AppUiState`, `AppScreen`, `AppViewModel`, the helper, the logger, Koin binding, tests.
3. Root and splash: `AppRoute`, `MainActivity`, the measurement of H1 and its result written in this file.
Each is reviewable alone. Order 1 to 3.

## Stop conditions
Stop and ask if: a module or library outside the list is needed; a rule would be broken (`ARCH-STATE-6` in particular); H1 fails; a flow of the gate does not come from a persisted source; `AppViewModel` would need a concrete reaction of another lot.

## Errata
None.
