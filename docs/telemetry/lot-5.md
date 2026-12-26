# Telemetry lot 5 (T5): remote configuration through feature flags

Purpose: specify how the app reads its remote configuration from PostHog feature flags, one flag per property, how every value is cached locally in DataStore, and how the rest of the app reads it.
Status: Superseded by [LT](../specs/LT/README.md) on 2026-12-26. Kept because the specifications of earlier lots link to it.

## Identification
- Needs: T3 (and, through T2, LL for the default privacy policy URL). Base: `v5`. If T4 changes the reporter in the same period, T5 merges after it.
- Consumes: `TelemetrySettings` and `AppTelemetrySettings` of [lot 3](lot-3.md#exposes), the use case of [lot 2](lot-2.md#exposes), `TEL-7`, `TEL-13`, `TEL-16`, `TEL-I8`, `TEL-I12`, `TEL-I13` of the [foundation](00-foundation.md), and the keys in [preferences](../product/preferences.md#remote-configuration).
- Exposes: `RemoteConfigRepository` and its typed values, read by `AppTelemetrySettings` (sampling, message length), by the welcome screen of lot 2 (privacy policy URL) and by the Tags tab of lot L9 (genres).
- Risk: medium. PostHog 7.4.4 has no `getFeatureFlagPayload`: the flags are read through `getFeatureFlagResult`. Every value is public for anyone who extracts the token from the APK: no secret inside (`TEL-I12`).

## Scope
In: the eighteen flags below (the five of the telemetry and of the application, and the thirteen `vndb_*` flags of the VNDB client), their decoding, the DataStore cache and its data source, the repository and its Koin module, the generic flag reader (interface in `:core:logging`, PostHog implementation in `:core:logging-posthog`), the refresh after the SDK is enabled, and the switch of `AppTelemetrySettings` from constants to the cached values.
How the thirteen `vndb_*` values reach `VndbClientSettings` is an open point of this lot (see the last section): lot L2 binds the defaults and reads nothing.
Out: any screen that uses `min_supported_app_version` (no consumer yet), the page behind `privacy_policy_url` (lot LL), the creation of the flags in PostHog (done by the owner, see lot 6).

## Modules touched
| Module | Change |
|---|---|
| `:core:logging` | generic `FeatureFlagReader` interface (no VNDBA name) |
| `:core:logging-posthog` | the PostHog implementation of `FeatureFlagReader` |
| `:data:config` | `RemoteConfigRepository`, `RemoteConfigDataSource` (DataStore cache), flag keys, defaults, decoding |
| `:domain:telemetry` | the use case asks the repository to refresh after a successful enable; `AppTelemetrySettings` reads the cached values instead of the two constants of lot 3 |

Edges: `:data:config` to `:core:logging` (the interface only); `:domain:telemetry` to `:data:config` and `:core:logging`. Checked against `ARCH-DEP-1`. The flag keys and the defaults are VNDBA-specific and therefore live in `:data:config`, never in `:core` (`ARCH-DEP-3`). `RemoteConfigRepository` does not implement `TelemetrySettings`: the interface is implemented only by `AppTelemetrySettings`, which is the single source of the reporter parameters.

## Rules applied
`TEL-7`, `TEL-13`, `TEL-16`, `TEL-I8`, `TEL-I12`, `TEL-I13`; `PREF-1`, `PROD-7`; `ARCH-MOD-4` (Repository and DataSource).

## Exposes
```kotlin
// :core:logging (generic interface; implemented in :core:logging-posthog)
interface FeatureFlagReader {
    /** Payload of a flag, or null if the SDK is not set up or the flag is absent from the response. A disabled flag that carries a payload returns it. Never throws. */
    fun payload(key: String): Any?
    /** One request for all the flags. True if a response was received, false otherwise (also if the SDK is not set up). Never throws. */
    suspend fun reload(): Boolean
}

// :data:config
data class RemoteConfig(
    val errorSampleRate: Double = 1.0,           // 0.0..1.0
    val maxMessageChars: Int = 300,              // 50..1000
    val minSupportedAppVersion: String? = null,  // "major.minor.patch" or null
    val genres: List<String> = DEFAULT_GENRES,   // see preferences
    val privacyPolicyUrl: String = DEFAULT_PRIVACY_POLICY_URL,   // https URL, fixed by lot LL
    // The thirteen members of VndbClientSettings (lot L2), no upper bound
    val vndbBucketCapacity: Int = 10,            // at least 1
    val vndbBucketRefillMs: Int = 1600,          // at least 1
    val vndbMaxRetries: Int = 3,                 // at least 0
    val vndbBackoffSeconds: List<Double> = listOf(2.0, 4.0, 8.0),   // each above 0, at least vndbMaxRetries long
    val vndbMaxRetryAfterSeconds: Int = 30,      // at least 0
    val vndbMaxPages: Int = 500,                 // at least 1
    val vndbMaxResultsPerPage: Int = 100,        // at least 1
    val vndbMaxFilterPredicates: Int = 1000,     // at least 1
    val vndbMaxIdsInOr: Int = 100,               // at least 1
    val vndbConnectTimeoutSeconds: Double = 10.0, // above 0
    val vndbSocketTimeoutSeconds: Double = 10.0, // above 0
    val vndbCallTimeoutSeconds: Double = 15.0,   // at least 0, 0 means none
    val vndbMaxErrorBodyChars: Int = 200,        // at least 0
)

class RemoteConfigRepository(dataSource: RemoteConfigDataSource, flags: FeatureFlagReader) {
    /** Reactive, from the DataStore cache. The defaults for every value that was never fetched. */
    val config: Flow<RemoteConfig>
    /** One read of the cache each, with the default when nothing was ever fetched. No scope, no copy. */
    suspend fun errorSampleRate(): Double
    suspend fun maxMessageChars(): Int
    suspend fun privacyPolicyUrl(): String
    suspend fun isUpdateRequired(currentVersionName: String): Boolean
    /** One reload, then the values are decoded and written to the cache. */
    suspend fun refresh()
}
```

`DEFAULT_ERROR_SAMPLE_RATE` (1.0) and `DEFAULT_MAX_MESSAGE_CHARS` (300), the two constants of lot 3, move into `:data:config` as the defaults of `RemoteConfig`; there is one default per property and it is not repeated anywhere.

## Specification

### The flags
Status: Decided (the flags, the rule, the names).

A flag is one property. Its payload is a single JSON value whose format never changes. There is no schema version, no flag that groups several properties, and no payload that gains keys. A new property is a new flag. The `telemetry.` prefix is for the properties of the telemetry only: a flag that governs something else is named without it.

| Flag key | Payload | Default | Decoding |
|---|---|---|---|
| `telemetry.error_sample_rate` | number | 1.0 | outside [0, 1] is brought to the bound; not a number, or NaN, is invalid |
| `telemetry.max_message_chars` | number | 300 | truncated to an integer, outside [50, 1000] is brought to the bound; not a number is invalid |
| `min_supported_app_version` | text | none | `\d+(\.\d+){0,2}` after removing any suffix that starts with `-` or `+`, normalised to `major.minor.patch`; otherwise invalid |
| `genres` | list of text | the default genres of [preferences](../product/preferences.md#remote-configuration) | entries that are not text are dropped; an empty result is invalid |
| `privacy_policy_url` | text | `DEFAULT_PRIVACY_POLICY_URL`, fixed by lot LL | an absolute URL with the `https` scheme, a host, and at most 2048 characters; otherwise invalid |
| `vndb_bucket_capacity` | number | 10 | truncated to an integer, below 1 is invalid, **no upper bound**; not a number is invalid |
| `vndb_bucket_refill_ms` | number | 1600 | truncated to an integer, below 1 is invalid, no upper bound |
| `vndb_max_retries` | number | 3 | truncated to an integer, below 0 is invalid, no upper bound |
| `vndb_backoff_seconds` | list of numbers | `[2, 4, 8]` | entries that are not numbers above 0 make the flag invalid; a list shorter than the retries in force is invalid |
| `vndb_max_retry_after_seconds` | number | 30 | truncated to an integer, below 0 is invalid, no upper bound |
| `vndb_max_pages` | number | 500 | truncated to an integer, below 1 is invalid, no upper bound |
| `vndb_max_results_per_page` | number | 100 | truncated to an integer, below 1 is invalid, no upper bound |
| `vndb_max_filter_predicates` | number | 1000 | truncated to an integer, below 1 is invalid, no upper bound |
| `vndb_max_ids_in_or` | number | 100 | truncated to an integer, below 1 is invalid, no upper bound |
| `vndb_connect_timeout_seconds` | number | 10 | not above 0 is invalid, no upper bound |
| `vndb_socket_timeout_seconds` | number | 10 | not above 0 is invalid, no upper bound |
| `vndb_call_timeout_seconds` | number | 15 | below 0 is invalid, 0 means no call timeout, no upper bound |
| `vndb_max_error_body_chars` | number | 200 | truncated to an integer, below 0 is invalid, no upper bound |

- `min_supported_app_version` is the minimum version of the whole application, not of the telemetry: that is why it carries no prefix.
- The `vndb_*` flags govern the VNDB client, not the telemetry, so they carry the prefix `vndb_` and not `telemetry.`. They are the members of `VndbClientSettings` of lot L2 ([ADR 0022](../decisions/0022-vndb-client-in-two-support-modules.md)). A value below the minimum of its row is invalid and the default applies; a value above any bound is not rejected, because the owner chose no upper bound (a capacity above 13 can exceed 200 requests per 5 minutes).
- The flags are of the PostHog type "remote configuration", created by the owner in the interface of the production project, never by an agent or from the code, and served at 100 %.
- The payload can reach the app as a parsed value or as a JSON string, depending on the response: the decoder accepts both.
- `getFeatureFlagResult` is called without sending `$feature_flag_called` (`sendFeatureFlagEvent = false` in the configuration, and `false` for the call too when the parameter exists).
- The `privacy_policy_url` is opened in the browser with `ACTION_VIEW`, never in a `WebView`; the `https` rule is what makes a remote value safe to open.

### Local cache
Status: Decided (the cache, its independence, its survival of a refusal and the three-way rule of the table).

PostHog keeps no flag cache between processes ([Local storage](00-foundation.md#local-storage)). The project therefore stores every value itself (`TEL-16`):
- `RemoteConfigDataSource` owns a DataStore. One key per property, so each value is written and read independently: `error_sample_rate` (double), `max_message_chars` (int), `min_supported_app_version` (text), `genres` (a JSON array in a text key), `privacy_policy_url` (text), and one key per `vndb_*` flag (an int, a double, or for `vndb_backoff_seconds` a JSON array in a text key). The stored value is the decoded one.
- `RemoteConfigRepository.config` is built from the flows of these keys, with the default for a key that is absent. The `suspend` reads (`errorSampleRate()` and the others) take the first element of that flow: the repository keeps no coroutine scope and no copy of the values.
- The cache is read at every start, with or without network and **with or without consent**: a value already fetched is local data of the app, and reading it needs no consent. A refusal or a withdrawal never clears it (`TEL-I13`). Only the fetch needs the consent.
- The cache has no expiry: a value stays until a later fetch replaces or removes it.

What a successful reload writes, flag by flag:

| State of the flag in the response | Effect on its key |
|---|---|
| Present and valid, **disabled or not** | the decoded value is written: a disabled flag that carries a value is stored like any other |
| Present but malformed (invalid) | the key is left as it is: the last good value stays |
| Absent from the response | the key is removed: the default applies |

A failed reload (no network, error status, unreadable response) writes nothing. One flag never affects the others.

### Lifecycle (`TEL-13`)
1. After a successful enable, `UpdateTrackingWithConsentUseCase` calls `RemoteConfigRepository.refresh()` (Decided: the use case is where consent-gated behaviours start). Since the use case runs at every cold start with a stored `GRANTED`, the configuration is fetched once per cold start.
2. `refresh()` calls `FeatureFlagReader.reload()`: one request `POST /flags/?v=2` for all the flags. If it returns `false`, nothing else happens. Otherwise it reads the eighteen payloads, decodes them and writes the cache as in the table above.
3. Network failure, missing flag, unreadable payload: the cache does not change for that case. No retry, no error raised to the reporter.
4. No periodic refresh. A change takes effect at the next cold start (the server serves it in about one minute, measured on the prototype), and is stored for the starts after it.
5. Without consent, nothing is fetched. The cached values, or the defaults if there are none, apply.

Offline at startup the cached values apply; on a first launch with no network, the defaults apply.

### Use of the values
- `AppTelemetrySettings` (lot 3) returns `errorSampleRate()` and `maxMessageChars()` of the repository, so `PhBeforeSend` reads the latest values at every event. Fatal errors ignore the sampling.
- `isUpdateRequired(v)` compares `major.minor.patch` numerically, a missing part counting as 0. It is true when `v` is below the minimum and false when there is no minimum. No screen uses it yet: the behaviour of a required update is to specify when a consumer exists.
- The welcome screen and the Preferences row of lot 2 open `privacyPolicyUrl()`.
- The Tags tab (lot L9) reads `genres`. Its comparison with the VN tag names is case-insensitive.

### Operation
Editing a flag is deploying: VNDBA reads the production project only. A new value format is first tried in the test project with the independent shell app (`TEL-14`), then applied to the production project (procedure in lot 6). Never put a secret in a flag.

## Steps
1. Read in the 7.4.4 API: `getFeatureFlagResult` (shape of the result, real type of the payload), `reloadFeatureFlags` (callback), the parameter that avoids the event.
2. `FeatureFlagReader` and its PostHog implementation in `:core:logging-posthog`, with a `suspend` wrapper around the reload callback that returns whether a response arrived.
3. `:data:config`: the decoders (pure functions), `RemoteConfigDataSource` (DataStore), `RemoteConfigRepository`, Koin module. Move the two default constants of lot 3 here.
4. `AppTelemetrySettings`: read the two values from the repository. Add the refresh to the use case.
5. Tests below.

## Tests
Decoder tests are pure JUnit. Integration tests use `mockwebserver3` with a `/flags/?v=2` response of the reference shape, and a real DataStore file in a temporary folder.

| Decoder case | Expected |
|---|---|
| `telemetry.error_sample_rate`: `0.5` / `1.5` / `-0.2` / `"abc"` / NaN / `null` | `0.5` / `1.0` / `0.0` / invalid / invalid / absent |
| `telemetry.max_message_chars`: `300` / `10` / `5000` / `300.7` / `"x"` | `300` / `50` / `1000` / `300` / invalid |
| `min_supported_app_version`: `"5.1"` / `"v5"` / `"5.0.0-beta"` / `5` | `"5.1.0"` / invalid / `"5.0.0"` / invalid |
| `genres`: `["Action","Drama"]` / `[]` / `["Action", 3]` / `"Action"` | that list / invalid / `["Action"]` / invalid |
| `privacy_policy_url`: `"https://example.org/p"` / `"http://example.org"` / `"javascript:alert(1)"` / `"https://"` / 3000 characters / `5` | accepted / invalid / invalid / invalid / invalid / invalid |
| The same values given as JSON strings | same results as the parsed form |
| `isUpdateRequired("5.0.0")` with minimum `"5.0.1"` / `"5.0.0"` / none | true / false / false |
| `isUpdateRequired("4.9")`, `"10.0.0"` | numeric comparison (10 is above 9) |
| `vndb_bucket_capacity`: `7` / `0` / `50` / `7.9` / `1000000` / `"x"` | `7` / invalid / `50` / `7` / `1000000` / invalid |
| `vndb_backoff_seconds`: `[2,4,8]` / `[0,1]` / `[1,"x"]` / `[]` with `vndb_max_retries` 3 | that list / invalid / invalid / invalid (shorter than the retries) |

| Integration case | Expected | Invariant |
|---|---|---|
| Cold start with consent | exactly one `POST /flags/?v=2`; its body holds only the SDK identifiers, `geoip_disable`, `api_key`, `groups` and `timezone` | `TEL-I4` |
| Response with the eighteen flags | the cache holds the eighteen values; `AppTelemetrySettings` and the sampling and length of `PhBeforeSend` follow | - |
| Restart without network after a fetch | the cached values are read, with no request | `TEL-I8`, `TEL-16` |
| Refusal after a fetch (`reload()` with a refused consent, stop of lot 4) | the cache is intact and still read; zero `/flags` request | `TEL-I13`, `TEL-I1` |
| Consent never granted, empty cache | the defaults; zero `/flags` request | `TEL-I1`, `TEL-I8` |
| No `$feature_flag_called` | zero events of this type | `TEL-I4` |
| Error response (500, invalid JSON, cut) | the cache is unchanged, no exception | `TEL-I8` |
| One flag invalid, the eighteen others valid | the invalid one keeps its previous value, the others are written | `TEL-I8`, `TEL-16` |
| Flag absent from a successful response | its key is removed, so its default applies | `TEL-I8` |
| Flag disabled but carrying a valid value | the value is stored and read | `TEL-I8` |
| Nothing ever fetched, or an unreadable DataStore file | the defaults | `TEL-I8` |
| Reads of the repository | every read is a `suspend` function; no `runBlocking` and no coroutine scope in the repository (text search) | `PROD-7` |

Property `P3` of the [acceptance recipe](acceptance.md): random payloads never make a decoder throw, and the values stay in their ranges.

## Acceptance criteria
- Tests pass, with the build and the guards of the repository.
- Text search: no flag is read outside `RemoteConfigRepository` and its data source; no call to `isFeatureEnabled`; no `$feature_flag_called`; the cache is never cleared by a consent change.
- Defaults present and tested for each property (`TEL-I8`).
- No secret in any flag value (`TEL-I12`), checked by reading.
- Measurement with the independent shell app against the test project, once the owner has created the flags there: the values are read; the owner changes one value in the interface, the app is relaunched, and the new value is read (reference: about one minute, JVM prototype). This step needs an action of the owner; without it the lot is accepted on the first part and the second is moved to lot 6.

## Open points
- How the cached values of the thirteen `vndb_*` flags reach the binding of `VndbClientSettings` in `:support:vndbclient` without blocking startup (`PROD-7`) and without `:support:vndbclient` depending on `:data:config` (a `:support` module depends only on `:core` and other `:support` modules, `ARCH-MOD-6`). Until this lot answers it, `vndbClientModule` binds `VndbClientSettings()` with the defaults and nothing reads a remote value.
- The address of the token page, `TOKEN_PAGE_URL` (`https://vndb.org/u/tokens`, a constant of `LoginRoute.kt` in `:feature:login` since lot L4, which [lot L5](../specs/L5/contracts.md#8-the-banner-of-domaindesignsystem) moves to `VndbLinks.kt` of `:domain:web`), migrates to the remote configuration in this lot. Decided (owner, review of the pull request 185, 2026-12-22). To specify before starting: the key of the flag; whether its decoding is the one of `privacy_policy_url` or also restricts the host to `vndb.org`, because the user creates a token on that page; how `:feature:login` and `:feature:vnlist` read the value (their Routes open the page today). The table of the flags and every count of "eighteen" then change with it.
- The two ages of the synchronisation of the list, `FRESH_SECONDS` (300) and `FULL_READ_SECONDS` (86,400), constants of `VnListSyncPlan.kt` in `:data:vnlist` specified by [lot L5](../specs/L5/behaviour.md#parameters), migrate to the remote configuration in this lot. Decided (owner, review of the pull request 190, 2026-12-23). To specify before starting: the keys of the two flags; their minimum, and whether they have a maximum; how `:data:vnlist` receives the values (it depends on no `:data:config` today, and `SyncVnListUseCase` of `:domain:vnlist` can pass them to `sync`). The table of the flags and every count of "eighteen" then change with them.
- Whether a `vndb_*` value has an upper bound: the owner chose none, and a capacity above 13 can exceed the API limit.
- Whether the 7.4.4 core returns the payload of a flag whose `enabled` is `false`, and in which shape: to read at compilation and to check with the shell app. If it does not, a disabled flag reads as absent and the default applies.
- The shape of the result of `getFeatureFlagResult` and the real type of the payload: read at compilation (step 1).
- The behaviour of a required update (`isUpdateRequired`): when a consumer exists.
- The propagation of `/config` (5 minute cache) is not measured: lot 6.
- A cached value is never invalidated by time. Whether a very old cache should be ignored: to decide if the need appears.
