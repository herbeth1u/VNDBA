# Telemetry lot 3 (T3): PostHog adapter, crash capture

Purpose: specify the PostHog implementation of `ErrorReporter`: start after consent, device context, masking filter, crash recovery and the named `OkHttpClient`.
Status: draft for 5.0.0, last reviewed 2026-12-14

## Identification
- Needs: T1, T2 and L2 (the `:core:network` factory of `OkHttpClient`). Base: `v5`.
- Consumes: [lot 1](lot-1.md#exposes) (`PhScrub.exceptionList`, `PhThrottle.allow`, `PhThrottle.fingerprint`), [lot 2](lot-2.md#exposes) (`ErrorReporter`, the use case), and the [reference configuration](00-foundation.md#reference-posthog-configuration) of the foundation.
- Exposes: `PostHogErrorReporter`, `TelemetrySettings` and the generic feature-flag reader that lot 5 plugs into.
- Risk: high, the biggest lot. `PostHogContext` and `PostHogConfig.httpClient` are `@PostHogInternal`, without a stability guarantee: the version stays 7.4.4. The exact names of the types and parameters of the core are read at compilation.

## Scope
In: the PostHog dependency, `PostHogErrorReporter` (start, capture), `PhContext`, `PhBeforeSend`, the named `OkHttpClient` of PostHog, the token constant, the use of the stable identifier, the Koin binding, the check of gate G4.
Out: the stop of the SDK (lot 4: until it is merged, `setConsent(false)` only records that the local consent is `false`), the remote configuration (lot 5), the F-Droid delivery (lot 6).

## Modules touched
`:core:logging-posthog` (new; the only module that depends on `com.posthog:posthog:7.4.4`; depends on `:core:logging` and `:core:network`), `:app` (the token constant, Koin binding). Edges checked against `ARCH-DEP-1`.

## Rules applied
`TEL-1`, `TEL-2`, `TEL-3`, `TEL-5`, `TEL-6`, `TEL-9`, `TEL-10`, `TEL-12`, `TEL-15`; `DEPS-8`, `BUILD-6`; `SEC-2`.

## Exposes
```kotlin
interface TelemetrySettings {            // read at every event; lot 5 provides the remote implementation
    val errorSampleRate: Double           // 0.0..1.0
    val maxMessageChars: Int              // 50..1000
}
object DefaultTelemetrySettings : TelemetrySettings   // 1.0 and 300

class PostHogErrorReporter(
    app: Application, token: String, host: String,
    httpClient: OkHttpClient,            // the named singleton of PostHog
    anonymousId: suspend () -> UUID,     // TelemetryIdRepository.getOrCreate, wired in Koin
    clearAnonymousId: suspend () -> Unit,// TelemetryIdRepository.clear (lot 4)
    settings: TelemetrySettings = DefaultTelemetrySettings,
) : ErrorReporter {
    // local consent, set by setConsent(); see Specification
}

internal class PhContext(app: Application) : PostHogContext
internal class PhBeforeSend(throttle: PhThrottle, settings: TelemetrySettings) : PostHogBeforeSend
```

Guarantees given to lots 4 to 6: after `setConsent(true)` the SDK has been set up exactly once; only filtered `$exception` events leave the device (`TEL-I3`, `TEL-I4`); the data written to disk is only the queue under `noBackupFilesDir` (`TEL-I11`).

`PostHogErrorReporter` takes no consent object as a constructor parameter. It declares its own local consent, a field updated by the public `setConsent`.

## Specification

### Start and consent (`TEL-I1`)
1. `setConsent(true)`: sets the local consent to `true`. If the SDK is not set up yet, runs the start on `Dispatchers.Default` (the function is `suspend`). The start is idempotent and under a lock: a second call does nothing.
2. `setConsent(false)`: sets the local consent to `false`. The stop of the SDK is lot 4.
3. `capture(t)`: if the local consent is `false` or the SDK is not set up, nothing. Otherwise `PostHog.captureException(t)` (the signature is confirmed by compilation; failing that `PostHog.capture("$exception", properties)` with the `$exception_list` format). Any exception is swallowed: `capture` never throws.
4. The start happens when `AppViewModel` calls the use case after the first emission of the consent, not in `Application.onCreate`. A crash before that point escapes the capture: accepted (`PROD-7`).

### The start
Under a lock, if not already set up: build the configuration of the foundation, `PostHog.setup(config)`, then `PostHog.flush()` to send a crash left on disk by the previous process. Before building the configuration, the stable identifier is read with `anonymousId()` and given to the SDK. The SDK installs its own crash handler (`autoCapture = true` in release), chains the old one, writes the fatal event to disk synchronously, then starts a send. There is no custom handler (`TEL-6`).

### HTTP client (`TEL-9`)
`config.httpClient` receives the named `OkHttpClient` of PostHog, defined in the Koin module of `:core:logging` and built with the factory of `:core:network` ([ADR 0016](../decisions/0016-one-okhttpclient-per-library.md)). It carries no `Authorization` header and no VNDB logic. The SDK adds its own `Authorization: Bearer <token>` to its own requests.

### Token and debug builds (`TEL-1`, `TEL-10`, `TEL-I9`)
`POSTHOG_TOKEN` is one constant, the same in debug and release. A debug build sets `autoCapture = false`: the SDK installs no crash handler. A release build enables everything. The token is public. An empty token binds `NoOpErrorReporter` and `setup` is never called.

### `PhContext`
Four properties and nothing more: `$app_version` (versionName), `$os_version`, `$device_model` (static) and `$locale` (dynamic, re-read at every event). `getSdkInfo` returns the default `$lib` and `$lib_version` of the core. No advertising identifier, no network, no screen.

### Preferences
The project does not implement `PostHogPreferences`: the SDK uses its in-memory default (see [Local storage](00-foundation.md#local-storage)). The `deviceId`, the opt-out flag and the flag cache are lost at the death of the process, on purpose. The stable anonymous identifier is the only identity that survives, and it is supplied by `TelemetryIdRepository`.

### `PhBeforeSend` (`TEL-I3`, `TEL-I4`, `TEL-I7`)
For each event, in order:
1. If the name is not `$exception`, drop it (return `null`).
2. Replace `properties["$exception_list"]` with `PhScrub.exceptionList(list, settings.maxMessageChars)`.
3. `fatal` is `$exception_level == "fatal"`, or failing that `mechanism.handled == false` of the first entry.
4. `fingerprint` is `PhThrottle.fingerprint(type of the first entry, first 5 in_app frames "module.function:lineno")`.
5. If `PhThrottle.allow(fingerprint, fatal, settings.errorSampleRate)` is false, drop it.
6. Any exception in these steps drops the event: closed by default, an unfiltered message never leaves.

### Parameters not to change
`flushAt` 20, `maxBatchSize` 50, `maxQueueSize` 1000, `flushIntervalSeconds` 30; default `$lib`; no `identify`, no groups.

## Steps
1. Add `com.posthog:posthog:7.4.4` to the version catalog (`BUILD-6`), without `posthog-android`. Add the dependency to `:core:logging` only.
2. Check the dependency tree: the artifacts of the foundation, no `androidx.*` added by PostHog, no `.so`.
3. Read the exact names in the 7.4.4 API: the constructor of `PostHogConfig`, `PersonProfiles`, `httpClient`, `PostHogBeforeSend`, `PostHogContext`, `captureException`. Record any difference with this document as an erratum of the lot specification.
4. `PhContext`, then `PhBeforeSend` with the order of the six steps.
5. `PostHogErrorReporter`: local consent, locked idempotent start, `capture`.
6. The named `OkHttpClient` in the Koin module of `:core:logging-posthog`; the token constant; the Koin binding.
7. Tests below. Check gate G4 with the upload test.

## Tests
JVM tests with `mockwebserver3` 5.5.1 as the relay (`QUAL-8`). Robolectric only where the SDK needs an `Application` (`QUAL-8`: "only when justified"). Process death is simulated by recreating the reporter on the same queue folder.

| Test | Verifies | Invariant |
|---|---|---|
| `NoConsent` | no `setConsent(true)`: 0 requests, no queue folder | `TEL-I1` |
| `StartOnce` | `setConsent(true)` twice: one `GET /array/<token>/config` | `TEL-I1` |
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
| `StableId` | two starts give the same anonymous identifier; the identifier is the one of `TelemetryIdRepository` | `TEL-15` |
| `HandlerDetection` | the SDK crash handler is installed after the start; the previous handler is still called | `TEL-6` |

| Edge case | Expected behaviour |
|---|---|
| Crash before the end of the start | not captured (accepted) |
| Empty token | `NoOpErrorReporter`, `setup` never called |
| Consent granted during a session | the start runs, `capture` becomes effective |
| Network cut at `setup` | `config` fails without an exception; the event stays in the queue |
| Queue at 1000 events | the core ignores the next one (core behaviour) |
| `capture` of a throwable with a `null` message | message kept `null` |
| Two crash handlers from other libraries | the core chains them; the installation order is not guaranteed |

## Acceptance criteria
- The tests above pass, with the build and the guards of the repository.
- Dependency tree as expected; text search: no `com.posthog.android` import, and `com.posthog` imported only in `:core:logging`.
- `CrashRecovery`: 18 of 18, with a delay after `setup` of the same order as the reference (below 5 s; reference 0.55 to 1.2 s, JVM).
- Gate G4: an event upload through the PostHog `OkHttpClient` (OkHttp 5.5.1) reaches the relay. Fallback: pin OkHttp 4.12.1 and record a decision record.
- Measurements are reported with the unit and "emulator, indicative" when taken on an emulator (`ROAD-6`).

## Open points
- The exact names of the 7.4.4 API and the signature of `captureException`: read at compilation (step 3).
- The exact option of the 7.4.4 API that supplies the anonymous identifier (`getAnonymousId`, `reuseAnonymousId`): read at compilation.
- Whether a debug build still sends non-fatal errors given to `capture` while the crash autocapture is off.
- Who calls `ErrorReporter.capture` for non-fatal errors (the VNDB client error mapping, `API-CLI-13`): to specify when the first caller exists.
