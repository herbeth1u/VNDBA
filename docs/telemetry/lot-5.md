# Telemetry lot 5: remote config through feature flags

Purpose: specify the reading of a small versioned payload from the `vndba-config` feature flag, with tolerant decoding and local defaults, and its use by the masking filter.
Status: draft for 5.0.0, last reviewed 2026-12-14

Translation of the French "Lot 5" specification. See the [foundation](00-foundation.md) for the shared decisions, vocabulary and invariants. On the roadmap this lot is T5.

## In brief

Goal: read, through a PostHog "remote configuration" feature flag (`vndba-config`), a small versioned JSON payload that sets the error sampling, the message length and a minimum app version. This reading is **tolerant**: anything missing or invalid falls back to local default values (I8). Unchanged: capture, masking, withdrawal of consent.

## Position

- **Branch**: `telemetry/lot-5-remote-config`.
- **Depends on**: lot 3 merged (and lot 4 if both modify `Tracking`).
- **Unblocks**: lot 6.
- **Risk**: medium. The 7.4.3 API has no `getFeatureFlagPayload()`: the reading goes through `getFeatureFlagResult`. The payload is public to anyone who extracts the token from the APK: no secret inside (I12).

> Conformance: the roadmap says T5 needs L1 and L2 and does not mention lot 3 (CN-C05). `RemoteConfig` holds VNDBA-specific content in a `:core` module (CN-C01) and its payload lacks the `genres` key (CN-C03).

## Consumes

| Source lot | Contract | Section |
| --- | --- | --- |
| Lot 3 | `TelemetrySettings`, `DefaultTelemetrySettings`, `PostHogErrorReporter(onEnabled)`, `PhPrefs` (Map/List persistence), `Tracking.isEnabled` | [Lot 3, "Exposes"](lot-3.md#exposes) |
| Lot 4 | `Tracking.disable()` erases `ph-<token>`: the values return to the defaults | [Lot 4, "Specification"](lot-4.md#specification) |
| Foundation | `RC_FLAG_KEY`, `RC_SCHEMA_VERSION`, `ERROR_SAMPLE_RATE`, `MESSAGE_MAX_CHARS`, I8, I12, Q10, Q17, Q21 | [Foundation](00-foundation.md) |

## Exposes

Module `:core:logging-posthog`.

```kotlin
data class RemoteConfigValues(
    val errorSampleRate: Double = 1.0,        // 0.0..1.0
    val maxMessageChars: Int = 300,           // 50..1000
    val minSupportedAppVersion: String? = null // normalised "major.minor.patch", or null
)

internal object RemoteConfigParser {
    /** Pure, never throws. Map, JSON String, or other (-> default values). */
    fun parse(payload: Any?): RemoteConfigValues
}

class RemoteConfig : TelemetrySettings {
    val values: StateFlow<RemoteConfigValues>   // starts on the default values
    override val errorSampleRate: Double        // = values.value.errorSampleRate
    override val maxMessageChars: Int
    internal fun refresh()                      // after enable(): reads the cache, then reloadFeatureFlags() once
    fun isUpdateRequired(currentVersionName: String): Boolean
}
```

Wiring: `PostHogErrorReporter(..., settings = remoteConfig, onEnabled = { remoteConfig.refresh() })`.

Payload v1 format (**authoritative**):

```json
{"schema_version": 1,
 "telemetry": {"error_sample_rate": 1.0, "max_message_chars": 300},
 "min_supported_app_version": "5.0.0"}
```

> Conformance: the class `RemoteConfig`, the key names, the flag `vndba-config` and the payload schema are VNDBA-specific (CN-C01). The payload has no `genres` key (CN-C03).

## Specification

### The flag

- Key `vndba-config`, type "remote configuration", created **by the user** in the interface of the production project (never by an agent), served at 100 % (`enabled = true`). In the test project, the flags `vndba-test-flag` (boolean) and `vndba-test-config` were used for the measurements. A missing or disabled flag gives the default values.
- The remote config is read **like an ordinary flag**: `PostHog.getFeatureFlagResult("vndba-config")` gives `enabled`, `variant`, `payload` (a `Map`, or a JSON string depending on the response). `getFeatureFlagPayload()` does not exist in 7.4.3.
- No `$feature_flag_called`: `sendFeatureFlagEvent = false` in the config, and also pass `false` to the call if the parameter exists.

### Schema v1 and tolerant decoding

| Field | Type | Default | Rule |
| --- | --- | --- | --- |
| `schema_version` | integer number ≥ 1 | required | absent, non-numeric or < 1 → **the whole payload is ignored** |
| `telemetry.error_sample_rate` | number | 1.0 | outside [0, 1] → brought to the bound; non-numeric or NaN → default |
| `telemetry.max_message_chars` | number | 300 | truncated to an integer, outside [50, 1000] → brought to the bound; non-numeric → default |
| `min_supported_app_version` | text | `null` | `\d+(\.\d+){0,2}` after removing any `-…` or `+…` suffix; otherwise `null` |
| any other key | anything | n/a | ignored |

Evolution rules: optional keys are **added** within v1, without ever changing the meaning of an existing key. An incompatible change uses a new flag key (`vndba-config-2`) read by a more recent version of the app; the old key is never reused. A `schema_version` greater than `RC_SCHEMA_VERSION` is read anyway, known keys only.

### Lifecycle (Q17, proposal)

1. After every successful `enable()`, `onEnabled` calls `refresh()`.
2. `refresh()` first reads the cache (`getFeatureFlagResult`, fed by `PhPrefs`): the values of the previous session are therefore applied **offline**.
3. Then a single `PostHog.reloadFeatureFlags { … }` per cold start (1 `POST /flags/?v=2`). On the response, re-read the flag and update `values`.
4. Network failure, missing flag, unreadable payload: `values` does not change; no retry, no error raised to the reporter.
5. No periodic refresh nor throttling. Consequence: a change takes effect at the next cold start (the server propagates it in about 1 min at most).

### Use of the values

- `PhBeforeSend` reads `settings.errorSampleRate` and `settings.maxMessageChars` at every event; fatal errors ignore sampling.
- `isUpdateRequired(v)` compares `major.minor.patch` numerically, missing parts = 0; true if `v` < minimum; false if the minimum is `null`. **No screen uses it in this feature**: the behaviour of a required update remains to be specified when a consumer exists.

### Offline and withdrawal

With the extended `PhPrefs`, values and payload survive an offline relaunch, even after a failed reload. Without it, a flag is lost. At withdrawal of consent, the preferences are erased (lot 4): `values` returns to the defaults at the next start.

## Steps

1. Read in the PostHog API: `getFeatureFlagResult` (shape of the result, real type of the payload), `reloadFeatureFlags` (callback), presence of a "do not send an event" parameter.
2. `RemoteConfigValues` and `RemoteConfigParser.parse` (pure, no PostHog), with the table of the Specification.
3. `RemoteConfig`: `values` (`MutableStateFlow`), `errorSampleRate`, `maxMessageChars`, `isUpdateRequired`.
4. `refresh()`: cache read, a single `reloadFeatureFlags`, update of `values`, all errors swallowed.
5. In DI: create a single `RemoteConfig` and build `PostHogErrorReporter(..., settings = remoteConfig, onEnabled = { remoteConfig.refresh() })`.
6. Tests (below). The bench tests of the prototype (payload reading, offline persistence) become tests of the repository.
7. Document in the repository the procedure to edit the flag (see [lot 6](lot-6.md)); never create the flag from the code or an agent.
8. Lot status in the [README](README.md).

## Tests

`RemoteConfigParserTest` (pure JUnit) and `RemoteConfigIntegrationTest` (Robolectric + `MockWebServer`, `/flags/?v=2` response of the reference shape).

| Case (parser) | Expected |
| --- | --- |
| v1 reference payload | `1.0`, `300`, `"5.0.0"` |
| `null`, empty string, list, number | default values |
| `schema_version` absent, `0`, `"1"` (text) | default values |
| payload given as a JSON string | same values as in Map form |
| `error_sample_rate`: `1.5` / `-0.2` / `"abc"` / NaN | `1.0` / `0.0` / `1.0` / `1.0` |
| `max_message_chars`: `10` / `5000` / `300.7` / `"x"` | `50` / `1000` / `300` / `300` |
| `min_supported_app_version`: `"5.1"` / `"v5"` / `"5.0.0-beta"` / `5` | `"5.1.0"` / `null` / `"5.0.0"` / `null` |
| unknown key, or `telemetry` absent | ignored; defaults for the missing part |
| `schema_version = 2` with valid v1 keys | v1 keys read |
| `isUpdateRequired("5.0.0")` with minimum `"5.0.1"` / `"5.0.0"` / `null` | true / false / false |
| `isUpdateRequired("4.9")`, `"10.0.0"` | numeric comparison (10 > 9) |

| Case (integration) | Expected | Invariant |
| --- | --- | --- |
| cold start | exactly 1 `POST /flags/?v=2`, body limited to `$anon_distinct_id`, `$device_id`, `distinct_id`, `geoip_disable`, `api_key`, `groups`, `timezone` | I4 |
| response with the flag and its payload | `values` updated; the sampling and the length of `PhBeforeSend` follow | - |
| no `$feature_flag_called` sent | 0 events of this type | I4 |
| offline relaunch after a successful response | same values, 0 visible failure | I8 |
| error response (500, invalid JSON, cut) | previous values kept, no exception | I8 |
| flag disabled or absent from the response | default values | I8 |
| consent not granted | 0 `/flags` requests | I1 |
| after `disable()` then restart | default values | - |

## Acceptance measurement and criteria

**Measurement to replay** (outside the repository, results copied into the PR): against the test project, with `vndba-test-config` and the reference payload: (1) reading of the payload; (2) offline relaunch: values kept; (3) change of the payload in the interface by the user, then relaunch of the app: new value read. Reference: propagation ≤ about 1 min, seen at the first query. The propagation of `/config` (5 min cache) is not measured: to confirm in lot 6. Step (3) requires an action of the user; without it, the lot is accepted on (1) and (2) and step (3) is postponed to lot 6.

Criteria:

- Tests green; build, lint and tests of the repository green.
- Text search: no flag reading outside `RemoteConfig`; no call to `isFeatureEnabled` nor `$feature_flag_called`.
- The reference payload contains no secret (I12), checked by reading.
- Local default values present and tested for each field (I8).

## Corrections made

No correction made so far. One line per correction: what, why, evidence, lots impacted.

### Open points

Ambiguities and gaps of the original, copied without resolution:

- The behaviour of a required update (`isUpdateRequired`) is "to specify when a consumer exists"; no screen uses it.
- The propagation of `/config` (5 min cache) is not measured: to confirm in lot 6.
- The refresh at every cold start (Q17) is a **proposal**; a throttling is the lever if the quota is a concern.
- The shape of the `getFeatureFlagResult` result and the real type of the payload are read at compilation (step 1).
- Step (3) of the acceptance measurement depends on an action of the user.
