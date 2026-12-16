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
- `onEachReporting` in the new `:core:logging`, the one extension that attaches the effect of a reaction to its flow; `ErrorReporter` and `Analytics` in `:core:logging`, with the one `ErrorReporter` implementation `AppErrorReporter` in `:app`; `AppInfo` in the new `:core:info`; `AppDispatchers` in `:core:common` (see Behaviour).
- The splash contract: the splash stays while `uiState.value.screen == Loading`.
- A rule for adding a reaction (`ARCH-STATE-17`, added by the first pull request).

## Scope
In, in order:
1. Documentation: decision record 0020 (refines ADR 0015, does not supersede it), the rule `ARCH-STATE-17` (including the gate rule below), the exception to `ARCH-STATE-10` for the Activity, the closing of the L4 open point of the [roadmap](../roadmap.md), the catalog entry of Turbine 1.2.1 (already validated in [dependencies](../architecture/dependencies.md)).
2. `:core:logging` (new, generic): `ErrorReporter`, `Analytics`, `onEachReporting`, the exception handler. `:core:info` (new, generic): `AppInfo`. `:core:common`: `AppDispatchers`. `:app`: `AppUiState`, `AppScreen`, `AppViewModel`, `AppErrorReporter`, `AndroidAppInfo`, the Koin bindings, JVM tests.
3. `:app`: `AppRoute`, `MainActivity` keep condition, and the measurement of H1.

Out: every concrete reaction (consent T2, session L4, synchronisation L5, preferences snapshot L6); the welcome screen, `:feature:welcome` and the value `Welcome` (T2); the theme in the state (L6); any DataStore or network read.

## Modules touched
`:app`, `:core:common` (`AppDispatchers`), and two new generic pure JVM modules that the owner added on 2026-12-16 at the review of pull request 2 (`ARCH-DEP-3`): `:core:logging` (`ErrorReporter`, `Analytics`, `onEachReporting`, the exception handler, which need `kotlinx-coroutines-core`) and `:core:info` (`AppInfo`, no dependency). They have to exist before T2 and T3 so that `AppViewModel` and the later reactions report through them. The edges are `:app -> :core:logging`, `:app -> :core:info` and `:app -> :core:common` (`ARCH-DEP-1`). Dependencies added to `:app` from the catalog: `koin-core-viewmodel`, `androidx-lifecycle-viewmodel-compose`, `kotlinx-coroutines-core` and Turbine in tests (pull request 2); `koin-compose-viewmodel` and `androidx-lifecycle-runtime-compose` (pull request 3, with `AppRoute`). Any other module or library: stop.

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
| Error | A failing effect never reaches the UI (see below) |

The mechanism (Decided by the owner, 2026-12-16):
- A reaction is a `Flow` of a `:data` module. Its repository is a constructor parameter of `AppViewModel`, and so is the use case that the reaction calls. The effect is attached with `onEachReporting` (see below), and the flow is an input of the `combine` that builds `uiState`, directly or through an intermediate `combine`, because `ARCH-STATE-6` allows 5 flows (8 with `combineMore`) per `combine`. Nothing is collected in a separate coroutine: collecting `uiState` runs the reactions.
- `uiState` is built as `ARCH-STATE-6` says, with `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppUiState(Loading))`. No exception to the rule.
- Consequence: nothing runs in the background. When the UI stops collecting for more than 5 seconds, the reactions stop; at the next collection each flow restarts and replays its current value, so every reaction runs again. Every effect must be idempotent. An effect in progress when the collection stops is cancelled: the lot that owns a critical effect keeps it consistent, for example with `withContext(NonCancellable)`.
- The gate is the `combine` itself: it emits its first real state only after every combined flow has emitted once. There is no timeout (Decided). The rule that makes this safe: a flow in the gate is read from a persisted source (DataStore) that always emits its stored value or its default; synchronisation (L5) and the network never take part in the gate and always run asynchronously. A reaction that must not hold the splash seeds its flow with its default value.
- With no flow at all, `combine` of nothing never emits. In LA `uiState` is a `map` of one flow that emits `Main` at once, with `stateIn` as above, and the first reaction added by a later lot turns it into a `combine`.

There is no helper with modes (Decided by the owner, 2026-12-16, review of pull request 2). The effect is attached with one extension of `:core:logging`, generic and not specific to `:app`, `Flow<T>.onEachReporting(errorReporter, effect: suspend (T) -> Unit)`, which is an `onEach` that reports a failure:
- The effect always completes before the value goes downstream, so it holds the gate until it returns. It must terminate (`PROD-7`). There is no effect after the value, and no parallel or cancelling effect. Effects that conflict are combined into one effect by their lot.
- An effect that throws, except `CancellationException`, is reported to the `ErrorReporter` and the flow goes on with the next value. Failure means no retry of its own: the replay of the next start or the next foreground return is the retry. A `CancellationException` is neither swallowed nor reported.
- The source flow is not guarded. It comes from a persisted source that always emits and never throws (gate rule), so a throwing source is a bug of its repository. This replaces the earlier rule that a throwing source opens the gate with its default.
- No restriction is set on what an effect may do. Everything upstream of `uiState` runs on the injected IO dispatcher (`ARCH-STATE-18`), so an effect never blocks the main thread. An exception that no coroutine caught is reported by the handler of `ARCH-STATE-19` and does not crash the app.

The reporter is `ErrorReporter` of the new module `:core:logging`, with one method, `suspend capture(throwable)` that never throws (Decided, owner, 2026-12-16). `reload()` is not part of LA: it arrives with the telemetry lot that needs it, stays in `ErrorReporter` and is implemented by `AppErrorReporter`. There is no no-op implementation. Every class of the app reports through `ErrorReporter`. `:app` binds one `AppErrorReporter(appInfo, analytics)` (`single<ErrorReporter> { AppErrorReporter(get(), getAll()) }`: Koin does not inject a `List` by itself, so `singleOf` is not used). It owns the choice of backends: in a debug build it calls `Log.e` itself (it is in `:app`, so no `logLocally` parameter) and gives the error to no backend, so that debugging spends no telemetry quota (owner, 2026-12-16, review thread); the local log is not telemetry and ignores the consent. In any other build it calls `capture` of every `Analytics` bound. `Analytics` is a second interface of `:core:logging` with the same `capture`: the telemetry SDK of T3 is one backend (`PostHogAnalytics`), and none is bound in LA. A backend is not an `ErrorReporter`. Whether the build is a debug build comes from `AppInfo.isDebug` (`:core:info`), implemented in `:app` by `AndroidAppInfo` from the debuggable flag (`FLAG_DEBUGGABLE`), so no `BuildConfig` is needed. Tests use a fake `ErrorReporter`, a fake `Analytics` and a fake `AppInfo`, because `android.util.Log` is not available on the JVM: the `Log.e` line is not tested on the JVM.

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
| What a failing reaction does | The effect is reported to `ErrorReporter`, no crash, the flow goes on. The source is not guarded: it never throws | Decided (owner, 2026-12-16; revised at the review of pull request 2) |
| Maximum duration of the gate | No timeout: gate flows come from persisted sources that always emit; synchronisation never gates | Decided (owner, 2026-12-16) |
| Does L4 need LA | No, L4 is independent of LA | Decided (owner, 2026-12-16) |
| `by viewModel()` against `ARCH-STATE-10` | Written as an exception, by design of the splash API | Decided (owner, 2026-12-16) |
| Effect cancelled by the 5-second stop | Each lot makes its critical effect consistent (for example `withContext(NonCancellable)`) | Decided (owner, 2026-12-16) |
| LA enum members; state emitted before the effect; reporter; test seam | `Loading` and `Main` (T2 adds `Welcome`); always after the effect, no helper with modes; `ErrorReporter` and `Analytics` in the new `:core:logging`, one `AppErrorReporter` in `:app`; none, `onEachReporting` is tested alone and each lot adds its reaction to `AppViewModelTest` | Decided (owner, 2026-12-16; revised at the review of pull request 2) |
| Shape of the helper (modes, order, cancellation) | None: a plain `onEach` that reports a failure, one mode (effect before the value) | Decided (owner, 2026-12-16, pull request 2) |
| The non-debug logger before `ErrorReporter` exists | `ErrorReporter` is created now in `:core:logging`; `AppErrorReporter` has no telemetry backend until T3 | Decided (owner, 2026-12-16, pull request 2) |
| The PostHog backend against `ErrorReporter` | `PostHogErrorReporter` is renamed `PostHogAnalytics` and implements the new `Analytics` interface of `:core:logging`, not `ErrorReporter`; every class of the app uses `ErrorReporter`, and `AppErrorReporter` dispatches to every bound `Analytics`. The telemetry documents are amended to say so | Decided (owner, 2026-12-16, pull request 2) |
| Does the local log of a debug build follow the consent | No: it is not telemetry | Decided (owner, 2026-12-16, pull request 2) |
| Does T2 need a `NoOpErrorReporter` | No: tests use a fake and `AppErrorReporter` is always bound | Decided (owner, 2026-12-16, pull request 2) |
| Where does the debug test come from, and the `Log.e` | `AppInfo.isDebug` (new `:core:info`, implemented in `:app`); `AppErrorReporter` calls `Log.e` itself, no `logLocally` parameter | Decided (owner, 2026-12-16, review threads) |
| `onEachReporting` placement | In `:core:logging`: it is generic | Decided (owner, 2026-12-16, review thread) |
| Dispatchers and uncaught exceptions of flows and coroutines | IO by default through an injected `AppDispatchers`, and a `CoroutineExceptionHandler` that reports to `ErrorReporter`: [ADR 0021](../decisions/0021-flows-run-on-io-and-uncaught-exceptions-are-reported.md), `ARCH-STATE-18` and `ARCH-STATE-19` | Decided (owner, 2026-12-16, review threads) |

### Hypotheses
- H1: with the keep condition reading `.value` and the first collection started by `AppRoute`, the splash is released with no visible empty frame between the splash and the shell, on API 26 and API 36. False if one run shows such a frame. Fallback if false: `MainActivity` also collects with `repeatOnLifecycle(STARTED)`; this goes to the owner before the lot continues and is recorded in ADR 0020.
- H2 and H3 (ordered effects, none cancelled; an effect that never returns does not delay the first state) are withdrawn. With the effect always before the value, an effect that never returns holds the splash by design: it must terminate (`PROD-7`), and the first lot with a reaction measures its own duration.
Measurement of H1 (`TEST-8`): cold start on an emulator pinned with `ANDROID_SERIAL` (never the owner's phone), one warm-up discarded, at least 10 runs per API level, `am start -S -W` `TotalTime`, median and p95, against the same measure on `v5` before LA; the frames are checked on a screen recording. "Emulator, indicative". No threshold is set: the owner judges the difference.

#### Result of pull request 3 (2026-12-16)
Status: the start time is measured; the frame check of H1 is **not done** (see below), so H1 is neither confirmed nor refuted.
- Method: debug APKs (same build type for both), `v5` after pull request 2 as the baseline (`MainActivity` without keep condition, `AppShell` shown directly) against the pull request 3 branch. `ANDROID_SERIAL=emulator-5554`, headless, software GPU, x86_64. Each series: one install, `am force-stop`, 2 or 3 s pause, `am start -S -W -n org.vndba.app/.MainActivity`, `TotalTime`; the first run of a series is discarded, then 12 runs. The percentile is the nearest rank on 12 runs, so the p95 is the second slowest run and says little. No other heavy process ran during a series.

| Device (emulator, indicative) | Build | Series | Median (ms) | p95 (ms) | Runs (ms) |
|---|---|---|---|---|---|
| API 36.1 (Pixel_10_Pro) | baseline | 1 | 1787.5 | 2266 | 1744, 1755, 1766, 1661, 1675, 1817, 1738, 1809, 1929, 2266, 1841, 1854 |
| API 36.1 | LA | 1 | 2042 | 2758 | 1877, 1939, 1904, 2114, 2038, 1983, 2091, 2758, 2046, 2052, 2624, 1920 |
| API 36.1 | baseline | 2 | 1942 | 2255 | 1951, 1820, 2040, 2022, 1907, 1843, 1959, 1871, 1933, 2086, 2255, 1797 |
| API 36.1 | LA | 2 | 1830 | 1926 | 1882, 1926, 1823, 1826, 1881, 1824, 1783, 1852, 1830, 1838, 1799, 1830 |
| API 26 (API26_default) | baseline | 1 | 1273.5 | 1816 | 1297, 1273, 1274, 1253, 1256, 1236, 1264, 1263, 1471, 1473, 1816, 1311 |
| API 26 | LA | 1 | 1530.5 | 1837 | 1483, 1400, 1393, 1485, 1454, 1702, 1794, 877, 1837, 1773, 1728, 1576 |

- Reading: on API 36.1 the two series disagree in sign (LA slower by 254.5 ms in series 1, faster by 112 ms in series 2), so the difference is inside the noise of the emulator. On API 26 the LA median is 257 ms above the baseline, in one series only, with a very noisy LA series (one run at 877 ms); a second series was not run. The owner judges (no threshold).
- Not done: the frame check. The agent has no tool that decodes a screen recording (no `ffmpeg`, no Python), so it could not look for an empty frame between the splash and the shell, on either API level. The question stays open: an empty frame is possible in the frame where the keep condition turns false before `AppShell` is composed. To do by the owner, or by a later run with a frame decoder; if a frame is empty, the fallback above applies and goes to the owner.
- The API 26 AVD held an old `org.vndba.app` 0.1.0 (a skeleton build from 2026-12-13, another signature); it was uninstalled to install the two builds. Nothing was run on a physical phone.

## Open points
- Where does `reload()` go? Decided by the owner on 2026-12-16: it stays in `ErrorReporter`, and `AppErrorReporter` implements it by calling the `reload()` that the same lot adds to `Analytics`. To write in the specification of that lot (T2 or T3).
- ADR 0015 and the telemetry documents say that `AppViewModel` "navigates to `WelcomeRoute`". ADR 0020 refines this to "the root state shows the welcome screen"; T2 aligns the telemetry documents.

## Acceptance criteria
- The splash stays until `uiState` is not `Loading`; the app never shows a frame that the first emission would replace (H1 measured).
- With no reaction, `uiState` is `Main` after the first collection and `Loading` before it.
- `onEachReporting`: the effect completes before the value goes downstream, and a pending effect holds the value; an effect that throws is reported and the next value is processed; a `CancellationException` is neither swallowed nor reported.
- The flows upstream of `uiState` run on the injected IO dispatcher, and an exception that no coroutine caught is reported through `ErrorReporter` and does not crash the app (`ARCH-STATE-18`, `ARCH-STATE-19`); the handler is tested with a failing `stateIn`.
- Rotation keeps the `AppViewModel` and does not show the splash again.
- `AppShell` and `AppNavigator` are unchanged; `MainActivity` has one keep-condition line and no other logic.
- `checkComposeStability --strict`, `checkModuleGraph`, the architecture tests, Spotless and Detekt pass.

## Tests required
JVM tests of `onEachReporting` and of the exception handler (in `:core:logging`), of `AppErrorReporter`, of the Koin binding of `Analytics` and of `AppViewModel` with fake flows, a fake `ErrorReporter` and test dispatchers, `runTest(UnconfinedTestDispatcher())` with `Dispatchers.setMain`, collected in `backgroundScope` (`TEST-3`); Turbine only where the order matters. A Koin test that `AppViewModel` resolves (`appModule`). A test that `uiState` is `Loading` before the first collection. A new guard, if any, has a faulty sample (`QUAL-7`). The cold-start measurement above, on the emulator.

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
2. State and reactions: `:core:logging`, `:core:info`, `AppDispatchers`, `AppUiState`, `AppScreen`, `AppViewModel`, `AppErrorReporter`, Koin bindings, tests, and the documents that the decisions of the review change (this specification, ADR 0020, ADR 0021, `ARCH-STATE-17` to `ARCH-STATE-19`, the telemetry documents).
3. Root and splash: `AppRoute`, `MainActivity`, the measurement of H1 and its result written in this file.
Each is reviewable alone. Order 1 to 3.

## Stop conditions
Stop and ask if: a module or library outside the list is needed; a rule would be broken (`ARCH-STATE-6` in particular); H1 fails; a flow of the gate does not come from a persisted source; `AppViewModel` would need a concrete reaction of another lot.

## Errata
- 2026-12-16, review of pull request 2 (owner): the helper with modes of the first version is replaced by `onEachReporting`; the effect is always before the value; the logger interface of `:app` is replaced by `ErrorReporter` in the new module `:core:logging` and one `AppErrorReporter`; the rule "a throwing source opens the gate with its default" is removed. `Modules touched` was `:app` only and now adds `:core:logging`.
- 2026-12-16, review threads of pull request 164 (owner): `onEachReporting` moves from `:app` to `:core:logging`; `Analytics` (backend interface) is added and `PostHogErrorReporter` is renamed `PostHogAnalytics`; `AppInfo` in the new `:core:info` replaces the `isDebug` parameter and `Log.e` is called by `AppErrorReporter` itself; `NoOpErrorReporter` is dropped; the local log ignores the consent; flows run on the injected IO dispatcher and uncaught exceptions are reported ([ADR 0021](../decisions/0021-flows-run-on-io-and-uncaught-exceptions-are-reported.md)). `Modules touched` now adds `:core:info` and `:core:common`.
