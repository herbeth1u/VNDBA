# Telemetry lot 5 (T5): remote configuration through feature flags

Purpose: specify how the app reads its remote configuration from PostHog feature flags, one flag per property, with tolerant decoding and local defaults, and how the masking filter uses it.
Status: draft for 5.0.0, last reviewed 2026-12-14

## Identification
- Needs: T3. Base: `v5`. If T4 changes the reporter in the same period, T5 merges after it.
- Consumes: `TelemetrySettings` and the generic reader slot of [lot 3](lot-3.md#exposes), the use case of [lot 2](lot-2.md#exposes), `TEL-7`, `TEL-13`, `TEL-I8`, `TEL-I12` of the [foundation](00-foundation.md), and the keys in [preferences](../product/preferences.md#remote-configuration).
- Exposes: `RemoteConfigRepository` and its typed values, read by lot 3 (sampling, message length) and by the Tags tab of lot L9 (genres).
- Risk: medium. PostHog 7.4.4 has no `getFeatureFlagPayload`: the flags are read through `getFeatureFlagResult`. Every value is public for anyone who extracts the token from the APK: no secret inside (`TEL-I12`).

## Scope
In: the four flags below, their decoding, the repository and its Koin module, the generic flag reader (interface in `:core:logging`, PostHog implementation in `:core:logging-posthog`), the refresh after the SDK is enabled, the use of the values by `PhBeforeSend`.
Out: any screen that uses `telemetry.min_supported_app_version` (no consumer yet), the creation of the flags in PostHog (done by the owner, see lot 6).

## Modules touched
| Module | Change |
|---|---|
| `:core:logging` | generic `FeatureFlagReader` interface (no VNDBA name) |
| `:core:logging-posthog` | the PostHog implementation of `FeatureFlagReader` |
| `:data:config` | `RemoteConfigRepository`, `RemoteConfigDataSource`, flag keys, defaults, decoding |
| `:domain:telemetry` | the use case asks the repository to refresh after a successful enable |
| `:app` | Koin wiring: `TelemetrySettings` is bound to the repository |

Edges: `:data:config` to `:core:logging` (the interface only); `:domain:telemetry` to `:data:config` and `:core:logging`. Checked against `ARCH-DEP-1`. The flag keys and the defaults are VNDBA-specific and therefore live in `:data:config`, never in `:core` (`ARCH-DEP-3`).

## Rules applied
`TEL-7`, `TEL-13`, `TEL-I8`, `TEL-I12`; `PREF-1`, `PROD-7`; `ARCH-MOD-4` (Repository and DataSource).

## Exposes
```kotlin
// :core:logging (generic interface; implemented in :core:logging-posthog)
interface FeatureFlagReader {
    /** Payload of a flag, or null if the SDK is not set up, the flag is absent or disabled. Never throws. */
    fun payload(key: String): Any?
    /** One request for all the flags. Does nothing if the SDK is not set up. Never throws. */
    suspend fun reload()
}

// :data:config
data class RemoteConfig(
    val errorSampleRate: Double = 1.0,           // 0.0..1.0
    val maxMessageChars: Int = 300,              // 50..1000
    val minSupportedAppVersion: String? = null,  // "major.minor.patch" or null
    val genres: List<String> = DEFAULT_GENRES,   // see preferences
)

class RemoteConfigRepository(dataSource: RemoteConfigDataSource) : TelemetrySettings {
    val config: StateFlow<RemoteConfig>          // starts on the defaults
    override val errorSampleRate: Double         // = config.value.errorSampleRate
    override val maxMessageChars: Int
    suspend fun refresh()                        // one reload, then reads the four flags
    fun isUpdateRequired(currentVersionName: String): Boolean
}
```

## Specification

### The flags
Status: Decided (the three telemetry flags and the rule), Open (the name of the genres flag).

A flag is one property. Its payload is a single JSON value whose format never changes. There is no schema version, no flag that groups several properties, and no payload that gains keys. A new property is a new flag.

| Flag key | Payload | Default | Decoding |
|---|---|---|---|
| `telemetry.error_sample_rate` | number | 1.0 | outside [0, 1] is brought to the bound; not a number, or NaN, gives the default |
| `telemetry.max_message_chars` | number | 300 | truncated to an integer, outside [50, 1000] is brought to the bound; not a number gives the default |
| `telemetry.min_supported_app_version` | text | none | `\d+(\.\d+){0,2}` after removing any `-…` or `+…` suffix, normalised to `major.minor.patch`; otherwise none |
| `genres` | list of text | the default genres of [preferences](../product/preferences.md#remote-configuration) | entries that are not text are dropped; an empty result gives the default list |

- The flags are of the PostHog type "remote configuration", created by the owner in the interface of each project, never by an agent or from the code, and served at 100 %.
- A missing or disabled flag gives its default. A flag that cannot be decoded gives its default and does not affect the others.
- The payload can reach the app as a parsed value or as a JSON string, depending on the response: the decoder accepts both.
- `getFeatureFlagResult` is called without sending `$feature_flag_called` (`sendFeatureFlagEvent = false` in the configuration, and `false` for the call too when the parameter exists).

### Lifecycle (`TEL-13`)
1. After a successful enable, `UpdateTrackingWithConsentUseCase` calls `RemoteConfigRepository.refresh()` (Decided: the use case is where consent-gated behaviours start). Since the use case runs at every cold start with a stored `GRANTED`, the configuration is read once per cold start.
2. `refresh()` calls `FeatureFlagReader.reload()`: one request `POST /flags/?v=2` for all the flags. Then it reads the four payloads, decodes them and updates `config`.
3. Network failure, missing flag, unreadable payload: `config` does not change. No retry, no error raised to the reporter.
4. No periodic refresh. A change takes effect at the next cold start (the server serves it in about one minute, measured on the prototype).
5. Without consent, nothing is read: the defaults apply.

Offline at startup the defaults apply, because the SDK keeps no flag cache between processes ([Local storage](00-foundation.md#local-storage)).

### Use of the values
- `PhBeforeSend` reads `errorSampleRate` and `maxMessageChars` at every event. Fatal errors ignore the sampling.
- `isUpdateRequired(v)` compares `major.minor.patch` numerically, a missing part counting as 0. It is true when `v` is below the minimum and false when there is no minimum. No screen uses it yet: the behaviour of a required update is to specify when a consumer exists.
- The Tags tab (lot L9) reads `genres`. Its comparison with the VN tag names is case-insensitive.

### Operation
Editing a flag is deploying: VNDBA reads the production project only. A new value format is first tried in the test project with the independent shell app (`TEL-14`), then applied to the production project (procedure in lot 6). Never put a secret in a flag.

## Steps
1. Read in the 7.4.4 API: `getFeatureFlagResult` (shape of the result, real type of the payload), `reloadFeatureFlags` (callback), the parameter that avoids the event.
2. `FeatureFlagReader` and its PostHog implementation in `:core:logging`, with a `suspend` wrapper around the reload callback.
3. `:data:config`: the decoders (pure functions), `RemoteConfigDataSource`, `RemoteConfigRepository`, Koin module; bind `TelemetrySettings` to the repository.
4. Add the refresh to the use case.
5. Tests below.

## Tests
Decoder tests are pure JUnit. Integration tests use `mockwebserver3` with a `/flags/?v=2` response of the reference shape.

| Decoder case | Expected |
|---|---|
| `telemetry.error_sample_rate`: `0.5` / `1.5` / `-0.2` / `"abc"` / NaN / `null` | `0.5` / `1.0` / `0.0` / `1.0` / `1.0` / `1.0` |
| `telemetry.max_message_chars`: `300` / `10` / `5000` / `300.7` / `"x"` | `300` / `50` / `1000` / `300` / `300` |
| `telemetry.min_supported_app_version`: `"5.1"` / `"v5"` / `"5.0.0-beta"` / `5` | `"5.1.0"` / none / `"5.0.0"` / none |
| `genres`: `["Action","Drama"]` / `[]` / `["Action", 3]` / `"Action"` | that list / default / `["Action"]` / default |
| The same values given as JSON strings | same results as the parsed form |
| `isUpdateRequired("5.0.0")` with minimum `"5.0.1"` / `"5.0.0"` / none | true / false / false |
| `isUpdateRequired("4.9")`, `"10.0.0"` | numeric comparison (10 is above 9) |

| Integration case | Expected | Invariant |
|---|---|---|
| Cold start with consent | exactly one `POST /flags/?v=2`; its body holds only the SDK identifiers, `geoip_disable`, `api_key`, `groups` and `timezone` | `TEL-I4` |
| Response with the four flags | `config` updated; the sampling and the length of `PhBeforeSend` follow | - |
| No `$feature_flag_called` | zero events of this type | `TEL-I4` |
| Error response (500, invalid JSON, cut) | previous values kept, no exception | `TEL-I8` |
| One flag invalid, three valid | the invalid one has its default, the others are applied | `TEL-I8` |
| Flag disabled or absent | its default | `TEL-I8` |
| Consent not granted | zero `/flags` request | `TEL-I1` |
| Offline start | the defaults | `TEL-I8` |

Property `P3` of the [acceptance recipe](acceptance.md): random payloads never make a decoder throw, and the values stay in their ranges.

## Acceptance criteria
- Tests pass, with the build and the guards of the repository.
- Text search: no flag is read outside `RemoteConfigDataSource`; no call to `isFeatureEnabled`; no `$feature_flag_called`.
- Defaults present and tested for each property (`TEL-I8`).
- No secret in any flag value (`TEL-I12`), checked by reading.
- Measurement with the independent shell app against the test project, once the owner has created the flags there: the values are read; the owner changes one value in the interface, the app is relaunched, and the new value is read (reference: about one minute, JVM prototype). This step needs an action of the owner; without it the lot is accepted on the first part and the second is moved to lot 6.

## Open points
- The key of the genres flag: `genres` is the current key in [preferences](../product/preferences.md). Whether it takes a namespace is to decide.
- The behaviour of a required update (`isUpdateRequired`): when a consumer exists.
- The shape of the result of `getFeatureFlagResult` and the real type of the payload: read at compilation (step 1).
- The propagation of `/config` (5 minute cache) is not measured: lot 6.
