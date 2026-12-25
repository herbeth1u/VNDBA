# Telemetry foundation

Purpose: state what the six telemetry lots share: rules, modules, the consent workflow, the PostHog configuration, local storage, invariants and global parameters.
Status: draft for 5.0.0, last reviewed 2026-12-14

## Scope
VNDBA sends two things to PostHog Cloud (EU) and nothing else: crash reports and non-fatal error reports, and it reads a few remote-configuration values. There is no usage analytics. Everything is opt-in (`PROD-6`, `SEC-10`).

The code is not written yet. The work is split into the lots T1 to T6 of the [roadmap](../roadmap.md); each lot has its own document in this directory. Anything that is not written in these documents is an open point, not a free choice.

## Rules
| ID | Rule | Status |
|---|---|---|
| TEL-1 | The back end is PostHog Cloud, EU region, free plan without a credit card. VNDBA has one PostHog project (production), which only a release build reports to. A debug build sends nothing: no crash autocapture (`autoCapture = false`) and no non-fatal error (`AppErrorReporter` logs locally and gives the error to no backend), so that debugging spends no quota. A release build enables everything. A second PostHog project, the test project, is used only by the independent shell app of `TEL-14`. No other build variant exists. | Decided |
| TEL-2 | The dependency is the core artifact `com.posthog:posthog` 7.4.4, behind a project wrapper. `com.posthog:posthog-android` is never used. 7.4.4 is the version to use: its behaviour is not re-measured. | Decided; Measured |
| TEL-3 | Strict opt-in. Until the consent is `GRANTED`, `PostHog.setup` is not called: no request, no file. | Decided |
| TEL-4 | The consent is asked on a welcome screen at first launch (no dialog, it is not a system permission) and can be changed in Settings, Preferences. The workflow is in [Consent workflow](#consent-workflow). | Decided |
| TEL-5 | Raw exception messages are kept for diagnosis. Only defensive masking is applied, there are no custom exceptions. The residual leaks listed in [lot 1](lot-1.md) are accepted. | Decided |
| TEL-6 | There is no custom crash handler: the handler of the SDK (`errorTrackingConfig.autoCapture = true`) chains the previous one. | Decided |
| TEL-7 | The remote configuration is one PostHog feature flag per property, all read in one request. A flag has one property and its format never changes. There is no schema version and no catch-all flag. Every property has a local default (`PREF-1`). | Decided |
| TEL-8 | A refusal or a withdrawal stops the SDK by DRAIN with a DROP fallback after 3 s. | Decided |
| TEL-9 | PostHog has its own `OkHttpClient`, a named singleton built with the factory of `:core:network` ([ADR 0016](../decisions/0016-one-okhttpclient-per-library.md)). | Decided |
| TEL-10 | The PostHog project token (`phc_...`) is public by design. It is one constant in the source, the same for every build type, so that F-Droid builds include it and stay reproducible. Only the personal API key (`phx_...`), the VNDB token and the keystore are secrets (`SEC-2`). | Decided |
| TEL-11 | Obfuscation is mandatory. R8 keeps its defaults, `-dontobfuscate` is forbidden, and the `mapping.txt` of each release is kept to read the traces (`BUILD-9`, `REL-7`, T6). | Decided |
| TEL-12 | Volume guard on non-fatal errors: 10 per process, 2 per fingerprint. The values are a proposal, to adjust after observing real volumes. | Recommended |
| TEL-13 | The remote configuration is read once at each cold start, after the SDK is enabled, without throttling. | Decided |
| TEL-14 | Tests run on an emulator and on the JVM. To test PostHog outside VNDBA: local release builds of VNDBA, or an independent minimal PostHog shell app in its own Android application module, never shipped, which reports to the PostHog test project. No separate build variant, no canary. | Decided |
| TEL-15 | The persisted telemetry data of the project are the consent, a stable random anonymous identifier and the remote-configuration cache (`TEL-16`), each in its own DataStore (`:data:consent`, `:data:telemetry`, `:data:config`). PostHog keeps the rest of its state in memory (default preferences), and only its event queue on disk. | Decided |
| TEL-16 | The remote configuration is cached by the project, not by PostHog: after every successful reload each value is written on its own to a DataStore owned by `:data:config`, and `RemoteConfigRepository` is backed by it. The cache is read with or without network and with or without consent, and a refusal or a withdrawal never clears it: only the fetch needs the consent. | Decided |
| TEL-17 | The reporter parameters (consent, sample rate, message length, anonymous identifier) are read at every use through the `suspend` functions of the `TelemetrySettings` interface of `:core:logging`, implemented by `AppTelemetrySettings` in `:domain:telemetry`. The reporter keeps no copy and no consent of its own, and no repository holds a coroutine scope for it. | Decided |

## Vocabulary
| Term | Meaning |
|---|---|
| Telemetry | Error reports and the reading of the remote configuration. No usage analytics. |
| Consent | `Consent { UNKNOWN, GRANTED, DENIED }`: the choice of the user. `UNKNOWN` means that no choice was made. |
| `ConsentRepository` | In `:data:consent`. Persists the consent in DataStore, exposes `consent: Flow<Consent>` and the `suspend` read `isGranted()`. |
| `TelemetryIdRepository` | In `:data:telemetry`. Generates once and stores in DataStore the random anonymous identifier given to PostHog. It is not tied to the consent and is never erased by it. |
| `UpdateTrackingWithConsentUseCase` | In `:domain:telemetry`. Dispatches the consent to every telemetry SDK. |
| `ErrorReporter` | Generic interface of `:core:logging`, created by lot LA: `suspend capture(throwable)`, and `suspend reload()` added by the telemetry lot that needs it. Every class of the app uses it. `AppErrorReporter` of `:app` is its one implementation: in a debug build it logs locally and gives the error to no backend, otherwise it dispatches to every `Analytics` backend ([ADR 0020](../decisions/0020-startup-reactions-in-the-app-view-model.md)). There is no no-op implementation: tests use a fake. |
| `Analytics` | Generic interface of `:core:logging`, created by lot LA: one backend that receives the reported errors, with the same `capture`, and `reload()` added by the telemetry lot that needs it. Backends are bound with `bind Analytics::class` and gathered by `AppErrorReporter`. |
| `PostHogAnalytics` | The PostHog backend, in `:core:logging-posthog`; it implements `Analytics`, not `ErrorReporter`. Reads its parameters from `TelemetrySettings`; has no consent of its own. |
| `PhScrub`, `PhHttp`, `PhThrottle` | Masking of messages, normalised HTTP error message, volume guard. Lot 1. |
| `PhContext` | Device context given to the SDK (`PostHogContext`). |
| `PhBeforeSend` | The `beforeSend` filter of the SDK: only `$exception`, masked, limited in volume. |
| `TelemetrySettings` | Interface of `:core:logging`: `suspend` `isConsentGranted()`, `errorSampleRate()`, `maxMessageChars()`, `anonymousId()`, read at every use. |
| `AppTelemetrySettings` | In `:domain:telemetry`. The implementation of `TelemetrySettings`: it reads `ConsentRepository`, `RemoteConfigRepository` and `TelemetryIdRepository`. |
| `RemoteConfigRepository` | In `:data:config`. Reloads the feature flags, stores each value in DataStore and exposes the cached typed values with defaults. |
| Fatal / non-fatal | Process crash / error given to `capture`. |
| Fingerprint | Grouping key of an exception: type and frames, never the message. |
| DRAIN / DROP | Stop by sending the queue / by deleting it. |
| Queue | The folder `noBackupFilesDir/ph-queue`, one `.event` file per event. |
| Production / test project | Two PostHog projects (EU). VNDBA reports to the production project from a release build only; a debug build sends nothing. The test project is used only by the independent shell app. |

## Modules
Module roots and their order are in [modules](../architecture/modules.md). Every module of this table follows `ARCH-DEP-1` to `ARCH-DEP-10`.

| Module | Content | PostHog dependency |
|---|---|---|
| `:core:network` | Factory of `OkHttpClient` shared by the three HTTP libraries (see [ADR 0016](../decisions/0016-one-okhttpclient-per-library.md)) | none |
| `:core:logging` | `ErrorReporter`, `Analytics`, `onEachReporting` and the exception handler (lot LA), `TelemetrySettings`, the generic `FeatureFlagReader` interface, the bricks of lot 1. Generic: nothing named after VNDB (`ARCH-DEP-3`). | none |
| `:core:logging-posthog` | The PostHog adapter (`PostHogAnalytics`, `PhContext`, `PhBeforeSend`, the `FeatureFlagReader` implementation) and its named `OkHttpClient`. Generic as well. | `com.posthog:posthog:7.4.4`, the only module |
| `:data:consent` | `ConsentRepository`, `ConsentDataSource` (DataStore), `Consent` | none |
| `:data:telemetry` | `TelemetryIdRepository`, `TelemetryIdDataSource` (DataStore) | none |
| `:data:config` | `RemoteConfigRepository`, `RemoteConfigDataSource` (DataStore cache): the flag keys, the defaults, the tolerant decoding | none (reads flags through the generic reader of `:core:logging`) |
| `:domain:telemetry` | `UpdateTrackingWithConsentUseCase`, `AppTelemetrySettings` | none |
| `:feature:welcome` | `WelcomeRoute`, `WelcomeScreen`, `WelcomeViewModel`, `WelcomeUiState` | none |
| `:feature:preferences` | The consent row (lot 2) of the Preferences screen, which lot L6 creates | none |
| `:app` | `AppViewModel` (lot LA), navigation to the welcome screen, R8 rules, the token constant, Koin wiring | none |

Dependency tree expected for the PostHog core: `okhttp`, `okio-jvm`, `gson`, `kotlin-stdlib`, `org.jetbrains:annotations`. No `androidx.*` brought by PostHog, no `.so`. Gradle resolves OkHttp to 5.5.1 for the whole build (`DEPS-7`). The interfaces `PostHogContext` and `PostHogConfig.httpClient` are `@PostHogInternal`: they compile without opt-in but carry no stability guarantee, hence the pinned version.

## Consent workflow
Status: Decided.

```
WelcomeViewModel / Preferences row
        |  ConsentRepository.setConsent(enabled)        (writes DataStore)
        v
ConsentRepository.consent : Flow<Consent>               (reactive, from DataStore)
        |  collected by
        v
AppViewModel
        |  UNKNOWN : navigate to WelcomeRoute
        |  GRANTED / DENIED : UpdateTrackingWithConsentUseCase(enabled)
        v
UpdateTrackingWithConsentUseCase (:domain:telemetry)
        |  dispatches to every telemetry SDK (for now PostHog only)
        v
ErrorReporter.reload()                                  (suspend, no parameter, no getter; AppErrorReporter)
        v
PostHogAnalytics, a backend: starts or stops the SDK (reads TelemetrySettings)
```

- `ConsentRepository` is the only owner of the persisted consent. `ConsentRepository.setConsent(enabled)` is `suspend` and writes `GRANTED` or `DENIED`. No other class writes the consent.
- `AppViewModel` collects `ConsentRepository.consent`. The first emission is read asynchronously behind the splash screen (`PREF-2`): until then the state is "loading", so the welcome screen never flashes for a user who already chose. On `UNKNOWN` it navigates to `WelcomeRoute`. On `GRANTED` or `DENIED` it calls the use case. The collection is sequential (`collect`, not `collectLatest`): a DRAIN in progress is never cancelled by a following change. A following change is not the only cancellation: clearing the ViewModel, or more than 5 seconds without a collector (`WhileSubscribed(5_000)`, [LA](../specs/LA.md)), also cancels the use case. The stop therefore protects its critical steps itself with `withContext(NonCancellable)` ([lot 4](lot-4.md#cancellation-of-the-stop-risk-identified-in-lot-la)).
- `UpdateTrackingWithConsentUseCase(enabled)` is the single place that starts every behaviour allowed only with a consent and stops every behaviour that must not run without it. Today: `ErrorReporter.reload()`, and after an enable `RemoteConfigRepository.refresh()` (lot 5). Anything added later (another SDK, a background job) is dispatched here. Because the flow emits at every app start, these behaviours also start and stop at every start, not only when the user changes the choice.
- `ErrorReporter` has no `consent` getter. `reload()` takes no parameter: the reporter reads the consent itself from `TelemetrySettings.isConsentGranted()` (that is `ConsentRepository.isGranted()`), then starts the SDK if it is granted and stops it if it is not. The same read gates every event: `capture` and `PhBeforeSend` drop the event while the consent is not granted.
- `reload` is `suspend`: the stop of the SDK can block for up to 3 s, so the implementation switches to `Dispatchers.IO` itself. No class creates its own thread, and no UI state shows a busy indicator.
- There is no `ConsentRoute`, `ConsentScreen` or `ConsentUiState`. The welcome screen is the only place where a first choice is made. The Preferences screen shows a switch bound to the same repository.
- At cold start with a stored choice, the SDK starts after the first emission, not in `Application.onCreate`: startup is never blocked (`PROD-7`). A crash before that point is not captured. This is accepted.

The welcome screen is specified in [lot 2](lot-2.md) and [ADR 0015](../decisions/0015-consent-flow-and-welcome-screen.md).

## Reference PostHog configuration
Status: Recommended. Lot 3 implements it; the exact names are read in the 7.4.4 API at compilation.

```kotlin
val config = PostHogConfig(token, host).apply {
    httpClient = postHogOkHttpClient           // named singleton built by the :core:network factory
    storagePrefix = File(app.noBackupFilesDir, "ph-queue").absolutePath
    context = PhContext(app)
    releaseIdentifier = "${app.packageName}@$versionName+$versionCode"
    errorTrackingConfig.autoCapture = !BuildConfig.DEBUG   // false by default in the core; off in debug
    errorTrackingConfig.inAppIncludes.add(app.packageName)
    preloadFeatureFlags = false
    sendFeatureFlagEvent = false
    personProfiles = PersonProfiles.IDENTIFIED_ONLY
    disableGeoIp = true
    addBeforeSend(PhBeforeSend(...))
}
PostHog.setup(config)
```

- `cachePreferences` is not set: the SDK uses its in-memory preferences (see [Local storage](#local-storage)).
- The anonymous identifier comes from `TelemetrySettings.anonymousId()` (that is `TelemetryIdRepository`) through the SDK option that supplies it (`getAnonymousId` in the 7.4.4 `PostHogConfig`; the exact use is read at compilation).
- Core parameters left at their defaults: `flushAt` 20, `maxBatchSize` 50, `maxQueueSize` 1000, `flushIntervalSeconds` 30.
- `PostHog.flush()` is called right after `setup` to send a crash left on disk by the previous process. Without it the recovery takes about 30 s, with it about 1 s (emulator, indicative).

## Event sent
A single event type: `$exception`. Properties set by the client: `$app_version`, `$os_version`, `$device_model`, `$locale`, `$exception_list` (type, masked value, mechanism, frames with `in_app`), and the level (`fatal` for a crash). The SDK and the server add the technical properties (`$lib`, `$lib_version`, `$session_id`, `$geoip_disable`, ...). There is no `identify`, no screen capture and no `$feature_flag_called`.

## Network
After consent only.

| Call | When | Host |
|---|---|---|
| `GET /array/<token>/config` | at every `setup()` | `eu-assets.i.posthog.com` |
| `POST /i/v1/analytics/events` (gzip, `Authorization: Bearer`) | sending the queue | `eu.i.posthog.com` |
| `POST /flags/?v=2` | once per cold start, by the remote configuration (lot 5) | `eu.i.posthog.com` |

The privacy policy page (lot LL) is opened by the browser of the user through an intent; the app itself makes no request to it.

The SDK replaces `eu.i.posthog.com` by `eu-assets.i.posthog.com` for `/config` only when the configured host is exactly the default one. The VNDB token never reaches these requests: the PostHog client is not the VNDB client, and none of the shared logic of the factory adds an `Authorization` header (`SEC-2`).

## Local storage
- **Consent**: DataStore, owned by `:data:consent`. **Anonymous identifier**: DataStore, owned by `:data:telemetry`. **Remote-configuration cache**: DataStore, owned by `:data:config`, one independent key per property (`TEL-16`). These are the only telemetry values that the project persists. The identifier is a random UUID generated once, never derived from the user, the device or VNDB. It is not erased when the consent is refused, and neither is the remote-configuration cache: it holds public configuration values already fetched, readable without consent.
- **Event queue**: `noBackupFilesDir/ph-queue/*.event`, written by the SDK so that a crash event survives the death of the process (about 0.5 KB for a simple event, 5.8 KB for an exception, 1000 events at most, deleted after sending). `noBackupFilesDir` is never part of a backup.
- **Everything else is in memory**, inside the SDK, and dies with the process:
  - the `deviceId`: a random identifier generated by the SDK. A new process gets a new one. It is not derived from anything of the user or of VNDB;
  - the cache of the feature flags inside the SDK: the SDK keeps none between processes, which is why the project keeps its own in DataStore (`TEL-16`). Offline at startup, the project cache applies, and the defaults on a first launch (`TEL-I8`);
  - `isIdentified`: set only by `identify`, which is never called. It is never derived from the presence of a VNDB token, because nothing coming from the VNDB account may reach PostHog (`TEL-I7`);
  - the opt-out flag: not persisted. The consent in DataStore is the single source, and `reload()` starts and stops the SDK from it;
  - the session identifier: managed entirely by the SDK in memory. The project adds no session rule.
- Thanks to the stable identifier, a user keeps the same anonymous identity across launches, so the count of affected users in PostHog is meaningful.

## Network error message
Convention for writing the HTTP errors of the app: `HTTP <status> for <METHOD> <normalised path>: <API message up to 120 chars>`. No body, no query (`?q=`), no payload. The contract is in [lot 1](lot-1.md).

## Invariants
| ID | Invariant (always true) | Tested by |
|---|---|---|
| TEL-I1 | As long as the consent is not `GRANTED`, `PostHog.setup` is not called: no PostHog request, no queue folder. | Lots 2 and 3 |
| TEL-I2 | After `reload()` returns with a refused consent, no PostHog request is issued and the queue is empty (zero `.event`). | Lot 4 |
| TEL-I3 | Every exception message goes through `PhScrub.message` before leaving the device, the whole cause chain included. | Lots 1 and 3 |
| TEL-I4 | The only events emitted are `$exception`: never `identify`, `$feature_flag_called` or screen capture. | Lot 3 |
| TEL-I5 | A crash produces exactly one fatal `$exception`, written to disk before the process dies and sent at the latest at the next launch if the consent is `GRANTED`. | Lot 3 |
| TEL-I6 | The dependency graph contains neither `posthog-android` nor a `.so` brought by PostHog, and the F-Droid scanner reports nothing on the APK. | Lot 6 |
| TEL-I7 | No VNDB token, VNDB account identifier, device name or HTTP body is sent, and no PostHog identity is derived from VNDB data. | Lots 1 and 3 |
| TEL-I8 | The remote configuration never blocks anything: absent, invalid or offline, the cached value or else the local default applies. | Lot 5 |
| TEL-I9 | A debug build never installs the SDK crash handler and sends no error to any backend. The token is one constant, the same in debug and release. | Lot 3 |
| TEL-I10 | `reload()` with a refused consent never blocks the main thread: it is `suspend` and runs the stop on `Dispatchers.IO`. | Lot 4 |
| TEL-I11 | Everything that PostHog writes to disk is under `noBackupFilesDir`. | Lot 3 |
| TEL-I12 | A remote-configuration property contains no secret: its value is public for anyone who extracts the token from the APK. | Lot 5 |
| TEL-I13 | A refusal or a withdrawal of consent never clears the remote-configuration cache, and reading the cache needs no consent. | Lots 4 and 5 |

## Global parameters
| Name | Default | Meaning | Where |
|---|---|---|---|
| `POSTHOG_TOKEN` | the public token of the production project | One constant for every build type. | Constant in the source, no Gradle property |
| `POSTHOG_HOST` | `https://eu.i.posthog.com` | Ingestion host (EU). Do not change it: see [Network](#network). | `BuildConfig`, fixed |
| PostHog core | 7.4.4 | `com.posthog:posthog`, pinned. | Version catalog |
| `DRAIN_TIMEOUT_MS` | 3000 | Maximum wait for the empty queue before the DROP. | Constant, lot 4 |
| `MESSAGE_MAX_CHARS` | 300 | Maximum length of a masked message, from 50 to 1000. Remote property `telemetry.max_message_chars`. | Constant default, lot 5 |
| `ERROR_SAMPLE_RATE` | 1.0 | Share of non-fatal errors sent, from 0.0 to 1.0. Fatal errors always pass. Remote property `telemetry.error_sample_rate`. | Constant default, lot 5 |
| `MIN_SUPPORTED_APP_VERSION` | none | Remote property `min_supported_app_version` (no `telemetry` prefix: it concerns the whole application). No consumer yet. | Lot 5 |
| `PRIVACY_POLICY_URL` | `DEFAULT_PRIVACY_POLICY_URL`, fixed by lot LL | Remote property `privacy_policy_url`, an `https` URL opened in the browser. | Lot 5 |
| `THROTTLE_MAX_PER_PROCESS` | 10 | Maximum non-fatal errors per process (proposal). | Constant, lot 1 |
| `THROTTLE_MAX_PER_FINGERPRINT` | 2 | Maximum non-fatal errors per fingerprint and per process (proposal). | Constant, lot 1 |
| `API_MESSAGE_MAX_CHARS` | 120 | Maximum length of the API message in an HTTP error. | Constant, lot 1 |
| Queue folder | `noBackupFilesDir/ph-queue` | Event storage. | Lot 3 |

## Measurements behind these documents
Measured on prototypes (JVM with a local relay and a PostHog test project, process death simulated). Nothing was measured on a physical device, and none is available (`ROAD-6`).

- F-Droid scanner (simulated): the core has 0 problems on source, release APK and R8 APK. `posthog-android` has 1 source problem and 3 APK references. Exodus finds 0 trackers in the core.
- Crash: the event is written to disk at the death of the process and never received before it (0 of 12); it is sent 30 to 95 ms later if the network works; it is recovered at relaunch 18 times out of 18 with a `flush()` at startup (0.55 to 1.2 s after `setup`, against 30.5 to 30.9 s without).
- Withdrawal: a normal DRAIN takes 119 ms. With the network cut it takes 3025 ms, then the DROP leaves zero `.event`. A plain flush, opt-out and close without waiting still sends a request 24 to 78 ms after the opt-out.
- Flags: `/flags/?v=2` answers with the flags; a changed value is served within about one minute.
- Masking: a synthetic corpus of 25 cases passes. It was written for the tests and is not a leak frequency.
- Free plan quotas read in the test project: product analytics 1 M, feature flags 1 M, error tracking 100 K events per month.

## Open points
- Behaviour at the quota limits of the free plan: to read on the billing page (lot 6).
- Whether F-Droid accepts the core alone, and with which anti-features: to ask F-Droid (lot 6).
- Whether a debug build still captures non-fatal errors by hand (`capture`) while the crash autocapture is off: answered by the owner on 2026-12-16 (lot LA): no, `AppErrorReporter` gives nothing to the `Analytics` backends in a debug build. `TEL-1` and `TEL-I9` are aligned with that answer.
- Local release builds report to the production project, like the tagged release: how to tell their events apart: lot 6.

