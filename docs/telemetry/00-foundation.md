# Telemetry foundation

Purpose: state what holds for the whole telemetry: rules, modules, the consent workflow, the PostHog configuration, local storage, invariants and global parameters.
Status: draft for 5.0.0, last reviewed 2026-12-14

## Scope
VNDBA sends two things to PostHog Cloud (EU) and nothing else: crash reports and non-fatal error reports, and it reads a few remote-configuration values. There is no usage analytics. Everything is opt-in (`PROD-6`, `SEC-10`).

The work is one lot, [LT](../specs/LT/README.md). Anything that is not written in its specification or here is an open point, not a free choice.

## Rules
| ID | Rule | Status |
|---|---|---|
| TEL-1 | The back end is PostHog Cloud, EU region, free plan without a credit card. VNDBA has one PostHog project (production), which only a release build reports to. A debug build sends no report; after a consent it only reads the remote configuration: no crash autocapture (`autoCapture = false`) and no non-fatal error (`AppErrorReporter` logs locally and gives the error to no backend), so that debugging spends no quota. A release build enables everything. A second PostHog project, the test project, receives the events of a local release build whose token is replaced by the Gradle property `vndba.posthogToken`. Such a build is never published, and the property is refused in CI (ADR 0032). | Decided |
| TEL-2 | The dependency is the core artifact `com.posthog:posthog` 7.4.4, behind a project wrapper. `com.posthog:posthog-android` is never used. 7.4.4 is the version to use: its behaviour is not re-measured. | Decided; Measured |
| TEL-3 | Strict opt-in. Until the consent is `Granted`, `PostHog.setup` is not called: no request, no file. | Decided |
| TEL-4 | The consent is asked on a welcome screen at first launch (no dialog, it is not a system permission) and can be changed in Settings, Preferences. The workflow is in [Consent workflow](#consent-workflow). | Decided |
| TEL-5 | Raw exception messages are kept for diagnosis. Only defensive masking is applied, there are no custom exceptions. The residual leaks listed in [LT](../specs/LT/behaviour.md#phscrubmessage) are accepted. | Decided |
| TEL-6 | There is no custom crash handler: the handler of the SDK (`errorTrackingConfig.autoCapture = true`) chains the previous one. | Decided |
| TEL-7 | The remote configuration is one PostHog feature flag per property, all read in one request. A flag has one property and its format never changes. There is no schema version and no catch-all flag. Every property has a local default (`PREF-1`). The keys and the defaults are in `:data:config`; every number has a minimum and no maximum, except the sampling rate and the message length. A flag that is absent or not usable gives its default (ADR 0032). | Decided |
| TEL-8 | A refusal or a withdrawal stops the SDK by DRAIN with a DROP fallback after 3 s. | Decided |
| TEL-9 | PostHog has its own `OkHttpClient`, a named singleton built with the factory of `:core:network` ([ADR 0016](../decisions/0016-one-okhttpclient-per-library.md)). | Decided |
| TEL-10 | The PostHog project token (`phc_...`) is public by design. It is one constant in the source, the same for every build type, so that F-Droid builds include it and stay reproducible. Only the personal API key (`phx_...`), the VNDB token and the keystore are secrets (`SEC-2`). | Decided |
| TEL-11 | Obfuscation is mandatory. R8 keeps its defaults, `-dontobfuscate` is forbidden, and the `mapping.txt` of each release is kept to read the traces (`BUILD-9`, `REL-7`). | Decided |
| TEL-12 | Volume guard: at most 20 non-fatal reports per process, remote key `telemetry.max_errors_per_process`. There is no limit per identical error, and a crash always passes (owner, 2026-12-26). | Decided |
| TEL-13 | The remote configuration is read once per process, after the SDK is enabled. A read that failed is tried again when the reaction to the consent runs again. An answer without any known flag counts as failed (ADR 0032). | Decided |
| TEL-14 | Tests run on the JVM against a local server, and on an emulator. The real service is tested with a local release build on the test project (`TEL-1`). There is no shell application, no separate build variant and no canary. | Decided |
| TEL-15 | The persisted telemetry data of the project are the consent, a stable random anonymous identifier and the remote-configuration cache (`TEL-16`), the first in the DataStore of `:data:preferences`, the two others each in their own (`:data:telemetry`, `:data:config`). PostHog keeps the rest of its state in memory (default preferences) with `persistOptOut = false`, and only its event queue on disk. | Decided |
| TEL-16 | The remote configuration is cached by the project, not by PostHog: after every successful reload each value is written on its own to a DataStore owned by `:data:config`, and `RemoteConfigRepository` is backed by it. The cache is read with or without network and with or without consent, and a refusal or a withdrawal never clears it: only the fetch needs the consent. | Decided |
| TEL-17 | The reporter parameters (consent, sample rate, message length, number of errors per process, anonymous identifier) are read at every use through the `suspend` functions of the `TelemetrySettings` interface of `:core:logging`, implemented by `AppTelemetrySettings` in `:domain:telemetry`. The reporter keeps no copy and no consent of its own, and no repository holds a coroutine scope for it. | Decided |

## Vocabulary
| Term | Meaning |
|---|---|
| Telemetry | Error reports and the reading of the remote configuration. No usage analytics. |
| Consent | `Consent { Unknown, Granted, Denied }`: the choice of the user. `Unknown` means that no choice was made. |
| `TelemetryIdRepository` | In `:data:telemetry`. Generates once and stores in DataStore the random anonymous identifier given to PostHog. It is not tied to the consent and is never erased by it. |
| `UpdateTrackingWithConsentUseCase` | In `:domain:telemetry`. Dispatches the consent to every telemetry SDK. |
| `ErrorReporter` | Generic interface of `:core:logging`, created by lot LA: `suspend capture(throwable)`, and `suspend reload()` added by the telemetry lot that needs it. Every class of the app uses it. `AppErrorReporter` of `:app` is its one implementation: in a debug build it logs locally and gives the error to no backend, otherwise it dispatches to every `Analytics` backend ([ADR 0020](../decisions/0020-startup-reactions-in-the-app-view-model.md)). There is no no-op implementation: tests use a fake. |
| `Analytics` | Generic interface of `:core:logging`, created by lot LA: one backend that receives the reported errors, with the same `capture`, and `reload()` added by the telemetry lot that needs it. Backends are bound with `bind Analytics::class` and gathered by `AppErrorReporter`. |
| `PostHogAnalytics` | The PostHog backend, in `:core:logging-posthog`; it implements `Analytics`, not `ErrorReporter`. Reads its parameters from `TelemetrySettings`; has no consent of its own. |
| `PhScrub`, `PhThrottle` | Masking of messages, volume guard. |
| `PhContext` | Device context given to the SDK (`PostHogContext`). |
| `PhBeforeSend` | The `beforeSend` filter of the SDK: only `$exception`, masked, limited in volume. |
| `TelemetrySettings` | Interface of `:core:logging`: `suspend` `isConsentGranted()`, `errorSampleRate()`, `maxMessageChars()`, `maxErrorsPerProcess()`, `anonymousId()`, read at every use. |
| `AppTelemetrySettings` | In `:domain:telemetry`. The implementation of `TelemetrySettings`: it reads `PreferencesRepository`, `RemoteConfigRepository` and `TelemetryIdRepository`. |
| `RemoteConfigRepository` | In `:data:config`. Reloads the feature flags, stores each value in DataStore and exposes the cached typed values with defaults. |
| Fatal / non-fatal | Process crash / error given to `capture`. |
| DRAIN / DROP | Stop by sending the queue / by deleting it. |
| Queue | The folder `noBackupFilesDir/ph-queue`, one `.event` file per event. |
| Production / test project | Two PostHog projects (EU). VNDBA reports to the production project from a release build only; a debug build sends no report. The test project receives local release builds only. |

## Modules
Module roots and their order are in [modules](../architecture/modules.md). Every module of this table follows `ARCH-DEP-1` to `ARCH-DEP-10`.

| Module | Content | PostHog dependency |
|---|---|---|
| `:core:network` | Factory of `OkHttpClient` shared by the three HTTP libraries (see [ADR 0016](../decisions/0016-one-okhttpclient-per-library.md)) | none |
| `:core:logging` | `ErrorReporter`, `Analytics`, `onEachReporting` and the exception handler (lot LA), `TelemetrySettings`, the generic `FeatureFlagReader` interface, the masking and the volume guard. Generic: nothing named after VNDB (`ARCH-DEP-3`). | none |
| `:core:logging-posthog` | The PostHog adapter (`PostHogAnalytics`, `PhContext`, `PhBeforeSend`, the `FeatureFlagReader` implementation) and its named `OkHttpClient`. Generic as well. | `com.posthog:posthog:7.4.4`, the only module |
| `:data:preferences` | `UserPreferences.crashReports`: the consent | none |
| `:data:telemetry` | `TelemetryIdRepository`, `TelemetryDataStoreDataSource` (DataStore) | none |
| `:data:config` | `RemoteConfigRepository`, `ConfigRemoteDataSource` (flags), `ConfigDataStoreDataSource` (DataStore cache): the flag keys, the defaults, the tolerant decoding | none (reads flags through the generic reader of `:core:logging`) |
| `:domain:telemetry` | `UpdateTrackingWithConsentUseCase`, `AppTelemetrySettings` | none |
| `:feature:welcome` | `WelcomeRoute`, `WelcomeScreen`, `WelcomeViewModel`, `WelcomeUiState` | none |
| `:feature:preferences` | The section "Privacy" of the Preferences screen | none |
| `:app` | `AppViewModel` (lot LA), the welcome screen as a root state, R8 rules, the token constant, Koin wiring | none |

Dependency tree expected for the PostHog core: `okhttp`, `okio-jvm`, `gson`, `kotlin-stdlib`, `org.jetbrains:annotations`. No `androidx.*` brought by PostHog, no `.so`. Gradle resolves OkHttp to 5.5.1 for the whole build (`DEPS-7`). The interfaces `PostHogContext` and `PostHogConfig.httpClient` are `@PostHogInternal`: they compile without opt-in but carry no stability guarantee, hence the pinned version.

## Consent workflow
Status: Decided.

```
WelcomeViewModel / Preferences row
        |  PreferencesRepository.setCrashReports(consent)   (writes DataStore)
        v
PreferencesRepository.preferences, with crashReports    (reactive, from DataStore)
        |  combined by
        v
AppViewModel
        |  Unknown : show the Welcome screen
        |  Granted / Denied : UpdateTrackingWithConsentUseCase(enabled)
        v
UpdateTrackingWithConsentUseCase (:domain:telemetry)
        |  dispatches to every telemetry SDK (for now PostHog only)
        v
ErrorReporter.reload()                                  (suspend, no parameter, no getter; AppErrorReporter)
        v
PostHogAnalytics, a backend: starts or stops the SDK (reads TelemetrySettings)
```

- `PreferencesRepository` is the only owner of the persisted consent. `PreferencesRepository.setCrashReports(consent)` is `suspend` and writes `Granted` or `Denied`. No other class writes the consent.
- `AppViewModel` combines the consent of `PreferencesRepository.preferences` into its state. Its effect starts the use case in `viewModelScope` and does not wait for it, so the splash waits for the file only. Two calls can overlap: `reload()` runs one at a time and reads the stored consent itself, so the last choice wins (lot LT).
- `UpdateTrackingWithConsentUseCase(enabled)` is the single place that starts every behaviour allowed only with a consent and stops every behaviour that must not run without it. Today: `ErrorReporter.reload()`, and after an enable `RemoteConfigRepository.refresh()`. Anything added later (another SDK, a background job) is dispatched here. Because the flow emits at every app start, these behaviours also start and stop at every start, not only when the user changes the choice.
- `ErrorReporter` has no `consent` getter. `reload()` takes no parameter: the reporter reads the consent itself from `TelemetrySettings.isConsentGranted()` (`crashReports` of the first value of `PreferencesRepository.preferences`), then starts the SDK if it is granted and stops it if it is not. The same read gates every event: `capture` and `PhBeforeSend` drop the event while the consent is not granted.
- `reload` is `suspend`: the stop of the SDK can block for up to 3 s, so the implementation switches to the injected IO dispatcher itself. No class creates its own thread, and no UI state shows a busy indicator.
- There is no `ConsentRoute`, `ConsentScreen` or `ConsentUiState`. The welcome screen is the only place where a first choice is made. The Preferences screen shows a switch bound to the same repository.
- At cold start with a stored choice, the SDK starts after the first emission, not in `Application.onCreate`: startup is never blocked (`PROD-7`). A crash before that point is not captured. This is accepted.

The welcome screen is specified in [LT](../specs/LT/behaviour.md#the-welcome-screen) and [ADR 0015](../decisions/0015-consent-flow-and-welcome-screen.md).

## Reference PostHog configuration
The members that the project sets are in [LT](../specs/LT/behaviour.md#the-configuration-of-posthog).

## Event sent
A single event type: `$exception`. Properties set by the client: `$app_version`, `$os_version`, `$device_model`, `$locale`, `$exception_list` (type, masked value, mechanism, frames with `in_app`), and the level (`fatal` for a crash). The SDK and the server add the technical properties (`$lib`, `$lib_version`, `$session_id`, `$geoip_disable`, ...). There is no `identify`, no screen capture and no `$feature_flag_called`.

## Network
After consent only.

| Call | When | Host |
|---|---|---|
| `GET /array/<token>/config` | at every `setup()` | `eu-assets.i.posthog.com` |
| `POST /i/v1/analytics/events` (not compressed, `Authorization: Bearer`) | sending the queue | `eu.i.posthog.com` |
| `POST /flags/?v=2` | once per process, by the remote configuration | `eu.i.posthog.com` |

The privacy policy page is opened by the browser of the user in a custom tab; the app itself makes no request to it.

The SDK replaces `eu.i.posthog.com` by `eu-assets.i.posthog.com` for `/config` only when the configured host is exactly the default one. The VNDB token never reaches these requests: the PostHog client is not the VNDB client, and none of the shared logic of the factory adds an `Authorization` header (`SEC-2`).

## Local storage
- **Consent**: DataStore, owned by `:data:preferences`. **Anonymous identifier**: DataStore, owned by `:data:telemetry`. **Remote-configuration cache**: DataStore, owned by `:data:config`, one independent key per property (`TEL-16`). These are the only telemetry values that the project persists. The identifier is a random UUID generated once, never derived from the user, the device or VNDB. It is not erased when the consent is refused, and neither is the remote-configuration cache: it holds public configuration values already fetched, readable without consent.
- **Event queue**: `noBackupFilesDir/ph-queue/*.event`, written by the SDK so that a crash event survives the death of the process (about 0.5 KB for a simple event, 5.8 KB for an exception, 1000 events at most, deleted after sending). `noBackupFilesDir` is never part of a backup.
- **Everything else is in memory**, inside the SDK, and dies with the process:
  - the `deviceId`: PostHog sets it to the anonymous identifier;
  - the cache of the feature flags inside the SDK: the SDK keeps none between processes, which is why the project keeps its own in DataStore (`TEL-16`). Offline at startup, the project cache applies, and the defaults on a first launch (`TEL-I8`);
  - `isIdentified`: set only by `identify`, which is never called. It is never derived from the presence of a VNDB token, because nothing coming from the VNDB account may reach PostHog (`TEL-I7`);
  - the opt-out flag: not persisted. The consent in DataStore is the single source, and `reload()` starts and stops the SDK from it;
  - the session identifier: managed entirely by the SDK in memory. The project adds no session rule.
- Thanks to the stable identifier, a user keeps the same anonymous identity across launches, so the count of affected users in PostHog is meaningful.

## Network error message
The messages of the network errors are complete, body included, and are masked by `PhScrub` like every other message (ADR 0032).

## Invariants
| ID | Invariant (always true) | Tested by |
|---|---|---|
| TEL-I1 | As long as the consent is not `Granted`, `PostHog.setup` is not called: no PostHog request, no queue folder. | [LT](../specs/LT/tests.md) |
| TEL-I2 | After `reload()` returns with a refused consent, no new report is taken and the queue is empty (zero `.event`). A request that was already waiting can still end, within about a second (ADR 0032). | [LT](../specs/LT/tests.md) |
| TEL-I3 | Every exception message goes through `PhScrub.message` before leaving the device, the whole cause chain included. | [LT](../specs/LT/tests.md) |
| TEL-I4 | The only events emitted are `$exception`: never `identify`, `$feature_flag_called` or screen capture. | [LT](../specs/LT/tests.md) |
| TEL-I5 | A crash produces exactly one fatal `$exception`, written to disk before the process dies and sent at the latest at the next launch if the consent is `Granted`. | [LT](../specs/LT/tests.md) |
| TEL-I6 | The dependency graph contains neither `posthog-android` nor a `.so` brought by PostHog, and the F-Droid scanner reports nothing on the APK. | [LT](../specs/LT/tests.md) |
| TEL-I7 | No VNDB token and no device name is sent, no property holds data of the VNDB account, and no PostHog identity is derived from VNDB data. A text of an HTTP body can only be in the message of an exception, after the masking (ADR 0032). | [LT](../specs/LT/tests.md) |
| TEL-I8 | The remote configuration never blocks anything. A flag that is absent or invalid gives its default; without an answer, the cached value or else the default applies. | [LT](../specs/LT/tests.md) |
| TEL-I9 | A debug build never installs the SDK crash handler and sends no error to any backend. The token is one constant, the same in debug and release. | [LT](../specs/LT/tests.md) |
| TEL-I10 | `reload()` with a refused consent never blocks the main thread: it is `suspend` and runs the stop on the injected IO dispatcher. | [LT](../specs/LT/tests.md) |
| TEL-I11 | Everything that PostHog writes to disk is under `noBackupFilesDir`. | [LT](../specs/LT/tests.md) |
| TEL-I12 | A remote-configuration property contains no secret: its value is public for anyone who extracts the token from the APK. | [LT](../specs/LT/tests.md) |
| TEL-I13 | A refusal or a withdrawal of consent never clears the remote-configuration cache, and reading the cache needs no consent. | [LT](../specs/LT/tests.md) |

## Global parameters
| Name | Default | Meaning | Where |
|---|---|---|---|
| `POSTHOG_TOKEN` | the public token of the production project | One constant for every build type. | Constant in the source, replaced only by `vndba.posthogToken`, on the machine of the owner |
| PostHog core | 7.4.4 | `com.posthog:posthog`, pinned. | Version catalog |
| `DRAIN_TIMEOUT_MS` | 3000 | Maximum wait for the empty queue before the DROP. | Constant, `PostHogOptions` |
| `MESSAGE_MAX_CHARS` | 300 | Maximum length of a masked message, from 50 to 1000. Remote property `telemetry.max_message_chars`. | `:data:config` |
| `ERROR_SAMPLE_RATE` | 1.0 | Share of non-fatal errors sent, from 0.0 to 1.0. Fatal errors always pass. Remote property `telemetry.error_sample_rate`. | `:data:config` |
| `MIN_SUPPORTED_APP_VERSION` | none | Remote property `min_supported_app_version` (no `telemetry` prefix: it concerns the whole application). No consumer yet. | `:data:config` |
| `PRIVACY_POLICY_URL` | `https://herbeth1u.github.io/VNDBA/privacy/` | Remote property `privacy_policy_url`, an `https` URL opened in a custom tab. | `:data:config` |
| `telemetry.max_errors_per_process` | 20 | Maximum non-fatal errors per process. Remote property. | `:data:config` |
| Queue folder | `noBackupFilesDir/ph-queue` | Event storage. | `:core:logging-posthog` |

## Measurements behind these documents
Measured on prototypes (JVM with a local relay and a PostHog test project, process death simulated). Nothing was measured on a physical device, and none is available (`ROAD-6`).

- F-Droid scanner (simulated): the core has 0 problems on source, release APK and R8 APK. `posthog-android` has 1 source problem and 3 APK references. Exodus finds 0 trackers in the core.
- Crash: the event is written to disk at the death of the process and never received before it (0 of 12); it is sent 30 to 95 ms later if the network works; it is recovered at relaunch 18 times out of 18 with a `flush()` at startup (0.55 to 1.2 s after `setup`, against 30.5 to 30.9 s without).
- Withdrawal: a normal DRAIN takes 119 ms. With the network cut it takes 3025 ms, then the DROP leaves zero `.event`. A plain flush, opt-out and close without waiting still sends a request 24 to 78 ms after the opt-out.
- Flags: `/flags/?v=2` answers with the flags; a changed value is served within about one minute.
- Masking: a synthetic corpus of 25 cases passes. It was written for the tests and is not a leak frequency.
- Free plan quotas read in the test project: product analytics 1 M, feature flags 1 M, error tracking 100 K events per month.

## Open points
- Behaviour at the quota limits, and the F-Droid review: L16.
