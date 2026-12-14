# Telemetry lot 3: PostHog adapter: init, context, preferences, crash

Purpose: specify the PostHog adapter behind `ErrorReporter`: initialisation after consent, device context, preference storage, masking filter and crash recovery.
Status: draft for 5.0.0, last reviewed 2026-12-14

Translation of the French "Lot 3" specification. See the [foundation](00-foundation.md) for the shared decisions, vocabulary and invariants. On the roadmap this lot is T3.

## In brief

Goal: plug the PostHog core 7.4.4 behind `ErrorReporter` with the project code `PhContext`, `PhPrefs`, `Tracking` and `PhBeforeSend`, so that a crash or a captured error arrives masked, limited in volume and only after consent. This lot **does not deliver** the stopping of the SDK (lot 4) nor the remote config (lot 5): until lot 4 is merged, `setConsent(false)` only persists the refusal.

## Position

- **Branch**: `telemetry/lot-3-posthog-adapter`.
- **Depends on**: lots 1 and 2 merged.
- **Unblocks**: lots 4, 5 and 6.
- **Risk**: high (the biggest lot). The interfaces `PostHogContext` and `PostHogPreferences` are `@PostHogInternal`, without a stability guarantee: version 7.4.4 is pinned. The exact names of types and parameters of the core are read at compilation.

> Conformance: the roadmap says T3 needs L1 and L2 and does not mention lots 1 and 2 (CN-C05). Gate G4 (upload under OkHttp 5.5.1) can only be checked here, where PostHog first runs (CN-C04, CN-C05).

## Consumes

Links to the "Exposes" sections of the source lots (the lot docs are listed in the [README](README.md)).

| Source lot | Contract | Section |
| --- | --- | --- |
| Lot 1 | `PhScrub.exceptionList`, `PhThrottle.allow`, `PhThrottle.fingerprint` | [Lot 1, "Exposes"](lot-1.md#exposes) |
| Lot 2 | `Consent`, `ConsentState`, `ErrorReporter`, `ConsentStore` | [Lot 2, "Exposes"](lot-2.md#exposes) |
| Foundation | reference PostHog configuration, global parameters, I1, I3 to I5, I7, I9 | [Foundation, "Cross-cutting model"](00-foundation.md#cross-cutting-model) |

## Exposes

Module `:core:logging-posthog` (the only module that depends on `com.posthog:posthog:7.4.4`).

```kotlin
interface TelemetrySettings {            // read at every event; lot 5 provides the remote implementation
    val errorSampleRate: Double           // 0.0..1.0
    val maxMessageChars: Int              // 50..1000
}
object DefaultTelemetrySettings : TelemetrySettings   // 1.0 and 300

class PostHogErrorReporter(
    app: Application, token: String, host: String,
    state: ConsentState, debug: Boolean,
    settings: TelemetrySettings = DefaultTelemetrySettings,
    onEnabled: () -> Unit = {},          // called after every successful enable() (lot 5 plugs the remote config here)
) : ErrorReporter {                       // available = token.isNotBlank()
    // startIfAllowed(), setConsent(true), capture(): see Specification
}

internal class Tracking(app: Application, token: String, host: String, settings: TelemetrySettings) {
    val isEnabled: Boolean
    fun enable()                          // idempotent, blocking, off the main thread
    fun crashHandlerInstalled(): Boolean  // diagnostic only
    // disable(): lot 4
}
internal class PhContext(app: Application) : PostHogContext
internal class PhPrefs(app: Application, token: String, config: PostHogConfig) : PostHogPreferences
internal class PhBeforeSend(throttle: PhThrottle, settings: TelemetrySettings) : PostHogBeforeSend
```

Guarantees offered to lots 4, 5 and 6: after `enable()`, `PostHog.setup` has been called exactly once and `isEnabled == true`; `PhPrefs` persists Map and List (needed by lot 5); only filtered `$exception` events leave the device (I3, I4).

> Conformance: `TelemetrySettings` and `PostHogErrorReporter` are generic; the VNDBA-specific implementation of lot 5 cannot live in the same module (CN-C01).

## Specification

### Start and consent (I1, I9)

1. `startIfAllowed()`: if `debug` → nothing (I9); if `consent != GRANTED` → nothing (I1); otherwise `Tracking.enable()` on a background thread named `ph-start`. The call from `Application.onCreate` is as early as possible, before the other initialisations. A crash in the first hundreds of ms may therefore escape capture: accepted (**proposal**; if `enable` takes less than 50 ms on a real device, lot 6 switches to synchronous).
2. `setConsent(true)`: `state.set(true)`, then `Tracking.enable()` on `Dispatchers.Default`. `capture` is effective only after `enable`.
3. `setConsent(false)`: `state.set(false)` only (the stopping is in lot 4).
4. `capture(t)`: if `!isEnabled` → nothing. Otherwise `PostHog.captureException(t)` (signature to confirm by compilation; failing that `PostHog.capture("\$exception", properties)` in the validated `$exception_list` format). Any exception is swallowed: `capture` never throws.

### `Tracking.enable()`

Under a lock. If already active → nothing. Otherwise: build the configuration of the foundation ("Reference PostHog configuration"), `PostHog.setup(config)`, `PostHog.optIn()`, then `PostHog.flush()` to send a crash left on disk by the previous launch. Without this `flush`, recovery takes 30.5 to 30.9 s; with it, ≈ 0.55 to 1.2 s after `setup`. The "core" installs its own crash handler (`autoCapture = true`) by chaining the old one; it writes the fatal event to disk synchronously then starts a send. **No custom handler** (Q5).

### `PhContext`

Four properties, nothing more: `$app_version` (versionName), `$os_version`, `$device_model` (static) and `$locale` (dynamic, re-read at every event). `getSdkInfo` returns the core's default `$lib` and `$lib_version` (Q9). No advertising identifier, no network, no screen.

### `PhPrefs`

- SharedPreferences named `ph-<token>`. Scalars stored natively.
- `Map` and `List` (flags, payloads) stored as JSON through the config serializer (`config.serializer`, `@PostHogInternal`); the keys concerned are listed in a `stringifiedKeys` set that is itself persisted. Without this, flags and payload are lost after an offline relaunch.
- `getAll()` does not return the keys of `PostHogPreferences.ALL_INTERNAL_KEYS`.
- All methods are thread-safe; `clear(except)` keeps `stringifiedKeys` consistent.

### `PhBeforeSend` (I3, I4, I7)

For each event, in order:

1. If the name is not `$exception` → drop (return `null`).
2. Replace `properties["$exception_list"]` with `PhScrub.exceptionList(list, settings.maxMessageChars)`.
3. `fatal` = `$exception_level == "fatal"`, or failing that `mechanism.handled == false` of the first entry.
4. `fingerprint` = `PhThrottle.fingerprint(type of the 1st entry, first 5 in_app frames "module.function:lineno")`.
5. `PhThrottle.allow(fingerprint, fatal, settings.errorSampleRate)` false → drop.
6. Any exception in these steps → drop the event (**closed by default**, never send an unfiltered message).

### Core parameters not to change

`flushAt` 20, `maxBatchSize` 50, `maxQueueSize` 1000, `flushIntervalSeconds` 30; default `$lib`; no `identify`, no groups.

## Steps

1. Create `:core:logging-posthog` (depends on `:core:logging`). Add `com.posthog:posthog:7.4.4` to the version catalog, **without** `posthog-android`. In tests: Robolectric and `okhttp3:mockwebserver` 4.12.1.
2. Check the dependency tree (`dependencies`): exactly the 8 artifacts of the foundation, no `androidx.*` added by PostHog, no `.so`.
3. Read the exact names in the PostHog API: constructor of `PostHogConfig`, `PersonProfiles`, `PostHogBeforeSend`, `PostHogEvent`, methods of `PostHogContext` and `PostHogPreferences`, `captureException`. Note any difference with this doc in "Corrections made".
4. `PhContext`, then `PhPrefs` (full JSON version from the start), skeletons in the "References" tab.
5. `PhBeforeSend` with the order of the six steps.
6. `Tracking.enable()` (reference config, `setup`, `optIn`, `flush`) and `crashHandlerInstalled()`.
7. `PostHogErrorReporter`: `startIfAllowed`, `setConsent`, `capture`, `available`; call `onEnabled()` after every successful `enable()` (no effect by default).
8. DI: in release with a token, bind `PostHogErrorReporter` in place of `NoOpErrorReporter`; versioned constant `BuildConfig.POSTHOG_TOKEN` (public token, decided; empty = `NoOp`, Q22); fixed `POSTHOG_HOST`.
9. Tests (below). The bench tests of the prototypes (relaunch after crash, offline relaunch, handler detection) become tests of the repository.
10. Lot status in the [README](README.md).

> Conformance: steps 1 and 2 expect OkHttp 4.12.1 and `mockwebserver` 4.12.1; the project resolves OkHttp to 5.5.1 and uses `mockwebserver3` 5.5.1 (CN-C04, CN-C13).

## Tests

Robolectric + `MockWebServer` (test host = the local relay). Process death is simulated by recreating `Tracking` on the same folder, as in the prototypes.

| Test | Verifies | Invariant |
| --- | --- | --- |
| `NoConsent` | consent `UNKNOWN` or `DENIED`: 0 requests, 0 `ph-queue` folder, 0 `ph-*.xml` after `startIfAllowed()` | I1 |
| `EnableOnce` | `enable()` twice: a single `GET /array/<token>/config` | I1 |
| `DebugNever` | `debug = true`: no `setup` | I9 |
| `CaptureScrubbed` | `capture` of an exception whose message contains an e-mail and a token: 1 `POST /i/v1/analytics/events`, gzip, `Authorization: Bearer <token>`, value masked in the whole cause chain | I3, I7 |
| `OnlyExceptions` | a forced `capture("other")` and a `$feature_flag_called` do not leave | I4 |
| `CrashRecovery` | simulated crash: `fatal` event on disk, 0 received before the "death"; relaunch + `flush()`: 1 `$exception`, same `distinct_id`; 18 repetitions out of 18 | I5 |
| `CrashOffline` | relaunch without network then with: sent once, never twice | I5 |
| `Throttle` | 30 non-fatal errors with the same fingerprint: 2 sent; 1 fatal always passes | Q15 |
| `FailClosed` | `PhScrub` forced to throw: the event is dropped, nothing leaves | I3 |
| `PrefsRoundTrip` | scalars, `Map` and `List` survive a relaunch; `getAll()` hides `ALL_INTERNAL_KEYS` | - |
| `ContextProps` | exactly `$app_version`, `$os_version`, `$device_model`, `$locale` (+ `$lib`, `$lib_version`) | I4 |
| `HandlerDetection` | `crashHandlerInstalled()` true after `enable()`; false if another handler is installed on top (known case) | - |

| Edge case | Expected behaviour |
| --- | --- |
| Crash before the end of `enable()` | not captured (accepted) |
| Empty token | `available = false`, `setup` never called |
| Consent granted during a session | `enable()` starts the SDK, `capture` becomes effective |
| Network cut at `setup` | `config` fails without an exception; the event stays in the queue |
| Queue at 1000 events | the core ignores the next one (core behaviour, no custom handling) |
| `capture(null-message)` | `null` message kept `null` |
| Two crash handlers from other libraries | the core chains them; the installation order is not guaranteed |

## Acceptance measurement and criteria

**Measurement to replay** (outside the repository, results copied into the PR; reference values in the "References" tab): 18 cycles of crash then relaunch with `flush()`; one relaunch without `flush()` to confirm the 30 s delay; a timed `enable()`. A time difference is reported, not "corrected". The tests run on Robolectric/JVM: the measurement on a real device is in lot 6.

Criteria:

- All the tests above green; build, lint and tests of the repository green.
- Dependency tree: 8 expected artifacts (verified by script).
- Text search: no `com.posthog.android` import; `com.posthog` imported only in `:core:logging-posthog`.
- `CrashRecovery`: 18/18; delay after `setup` of the same order as the reference (< 5 s; reference 0.55-1.2 s).
- `enable()` under Robolectric: reference 0.6 s; report anything > 2 s.
- To confirm by measurement in lot 6: duration of `enable()` on a real device (decides sync or background), real crash.

> Conformance: a real device is not available (CN-C09).

## Corrections made

No correction made so far. One line per correction: what, why, evidence, lots impacted.

### Open points

Ambiguities and gaps of the original, copied without resolution:

- The exact names of types and parameters of the core API, and the signature of `captureException`, are read at compilation; the fallback is `PostHog.capture("$exception", properties)`.
- Whether a crash in the first hundreds of ms is acceptable is a **proposal**; the decision between synchronous and background `enable()` depends on a real-device measurement in lot 6.
- The skeletons of `PhContext` and `PhPrefs` and the reference values are in the "References" tab, which was not provided with the translated export.
- The original does not say how a shared `OkHttpClient` is given to PostHog, if at all.
- The original does not say who calls `ErrorReporter.capture` for non-fatal errors.
