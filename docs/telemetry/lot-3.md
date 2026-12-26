# Telemetry lot 3 (T3): PostHog adapter, crash capture

Purpose: specify the PostHog implementation of `ErrorReporter`: start after consent, device context, masking filter, crash recovery and the named `OkHttpClient`.
Status: Superseded by [LT](../specs/LT/README.md) on 2026-12-26. Kept because the specifications of earlier lots link to it.

## Identification
- Needs: T1, T2 and L2 (the `:core:network` factory of `OkHttpClient`). Base: `v5`.
- Consumes: [lot 1](lot-1.md#exposes) (`PhScrub.exceptionList`, `PhThrottle.allow`, `PhThrottle.fingerprint`), [lot 2](lot-2.md#exposes) (`ErrorReporter`, the use case), and the [reference configuration](00-foundation.md#reference-posthog-configuration) of the foundation.
- Exposes: `PostHogAnalytics`, `TelemetrySettings` (the single source of the values the reporter reads) and its implementation `AppTelemetrySettings`, which lot 5 completes.
- Risk: high, the biggest lot. `PostHogContext` and `PostHogConfig.httpClient` are `@PostHogInternal`, without a stability guarantee: the version stays 7.4.4. The exact names of the types and parameters of the core are read at compilation.

## Scope
In: the PostHog dependency, `PostHogAnalytics` (start, capture), `PhContext`, `PhBeforeSend`, the named `OkHttpClient` of PostHog, the token constant, the use of the stable identifier, the Koin binding, the check of gate G4.
Out: the stop of the SDK (lot 4: until it is merged, `reload()` with a refused consent does nothing more than leave `capture` a no-op, because the consent is already persisted), the remote configuration (lot 5: until it is merged, `AppTelemetrySettings` returns the defaults for the two remote values), the F-Droid delivery (lot 6).

## Modules touched
`:core:logging-posthog` (new; the only module that depends on `com.posthog:posthog:7.4.4`; depends on `:core:logging` and `:core:network`), `:core:logging` (changed: `TelemetrySettings`), `:data:telemetry` (new: `TelemetryIdRepository`, `TelemetryIdDataSource`), `:domain:telemetry` (changed: `AppTelemetrySettings`), `:app` (the token constant, Koin binding). Edges: `:domain:telemetry` to `:data:consent`, `:data:telemetry` and `:core:logging`; `:core:logging-posthog` to `:core:logging` and `:core:network`, and to nothing else (it knows neither `:data` nor `:domain`). Checked against `ARCH-DEP-1`, `ARCH-DEP-3` and `ARCH-DEP-5`.

## Rules applied
`TEL-1`, `TEL-2`, `TEL-3`, `TEL-5`, `TEL-6`, `TEL-9`, `TEL-10`, `TEL-12`, `TEL-15`, `TEL-17`; `DEPS-8`, `BUILD-6`; `SEC-2`.

## Exposes
```kotlin
// :core:logging (generic: no VNDBA name, no dependency on :data or :domain)
interface TelemetrySettings {            // read at every use, never copied by the reporter
    suspend fun isConsentGranted(): Boolean
    suspend fun errorSampleRate(): Double     // 0.0..1.0
    suspend fun maxMessageChars(): Int        // 50..1000
    suspend fun anonymousId(): UUID           // read at the start of the SDK
}

// :domain:telemetry
class AppTelemetrySettings(
    consentRepository: ConsentRepository,
    telemetryIdRepository: TelemetryIdRepository,
) : TelemetrySettings {
    override suspend fun isConsentGranted() = consentRepository.isGranted()
    override suspend fun anonymousId() = telemetryIdRepository.getOrCreate()
    override suspend fun errorSampleRate() = DEFAULT_ERROR_SAMPLE_RATE   // lot 5: remote value
    override suspend fun maxMessageChars() = DEFAULT_MAX_MESSAGE_CHARS   // lot 5: remote value
}
// Koin: factoryOf(::AppTelemetrySettings) bind TelemetrySettings::class

// :core:logging-posthog
class PostHogAnalytics(
    app: Application, token: String, host: String,
    httpClient: OkHttpClient,            // the named singleton of PostHog
    settings: TelemetrySettings,
) : Analytics   // a backend gathered by AppErrorReporter (:app); not an ErrorReporter (ADR 0020)

internal class PhContext(app: Application) : PostHogContext
internal class PhBeforeSend(throttle: PhThrottle, settings: TelemetrySettings) : PostHogBeforeSend
```

Guarantees given to lots 4 to 6: after `reload()` with a granted consent the SDK has been set up exactly once; only filtered `$exception` events leave the device (`TEL-I3`, `TEL-I4`); the data written to disk is only the queue under `noBackupFilesDir` (`TEL-I11`).

`TelemetrySettings` is the single source of truth of every parameter the reporter reads. The reporter keeps no copy and no consent of its own: it calls `settings.isConsentGranted()`, `settings.errorSampleRate()`, `settings.maxMessageChars()` and `settings.anonymousId()` when it needs them, so it always sees the latest value. The interface lives in `:core:logging`, which keeps the module generic; the repositories that feed it are known only to `AppTelemetrySettings` in `:domain:telemetry` (Status: Decided in review).

Every read is a `suspend` function, and so is every caller (Decided in review). Nothing here blocks the startup: the whole reporter is started and called asynchronously. No repository holds a coroutine scope or a copy of a value.
- `isConsentGranted()`: `ConsentRepository.isGranted()` (lot 2), one read of the stored consent. `UNKNOWN`, `DENIED` or an unreadable file give `false`: closed by default.
- `errorSampleRate()`, `maxMessageChars()`: lot 5 reads the values cached by `RemoteConfigRepository`. Until lot 5, they return two constants, `DEFAULT_ERROR_SAMPLE_RATE` (1.0) and `DEFAULT_MAX_MESSAGE_CHARS` (300), which lot 5 moves to `:data:config`.
- `anonymousId()`: `TelemetryIdRepository.getOrCreate()`, which reads the DataStore and generates the identifier on the first call.
- The only synchronous caller is `PhBeforeSend`, because the SDK callback is not `suspend`: it reads the settings with `runBlocking` on the thread of the SDK (see its section and the open points).

## Specification

### Start and consent (`TEL-I1`)
1. `reload()`: reads `settings.isConsentGranted()`. If it is `true` and the SDK is not set up yet, runs the start on `Dispatchers.Default` (the function is `suspend`). The start is idempotent and under a lock: a second call does nothing.
2. `reload()` with a consent that is not granted: the stop of the SDK is lot 4. The consent is already persisted when the use case runs, so `capture` is already a no-op.
3. `capture(t)` (`suspend`): if `settings.isConsentGranted()` is `false` or the SDK is not set up, nothing. Otherwise `PostHog.captureException(t)` (the signature is confirmed by compilation; failing that `PostHog.capture("$exception", properties)` with the `$exception_list` format). Any exception is swallowed: `capture` never throws.
4. The start happens when `AppViewModel` calls the use case after the first emission of the consent, not in `Application.onCreate`. A crash before that point escapes the capture: accepted (`PROD-7`).

### The start
Under a lock, if not already set up: build the configuration of the foundation, `PostHog.setup(config)`, then `PostHog.flush()` to send a crash left on disk by the previous process. Before building the configuration, the stable identifier is read with `settings.anonymousId()` and given to the SDK. The SDK installs its own crash handler (`autoCapture = true` in release), chains the old one, writes the fatal event to disk synchronously, then starts a send. There is no custom handler (`TEL-6`).

### HTTP client (`TEL-9`)
`config.httpClient` receives the named `OkHttpClient` of PostHog, defined in the Koin module of `:core:logging-posthog` and built with the factory of `:core:network` ([ADR 0016](../decisions/0016-one-okhttpclient-per-library.md)). It carries no `Authorization` header and no VNDB logic. The SDK adds its own `Authorization: Bearer <token>` to its own requests.

### Token and debug builds (`TEL-1`, `TEL-10`, `TEL-I9`)
`POSTHOG_TOKEN` is one constant, the same in debug and release. A debug build sets `autoCapture = false`: the SDK installs no crash handler, and `AppErrorReporter` gives no error to `PostHogAnalytics`, so a debug build sends nothing. A release build enables everything. The token is public.

### `PhContext`
Four properties and nothing more: `$app_version` (versionName), `$os_version`, `$device_model` (static) and `$locale` (dynamic, re-read at every event). `getSdkInfo` returns the default `$lib` and `$lib_version` of the core. No advertising identifier, no network, no screen.

### Preferences
The project does not implement `PostHogPreferences`: the SDK uses its in-memory default (see [Local storage](00-foundation.md#local-storage)). The `deviceId`, the opt-out flag and the flag cache of the SDK are lost at the death of the process, on purpose (the project keeps its own flag cache in `:data:config`, lot 5). The stable anonymous identifier is the only identity that survives, and it comes from `settings.anonymousId`, that is `TelemetryIdRepository` (`:data:telemetry`, new in this lot).

### `PhBeforeSend` (`TEL-I3`, `TEL-I4`, `TEL-I7`)
For each event, in order:
0. Read `settings.isConsentGranted()`, `settings.maxMessageChars()` and `settings.errorSampleRate()` once, in one `runBlocking` on the thread of the SDK (the callback is not `suspend`; this is the only `runBlocking` of the telemetry). If the consent is not granted, drop the event (second line of defence behind the check of `capture`).
1. If the name is not `$exception`, drop it (return `null`).
2. Replace `properties["$exception_list"]` with `PhScrub.exceptionList(list, maxMessageChars)`.
3. `fatal` is `$exception_level == "fatal"`, or failing that `mechanism.handled == false` of the first entry.
4. `fingerprint` is `PhThrottle.fingerprint(type of the first entry, first 5 in_app frames "module.function:lineno")`.
5. If `PhThrottle.allow(fingerprint, fatal, errorSampleRate)` is false, drop it.
6. Any exception in these steps drops the event: closed by default, an unfiltered message never leaves.

### Parameters not to change
`flushAt` 20, `maxBatchSize` 50, `maxQueueSize` 1000, `flushIntervalSeconds` 30; default `$lib`; no `identify`, no groups.

## Steps
1. Add `com.posthog:posthog:7.4.4` to the version catalog (`BUILD-6`), without `posthog-android`. Add the dependency to `:core:logging-posthog` only.
2. Check the dependency tree: the artifacts of the foundation, no `androidx.*` added by PostHog, no `.so`.
3. Read the exact names in the 7.4.4 API: the constructor of `PostHogConfig`, `PersonProfiles`, `httpClient`, `PostHogBeforeSend`, `PostHogContext`, `captureException`. Record any difference with this document as an erratum of the lot specification.
4. `PhContext`, then `PhBeforeSend` with the order of the six steps.
5. `TelemetrySettings` in `:core:logging`; `AppTelemetrySettings` in `:domain:telemetry` with the Koin binding; `TelemetryIdRepository` in `:data:telemetry`; `ConsentRepository.isGranted()` (lot 2, `suspend`) if it is not there yet; `TelemetryIdRepository.getOrCreate()` is `suspend` too.
6. `PostHogAnalytics`: locked idempotent start, `capture`, both reading `settings`.
7. The named `OkHttpClient` in the Koin module of `:core:logging-posthog`; the token constant; the Koin binding of the reporter.
8. Tests below. Check gate G4 with the upload test.

## Tests
JVM tests with `mockwebserver3` 5.5.1 as the relay (`QUAL-8`). Robolectric only where the SDK needs an `Application` (`QUAL-8`: "only when justified"). Process death is simulated by recreating the reporter on the same queue folder.

| Test | Verifies | Invariant |
|---|---|---|
| `NoConsent` | `settings.isConsentGranted()` is `false` and `reload()` is never called: 0 requests, no queue folder; a `capture` does nothing | `TEL-I1` |
| `ConsentRead` | the fake `settings.isConsentGranted()` goes from `true` to `false` between two `capture` calls: the second one does nothing, with no call to `reload()`; `PhBeforeSend` also drops an event while it is `false` | `TEL-I1` |
| `SettingsRead` | the fake `settings` changes `maxMessageChars` and `errorSampleRate` between two events: the second event uses the new values | - |
| `StartOnce` | `reload()` with a granted consent, twice: one `GET /array/<token>/config` | `TEL-I1` |
| `CaptureScrubbed` | `capture` of an exception whose message holds an e-mail and a token: one gzip `POST` with `Authorization: Bearer <token>`, value masked in the whole cause chain | `TEL-I3`, `TEL-I7` |
| `OnlyExceptions` | a forced `capture("other")` and a `$feature_flag_called` do not leave | `TEL-I4` |
| `CrashRecovery` | simulated crash: fatal event on disk, nothing received before the "death"; new start and `flush()`: one `$exception`; repeated 18 times | `TEL-I5` |
| `CrashOffline` | start without network then with: sent once, never twice | `TEL-I5` |
| `Throttle` | 30 non-fatal errors with the same fingerprint: 2 sent; a fatal always passes | `TEL-12` |
| `FailClosed` | `PhScrub` forced to throw: the event is dropped, nothing leaves | `TEL-I3` |
| `ContextProps` | exactly `$app_version`, `$os_version`, `$device_model`, `$locale` (plus `$lib`, `$lib_version`) | `TEL-I4` |
| `NamedClient` | the requests go through the named client of PostHog, not through the Ktor or Coil clients | `TEL-9` |
| `QueueLocation` | every file written by the SDK is under `noBackupFilesDir` | `TEL-I11` |
| `DebugNoHandler` | a debug build sets `autoCapture = false`; a release build sets it to `true`; the token is the same | `TEL-I9` |
| `StableId` | two starts give the same anonymous identifier; it is `settings.anonymousId()`, that is the one of `TelemetryIdRepository`, which also gives the same value after a refusal and a new consent | `TEL-15` |
| `AppTelemetrySettings` | `consent` follows `ConsentRepository`, `anonymousId` follows `TelemetryIdRepository`; before the first emission of the consent `consent` is `false` | `TEL-I1` |
| `HandlerDetection` | the SDK crash handler is installed after the start; the previous handler is still called | `TEL-6` |

| Edge case | Expected behaviour |
|---|---|
| Crash before the end of the start | not captured (accepted) |
| Consent granted during a session | the start runs, `capture` becomes effective |
| Network cut at `setup` | `config` fails without an exception; the event stays in the queue |
| Queue at 1000 events | the core ignores the next one (core behaviour) |
| `capture` of a throwable with a `null` message | message kept `null` |
| Two crash handlers from other libraries | the core chains them; the installation order is not guaranteed |

## Acceptance criteria
- The tests above pass, with the build and the guards of the repository.
- Dependency tree as expected; text search: no `com.posthog.android` import, and `com.posthog` imported only in `:core:logging-posthog`.
- `CrashRecovery`: 18 of 18, with a delay after `setup` of the same order as the reference (below 5 s; reference 0.55 to 1.2 s, JVM).
- Gate G4: an event upload through the PostHog `OkHttpClient` (OkHttp 5.5.1) reaches the relay. Fallback: pin OkHttp 4.12.1 and record a decision record.
- Measurements are reported with the unit and "emulator, indicative" when taken on an emulator (`ROAD-6`).

## Open points
- The exact names of the 7.4.4 API and the signature of `captureException`: read at compilation (step 3).
- The exact option of the 7.4.4 API that supplies the anonymous identifier (`getAnonymousId`, `reuseAnonymousId`): read at compilation.
- Which thread runs `PhBeforeSend`, and therefore its `runBlocking`: the SDK executor, or the thread that raises the event (for a fatal event, possibly the crashing thread). To read in the 7.4.4 core at compilation. If it can be the main thread, the three values are read at `capture` time and attached to the event instead.
- Whether a debug build still sends non-fatal errors given to `capture` while the crash autocapture is off: answered by the owner on 2026-12-16 (lot LA): no, `AppErrorReporter` does not give them to `PostHogAnalytics` in a debug build. `TEL-1`, `TEL-I9` and the section "Token and debug builds" are aligned with that answer.
- Who calls `ErrorReporter.capture` for non-fatal errors (the VNDB client error mapping, `API-CLI-13`): to specify when the first caller exists.
