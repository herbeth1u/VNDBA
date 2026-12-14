# Telemetry foundation: PostHog telemetry (crash reporting and remote config)

Purpose: state everything that the six telemetry lots share: decisions, vocabulary, cross-cutting model, invariants, global parameters and the decision register.
Status: draft for 5.0.0, last reviewed 2026-12-14

Translation of the French "Socle" specification. Differences with the current plan are not applied here: they are listed in [conformance notes](conformance-notes.md) and marked "Conformance" in the text.

## In brief

This foundation carries everything that the 6 telemetry lots of VNDBA v5 share: crash reports and non-fatal error reports, and remote configuration, sent to PostHog Cloud (EU) with the core `com.posthog:posthog` 7.4.4 and project code. **Status: design-only, no lot is started; start a lot only on explicit request.** The figures come from 4 prototypes (REPORT-1 to REPORT-4: Robolectric/JVM, a local relay and a PostHog test project). What was not measured is marked "proposal" or "to confirm by measurement in lot N".

## Context

VNDBA v5 is a native Android client of VNDB.org (Kotlin, Jetpack Compose, modular, MVVM), targeting F-Droid. Need: know when the app crashes and tune a few parameters remotely, without paying or hosting anything. This design replaces the former Cloudflare Worker + D1 plan (obsolete).

Validated product decisions:

1. **Zero cost.** PostHog Cloud, plan "Free without credit card". Quotas read in the test project: Product analytics 1 M, Feature flags 1 M, Error tracking 100 K (per month). Behaviour at the limit: not read, to verify (lot 6).
2. **Passing `fdroid scanner` is mandatory.** `posthog-android` 4.3.3: 1 source problem + 3 APK references; an F-Droid contributor judged it "non-FLOSS". Core 7.4.3: 0 problems (source, release APK, R8 APK).
3. **Strict opt-in.** Without an explicit agreement, nothing is initialised or sent.
4. **Raw exception messages kept** (useful for diagnosis); defensive masking only, no custom exceptions.
5. **Sentry and ACRA dropped.** The back end is PostHog.
6. **Remote config v1 = telemetry + minimum version**, nothing else.

> Conformance: decision 6 and the payload of lot 5 do not contain the `genres` key that the product docs require (CN-C03).

## Vocabulary

| Term | Meaning / exact name |
| --- | --- |
| Telemetry | Error reports + reading of the remote config. No usage analytics. |
| Consent | `Consent { UNKNOWN, GRANTED, DENIED }`, the user's choice. |
| `ErrorReporter` | App interface: `consent`, `setConsent`, `capture`. Lot 2. |
| `NoOpErrorReporter` | Empty implementation (tests, debug, missing token). Lot 2. |
| `PostHogErrorReporter` | PostHog implementation of `ErrorReporter`. Lot 3. |
| PostHog core | `com.posthog:posthog` 7.4.4, without the Android module. |
| `posthog-android` | Forbidden module (flagged by the scanner). Never a dependency. |
| `PhContext` | Project code: device context of the SDK (`PostHogContext`). Lot 3. |
| `PhPrefs` | Project code: preference storage of the SDK (`PostHogPreferences`). Lot 3. |
| `Tracking` | Project code: glue between activation (`enable`, lot 3) and deactivation (`disable`, lot 4). |
| `PhScrub` | Masking of exception messages. Lot 1. |
| `PhHttp` | Normalised message of an HTTP error. Lot 1. |
| `PhThrottle` | Client-side volume guard. Lot 1. |
| `RemoteConfig` | Remote configuration values + reading. Lot 5. |
| `vndba-config` | Key of the "remote configuration" feature flag that carries the payload. |
| DRAIN / DROP | Deactivation: empty the queue by sending it / delete it. Lot 4. |
| Queue | Folder `noBackupFilesDir/ph-queue`, one `.event` file per event. |
| Fatal / non-fatal | Process crash / error captured through `capture`. |
| Fingerprint | Grouping key of a `$exception`: type + frames (never the message). |
| Test / production project | Two distinct PostHog projects (EU). Only the test project was used for measurements. |
| PhBeforeSend | The SDK's beforeSend filter: masks, samples, lets only `$exception` through. Lot 3. |
| TelemetrySettings | Values read at every event (sampling, message length). Contract in lot 3, remote implementation in lot 5. |
| ConsentStore / ConsentState | Persistence of the user's choice / state shared by all `ErrorReporter` implementations. Lot 2. |
| canary | Build variant outside F-Droid, test project, "Trigger a crash" item. Lot 6. |

## Repository rules

- **Stack**: Kotlin, Jetpack Compose, modular architecture, MVVM. Root package, DI, preference model and module layout: read them in the repository, invent nothing.
- **Repository**: GitHub `herbeth1u/VNDBA` (integration branch `v5`). Delivery by pull request. **One lot = one branch = one reviewable PR**, green tests, a working project at each lot.
- **Push mode and how the PR is opened**: pull requests are opened against `v5`; nothing is pushed to `v5` directly; the project owner merges, by rebase (see [workflow](../process/workflow.md) and AGENTS.md). CI: GitHub Actions.
- **Language**: everything written in the repository (code, comments, docs, commits, PRs) is in English, these specification documents being translated into docs/ now that they enter the repository; UI in English only, labels in resources (no `values-fr`); code and identifiers in English.
- **Tests**: JUnit for pure bricks; Robolectric + `MockWebServer` (OkHttp) for the adapter, as in the prototypes. These tests are final, outside the prototype folder.
- **Validators**: those of the repository (`check`, lint, formatting if they exist). Read the README, `CLAUDE.md`/`AGENTS.md` and the architecture docs before coding.
- **Secrets**: never committed. The personal PostHog API key is never used by the app. The project token is public by design and is versioned in the code (decision of the user); only the personal key (phx\_), the VNDB token and the keystore are secrets.
- **Design-only**: these docs ask for no code before a lot is explicitly started.

> Conformance: the "one lot = one branch = one PR" rule and the test stack (Robolectric, `MockWebServer`) differ from the project rules (CN-C11, CN-C13).

## Cross-cutting model

### Modules and dependencies

| Module | Content | PostHog dependency |
| --- | --- | --- |
| `:core:logging` | `Consent`, `ErrorReporter`, `NoOpErrorReporter`, `PhScrub`, `PhHttp`, `PhThrottle` (pure Kotlin or Android without PostHog) | none |
| `:core:logging-posthog` (proposal, Q13) | `PostHogErrorReporter`, `Tracking`, `PhContext`, `PhPrefs`, `RemoteConfig` | `com.posthog:posthog:7.4.4` |
| `:app` | consent screens, DI wiring, `Application.onCreate`, R8, backup rules | through the module above |

> Conformance: `RemoteConfig` carries VNDBA-specific content and cannot stay in `:core:logging-posthog` (CN-C01). The placement of the consent screens and of the persistence is not settled (CN-C06).

Expected dependency tree for the core: 8 artifacts (`okhttp` 4.12.1, `okio-jvm` 3.11.0, `gson` 2.10.1, `kotlin-stdlib` ×3, `org.jetbrains:annotations`, `com.posthog:posthog` 7.4.4). No `androidx.*` added by PostHog, no `.so`. Version **pinned** at 7.4.4 (the prototypes were measured on 7.4.3). The interfaces `PostHogContext` and `PostHogPreferences` are `@PostHogInternal`: they compile without opt-in but have no stability guarantee; any version change replays the tests of lots 3 to 5.

> Conformance: the project resolves OkHttp to 5.5.1, not 4.12.1 (CN-C04). The version change from 7.4.3 to 7.4.4 is CN-V02.

### Reference PostHog configuration (lot 3 implements it)

```kotlin
val config = PostHogConfig(token, host).apply {   // exact names to read in the 7.4.4 API
    storagePrefix = File(app.noBackupFilesDir, "ph-queue").absolutePath
    cachePreferences = PhPrefs(app, token, this)
    context = PhContext(app)
    releaseIdentifier = "${app.packageName}@$versionName+$versionCode"
    errorTrackingConfig.autoCapture = true          // false by default in core 7.4.3
    errorTrackingConfig.inAppIncludes.add(app.packageName)
    preloadFeatureFlags = false
    sendFeatureFlagEvent = false
    personProfiles = PersonProfiles.IDENTIFIED_ONLY
    disableGeoIp = true
    addBeforeSend(PhBeforeSend(...))           // masking + volume guard, lot 3
}
PostHog.setup(config)
PostHog.optIn()
```

Core parameters left at their defaults: `flushAt` 20, `maxBatchSize` 50, `maxQueueSize` 1000, `flushIntervalSeconds` 30. The crash handler is the core's (`PostHogErrorTrackingAutoCaptureIntegration`), which chains the previous handler; **no custom handler** (Q5).

### Event sent

A single type: `$exception`. Properties set by the client: `$app_version`, `$os_version`, `$device_model`, `$locale`, `$is_identified`, `$recording_status`, `$geoip_disable`, `$exception_list` (type, masked value, mechanism, frames with `in_app`), level (`fatal` for a crash). The server adds `$lib` (`posthog-java`, kept, Q9), `$lib_version`, `$sent_at`, `$session_id`, `$process_person_profile`. Nothing else: no `identify`, no screen autocapture, no `$feature_flag_called`.

### Network (after consent only)

| Call | When | Default host |
| --- | --- | --- |
| `GET /array/<token>/config` | at every `setup()` | `eu-assets.i.posthog.com` |
| `POST /i/v1/analytics/events` (gzip, `Authorization: Bearer`) | sending the queue | `eu.i.posthog.com` |
| `POST /flags/?v=2` | only if the app calls `reloadFeatureFlags()` (lot 5) | `eu.i.posthog.com` |

> Conformance: the plan and gate G4 name the upload call `POST /batch`; this table names `POST /i/v1/analytics/events` (CN-C04).

Two hosts in production: the SDK replaces `eu.i.posthog.com` with `eu-assets.i.posthog.com` for `/config` only if the configured host is exactly the default one.

### Local storage

- Preferences: SharedPreferences `ph-<token>.xml` (anonymous identifier, `deviceId`, opt-out, `isIdentified`, cached flags and payloads). **Excluded from backup** (I11).
- Queue: `noBackupFilesDir/ph-queue/*.event` (≈ 0.5 KB for a simple event, ≈ 5.8 KB for an exception; 1000 max; deleted after sending). No age limit found in the core.
- Session identifier: in memory, renewed after 30 min of inactivity.

### Network error message

Convention for writing the app's HTTP errors: `HTTP <status> for <METHOD> <normalised path>: <API message ≤ 120 chars>`. No body, no query (`?q=`), no payload. Contract defined in lot 1.

## Invariants

| Id | Invariant (always true) | Tested by |
| --- | --- | --- |
| I1 | As long as consent is not `GRANTED`, `PostHog.setup` is not called: no PostHog network call, no `ph-*` file, no queue. | Lot 3 |
| I2 | After `Tracking.disable()` returns, no PostHog request is issued and the queue is empty (zero `.event`). | Lot 4 |
| I3 | Every exception message goes through `PhScrub.message` before leaving the device (`beforeSend`, the whole cause chain). | Lots 1 and 3 |
| I4 | The only events emitted are `$exception`; never `identify`, `$feature_flag_called` or screen capture. | Lot 3 |
| I5 | A crash produces exactly 1 fatal `$exception`, written to disk before the process dies and sent at the latest at the next launch if consent is `GRANTED`. | Lot 3 |
| I6 | The dependency graph contains neither `posthog-android` nor `.so`, and `fdroid scanner` reports 0 problems (source, release APK, R8 APK). | Lot 6 |
| I7 | No VNDB token, device name, VNDB account identifier or HTTP request/response body is sent. | Lots 1 and 3 |
| I8 | The remote config never has a blocking effect: absent, invalid or offline, the local default values apply. | Lot 5 |
| I9 | Debug builds never initialise PostHog. | Lot 3 |
| I10 | `Tracking.disable()` never runs on the main thread (it throws if called there). | Lot 4 |
| I11 | The `ph-*.xml` files are excluded from the Android backup. | Lot 6 |
| I12 | The remote config keys contain no secret (the payload is public for anyone who extracts the token from the APK). | Lot 5 |

## Global parameters

| Name | Default | Meaning | Where to configure |
| --- | --- | --- | --- |
| `POSTHOG_TOKEN` | empty | Public token of the production project, versioned in the code. Empty = `NoOpErrorReporter`, no telemetry. | Versioned constant in the code (`BuildConfig` or source), without a Gradle property (decided, Q22) |
| `POSTHOG_HOST` | `https://eu.i.posthog.com` | Ingestion host (EU). Do not change it: see network. | `BuildConfig`, fixed |
| Core version | 7.4.4 | `com.posthog:posthog`, pinned. | Gradle version catalog |
| `DRAIN_TIMEOUT_MS` | 3000 | Maximum wait for the empty queue before falling back to DROP. | constant, lot 4 |
| `MESSAGE_MAX_CHARS` | 300 | Maximum length of a masked message; range 50-1000; driven by the remote config. | constant + lot 5 |
| `ERROR_SAMPLE_RATE` | 1.0 | Share of non-fatal errors sent (0.0-1.0). Fatal errors always pass. | constant + lot 5 |
| `THROTTLE_MAX_PER_PROCESS` | 10 | Maximum non-fatal errors per process (proposal, not measured). | constant, lot 1 |
| `THROTTLE_MAX_PER_FINGERPRINT` | 2 | Maximum non-fatal errors per fingerprint and per process (proposal). | constant, lot 1 |
| `API_MESSAGE_MAX_CHARS` | 120 | Maximum length of the API message in an HTTP error. | constant, lot 1 |
| `RC_FLAG_KEY` | `vndba-config` | Key of the remote config flag. | constant, lot 5 |
| `RC_SCHEMA_VERSION` | 1 | Payload schema version understood by the app. | constant, lot 5 |
| Refresh | at every cold start | One `reloadFeatureFlags()` after `setup` (proposal, Q17). | lot 5 |
| Queue folder | `noBackupFilesDir/ph-queue` | Event storage. | lot 3 |

## Decision register

Final decisions (changed only with the agreement of the user). A decision marked **proposal** was not explicitly validated: the agent of a lot applies it and reports it in the PR.

| Qn | Decision (final state) | Lots |
| --- | --- | --- |
| Q1 | Back end = PostHog Cloud EU, free plan without card. Production project distinct from the test project. | 3, 5, 6 |
| Q2 | Passing `fdroid scanner` without any report is a mandatory condition. | 3, 6 |
| Q3 | Architecture P1: core `com.posthog:posthog` 7.4.4 + project code. Never `posthog-android`, no local copy of its sources. | 3, 6 |
| Q4 | Sentry dropped (and ACRA, which requires hosting). No more re-evaluation. | all |
| Q5 | No custom crash handler: the core's is enough (`autoCapture = true`, `flush()` at startup). | 3 |
| Q6 | Raw exception messages kept; only defensive masking; no custom exceptions. Residual leaks accepted for the MVP (see lot 1). | 1, 3 |
| Q7 | Deactivation = DRAIN with DROP fallback after 3 s. | 4 |
| Q8 | Strict opt-in: `setup` only if `GRANTED`; no server address editable by the user. | 2, 3, 4 |
| Q9 | `$lib` left at its default (deduced by the server). | 3 |
| Q10 | Remote config = "remote configuration" feature flag `vndba-config`, versioned JSON payload, local default values mandatory. | 5 |
| Q11 | `sendFeatureFlagEvent=false`, `preloadFeatureFlags=false`, `IDENTIFIED_ONLY`, `disableGeoIp=true`. | 3, 5 |
| Q12 | Class names = those of the prototypes (`PhContext`, `PhPrefs`, `PhScrub`, `PhHttp`, `Tracking`) for traceability. | 1, 3, 4 |
| Q13 | Modules: pure bricks and contracts in `:core:logging`, PostHog adapter in `:core:logging-posthog`. **Proposal.** | 1-6 |
| Q14 | Consent: dialog at first launch (after the welcome) + setting in the settings. Taken from the former validated plan. | 2 |
| Q15 | Client volume guard (per-process cap + deduplication by fingerprint). Principle validated, **values are a proposal**. | 1, 3 |
| Q16 | R8: `-dontobfuscate` and `-keepattributes SourceFile,LineNumberTable`, for readable traces without a mapping file. **Proposal.** | 6 |
| Q17 | Remote config re-read at every cold start, without throttling. **Proposal.** | 5 |
| Q18 | `ph-*.xml` excluded from the Android backup; the privacy policy lists the 2 hosts. | 6 |
| Q19 | Nothing is ever made secret in the remote config payload; changing the flag in production = deploying. | 5, 6 |
| Q20 | Split into 6 lots, one doc per lot, plus Index, Foundation, Acceptance recipe. | all |
| Q21 | Payload v1 = `schema_version`, `telemetry` (`error_sample_rate`, `max_message_chars`) and `min_supported_app_version`. No `features` object. | 5 |
| Q22 | Production token (public by design) versioned in the code, identical for F-Droid builds; empty = NoOpErrorReporter (tests, forks). Decided: no more Gradle property. | 3, 6 |
| Q23 | Canary build variant (outside F-Droid, test project, "Trigger a crash" item) for the real-crash recipe and the canary of each release. Proposal. | 6 |

> Conformance: Q14 (welcome screen), Q16 (`-dontobfuscate`), Q17, Q21 and Q23 conflict with, or are absent from, the current plan (CN-C02, CN-C03, CN-C07, CN-C08, CN-C12).

## Validated assumptions and sources

Measurements made on Robolectric/JVM with a local relay (`MockWebServer`) and a PostHog Cloud EU test project; the process death is simulated. Nothing was measured on a real device.

- F-Droid scanner (simulated with the SUSS rules): core 7.4.3 = 0 problems source / release APK / R8 APK; `posthog-android` 4.3.3 = 1 + 3. Exodus: 0 trackers for the core. APK: 1,405,083 B (release), 300,015 B (R8).
- Crash: event written to disk at death, never received before it (0/12), sent 30-95 ms afterwards if the network works; recovered at relaunch 18/18 with `flush()` at startup (≈ 0.55-1.2 s after `setup`, against 30.5-30.9 s without); same `distinct_id`, 1 `$exception`.
- Deactivation: normal DRAIN 119 ms; network cut: 3025 ms then DROP, 0 `.event`. A plain flush → optOut → close without waiting still sends 1 request 24-78 ms after the opt-out.
- Flags: `/flags/?v=2`; `getFeatureFlagPayload()` does not exist in 7.4.3; payload propagated in about ≤ 1 min; without an extended `PhPrefs` the flags are lost after a relaunch while offline.
- Masking: corpus of 25 cases, all green (lot 1). It comes from a synthetic corpus written by an agent, not from real VNDB data: it is not a leak frequency.
- The reports themselves (`RAPPORT.md` to `RAPPORT-4.md`, in the prototype folder of the user) stay outside these docs; the useful values are copied into the "References" tab of each lot.

> The "References" tabs of the original specifications were not part of the export that was translated (see Open points in the [README](README.md)).

Sources: [`posthog-android` repository](https://github.com/PostHog/posthog-android) (the `posthog` core is published there too), [`fdroidserver` (scanner)](https://gitlab.com/fdroid/fdroidserver).

### Open points

Ambiguities and gaps of the original, copied without resolution:

- Quota behaviour at the free-plan limit: "not read, to verify (lot 6)".
- Whether F-Droid accepts the core alone, and with which anti-features: a hypothesis, to ask F-Droid (lot 6).
- Q13, the values of Q15, Q16, Q17 and Q23 are proposals, not validated.
- The exact names of the PostHog API (constructor of `PostHogConfig`, `PersonProfiles`, `captureException`, ...) are read at compilation (lot 3).
- The 8-artifact dependency tree and all measurements were taken on 7.4.3; the original does not say whether 7.4.4 gives the same tree (it only says that 7.4.4 "exists, not tested").
