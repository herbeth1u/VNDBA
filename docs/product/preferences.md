# Preferences and remote configuration

Purpose: list every preference and remote-config key, their defaults, where they are stored, and the startup rule.
Status: draft for 5.0.0, last reviewed 2026-12-14

## Startup rule
Status: Decided (defaults), Recommended (snapshot).
- PREF-1: every preference and every remote-config key has a local default value. No preference and no remote-config value can block startup.
- PREF-2: a snapshot of the preferences is read once, asynchronously, behind the splash screen (`core-splashscreen`). The remote configuration is fetched in the background and only replaces defaults.
- Measurement (emulator, indicative): a cold blocking DataStore read took 104 ms median with a stored choice and 36 ms without a file on API 36; 22 to 53 ms on API 26.
- PREF-3: preferences are stored in DataStore, owned by the `:data` module `:data:preferences`. The remote configuration is stored in `:data:config`. Module names are indicative. See [modules](../architecture/modules.md).

## Preferences
Every preference needs a default. Defaults that the project owner has not decided are written "To specify in L6": they must be fixed there, never guessed in code.

| Preference | Values | Default | Stored in |
|---|---|---|---|
| Theme (dark mode) | To specify in L6 (dark, light, follow system) | To specify in L6 | DataStore, `:data:preferences` |
| Default spoiler level | "Hide spoilers", "Show minor spoilers", "Spoil me!" (these match the kana spoiler levels) | "Hide spoilers" | DataStore, `:data:preferences` |
| "Spoil me if finished" | on / off | To specify in L6 | DataStore, `:data:preferences` |
| "Always show NSFW content" | checked / unchecked. NSFW content is blurred when the preference is NOT checked. The `sexual` and `violence` thresholds that define NSFW are to specify in L6. | To specify in L6 | DataStore, `:data:preferences` |
| "Reset filters at startup" | on / off. Description: "Resets all your filters (but not the sort order) in your VN list every time the app starts." When on, the filters are not persisted. | To specify in L6 | DataStore, `:data:preferences` |
| Titles language | romanized / original | To specify in L6 | DataStore, `:data:preferences` |
| Telemetry consent | unknown / granted / denied | unknown (no choice made yet) | DataStore, `:data:consent` |

Notes:
- The title rule of the API: romanized title is `title`, original title is `alttitle ?: title`.
- The consent is first asked on the welcome screen at first launch (`:feature:welcome`), then changed by a switch "Send crash reports" in Settings, Preferences. Both write through `ConsentRepository`. Their behaviour is in [telemetry lot 2](../telemetry/lot-2.md) and [ADR 0015](../decisions/0015-consent-flow-and-welcome-screen.md).
- Every default still written "To specify in L6" must be fixed there: acceptance of L6 requires that this table contains no such text.

## Remote configuration
Status: Decided (mechanism, cache and keys), Open (the key of the genres flag).
- Mechanism: one PostHog feature flag per property, all read in one request, owned by `:data:config`. A flag has one property and its format never changes: no schema version, no flag that groups several properties. Telemetry is opt-in: with no consent, nothing is fetched. Every fetched value is cached in DataStore in `:data:config`, one independent key per property, and the cache is read with or without network and with or without consent; a refusal never clears it (`TEL-16`). See the [telemetry docs](../telemetry/README.md).
- Every property has a local default. A flag that is absent from the response falls back to its default, a malformed one keeps its last cached value, and a disabled one that carries a value is stored like any other, as [telemetry lot 5](../telemetry/lot-5.md#local-cache) specifies.

| Flag key | Payload | Default | Used by |
|---|---|---|---|
| `genres` | list of tag names | the list below | Tags tab (Genres), lot L9 |
| `telemetry.error_sample_rate` | number from 0.0 to 1.0 | 1.0 | Sampling of non-fatal error reports, [telemetry lot 5](../telemetry/lot-5.md) |
| `telemetry.max_message_chars` | number, integer from 50 to 1000 | 300 | Length of a masked error message, [telemetry lot 5](../telemetry/lot-5.md) |
| `min_supported_app_version` | text `major.minor.patch`, or none | none | No consumer yet, [telemetry lot 5](../telemetry/lot-5.md). Concerns the whole application, hence no `telemetry.` prefix. |
| `privacy_policy_url` | text, an absolute `https` URL | the URL fixed by lot LL, compiled into the app | Link of the welcome screen and of the Preferences row, opened in the browser. [telemetry lot 5](../telemetry/lot-5.md), [lot LL](../process/lots.md#ll---privacy-policy) |
| `vndb_bucket_capacity` | integer, at least 1 | 10 | Requests of the burst of the token bucket of the VNDB client (`API-CLI-2`) |
| `vndb_bucket_refill_ms` | integer, at least 1 | 1600 | Milliseconds to regain one token |
| `vndb_max_retries` | integer, at least 0 | 3 | Retries after a `429` (`API-CLI-4`) |
| `vndb_backoff_seconds` | list of numbers above 0, at least as long as `vndb_max_retries` | `[2, 4, 8]` | Seconds waited before retry 1, 2, 3 when `Retry-After` is absent |
| `vndb_max_retry_after_seconds` | integer, at least 0 | 30 | A `Retry-After` above this ends the call with `RateLimited` |
| `vndb_max_pages` | integer, at least 1 | 500 | Most pages one paged request emits |
| `vndb_max_results_per_page` | integer, at least 1 | 100 | Upper bound of `results`, checked before a request (`API-CLI-8`) |
| `vndb_max_filter_predicates` | integer, at least 1 | 1000 | Upper bound of a filter (`API-FLT-4`) |
| `vndb_max_ids_in_or` | integer, at least 1 | 100 | Upper bound of identifiers in one `or` (`API-CLI-9`) |
| `vndb_connect_timeout_seconds` | number above 0 | 10 | Connect timeout (`API-CLI-3`) |
| `vndb_socket_timeout_seconds` | number above 0 | 10 | Socket timeout: the wait for the next bytes, reading or writing |
| `vndb_call_timeout_seconds` | number at least 0 (0 means none) | 15 | Timeout of a whole request (0 means none) |
| `vndb_max_error_body_chars` | integer, at least 0 | 200 | Longest error body kept |

The thirteen `vndb_*` flags are the members of `VndbClientSettings`, used by the VNDB client from [telemetry lot T5](../telemetry/lot-5.md) (until then the client uses these defaults and reads no flag). A `vndb_*` flag has **no upper bound**, and a value below its minimum is invalid, so its default applies. A capacity above 13 can exceed the API limit of 200 requests per 5 minutes ([client rules](../api/client-rules.md#client-settings), [ADR 0022](../decisions/0022-vndb-client-in-two-support-modules.md)).

Default genres list (also the fallback when the remote value is absent):
`Action, Adventure, Cars, Comedy, Dementia, Demons, Drama, Ecchi, Fantasy, Game, Harem, Hentai, Historical, Horror, Josei, Kids, Magic, Martial Arts, Mecha, Military, Music, Mystery, Parody, Police, Psychological, Romance, Samurai, School, Sci-Fi, Seinen, Shoujo, Shoujo Ai, Shounen, Shounen Ai, Slice of Life, Space, Sports, Super Power, Supernatural, Thriller, Vampire, Yaoi, Yuri`

The comparison between a VN tag name and a genre name is case-insensitive.

## Open points
- Values and defaults still marked "To specify in L6": theme, "Spoil me if finished", "Always show NSFW content", "Reset filters at startup", titles language.
- The `sexual` and `violence` thresholds that make content NSFW: lot L6.
- The key of the genres flag: `genres` is the current key; whether it takes a namespace is to decide in telemetry lot T5. Anything specific to VNDBA lives in a `:data` module, not in `:core` (see [dependency rules](../architecture/dependency-rules.md)).
