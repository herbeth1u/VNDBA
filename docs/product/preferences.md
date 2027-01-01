# Preferences and remote configuration

Purpose: list every preference and remote-config key, their defaults, where they are stored, and the startup rule.
Status: draft for 5.0.0, last reviewed 2026-12-14

## Startup rule
Status: Decided.
- PREF-1: every preference and every remote-config key has a local default value. No preference and no remote-config value can block startup.
- PREF-2: the preferences are read asynchronously, behind the splash screen (`core-splashscreen`), and the flow goes on, so a change applies at once. The remote configuration is fetched in the background and only replaces defaults (ADR 0031).
- Measurement (emulator, indicative): a cold blocking DataStore read took 104 ms median with a stored choice and 36 ms without a file on API 36; 22 to 53 ms on API 26.
- PREF-3: preferences are stored in DataStore, owned by the `:data` module `:data:preferences`. The remote configuration is stored in `:data:config`. Module names are indicative. See [modules](../architecture/modules.md).
- PREF-4: an image has a sexual level and a violence level, computed from the scores `sexual` and `violence` of the API: at most 0.4 is the first level, at most 1.3 the second, everything else, a missing score included, the third. The image is blurred when one of its levels is above the chosen one. These are the bounds of the VNDB site (ADR 0031).
- PREF-5: the spoiler level of a visual novel is the default spoiler level, or "Spoil me!" when "Spoil me if finished" is on and the entry has the label Finished (ADR 0031).
- PREF-6: `UserPreferences.Default`, in `data/preferences/src/main/kotlin/org/vndba/data/preferences/model/UserPreferences.kt`, is the only source of truth of the default of every preference of the table that `:data:preferences` stores. The DataStore file holds only what the user has changed, and an absent key is read as the default. No other production code writes a default: a mapping, a ViewModel or a preview reads `UserPreferences.Default`. To change a default, change it there, in the table below, and in the test that checks it, `PreferencesRepositoryTest` (ADR 0031).

## Preferences
Every preference has a default. This table describes the defaults; their source of truth in the code is `UserPreferences.Default` (PREF-6).

| Preference | Values | Default | Stored in |
|---|---|---|---|
| Theme | System, Light, Dark | System | DataStore, `:data:preferences` |
| "Dynamic colours" | on / off, shown from API 31 only | on | DataStore, `:data:preferences` |
| "Language of titles" | Romanized, Original | Romanized | DataStore, `:data:preferences` |
| "Default spoiler level" | Hide, Minor, Spoil me! (the levels 0, 1 and 2 of the kana API) | Hide | DataStore, `:data:preferences` |
| "Spoil me if finished" | on / off (PREF-5) | off | DataStore, `:data:preferences` |
| "Sexual content" | Safe, Suggestive, Explicit (PREF-4). "Explicit" also shows the sexual tags and traits | Safe | DataStore, `:data:preferences` |
| "Violent content" | Safe, Violent, Brutal (PREF-4) | Safe | DataStore, `:data:preferences` |
| "Default languages" | a set of languages of VNDB: the filter of the releases when a page opens | empty, all languages | DataStore, `:data:preferences` |
| "Default platforms" | a set of platforms of VNDB: the filter of the releases when a page opens | empty, all platforms | DataStore, `:data:preferences` |
| "Reset filters at startup" | on / off. Description: "Resets all your filters (but not the sort order) in your VN list every time the app starts." When on, the start of the app erases the filters and keeps the sort. A start is a new process. The text of the filter field is never kept. | off | DataStore, `:data:preferences` |
| "Send crash reports" | unknown, granted, denied (a switch, on when granted) | unknown (no choice made yet) | DataStore, `:data:preferences` |

Notes:
- The pages of a visual novel, of a character and of a release start with the spoiler level and the two image levels of the preferences. The sheet "Page options" changes them for this page only, and no preference changes ([L9](../specs/L9/behaviour.md#the-levels-of-the-page)).
- The title rule of the API: romanized title is `title`, original title is `alttitle ?: title`.
- The consent is first asked on the welcome screen at first launch (`:feature:welcome`), then changed by a switch "Send crash reports" in Settings, Preferences. Both write through `PreferencesRepository`. Their behaviour is in [LT](../specs/LT/behaviour.md) and [ADR 0015](../decisions/0015-consent-flow-and-welcome-screen.md).
- The row of the section "Links" opens a system page and stores nothing: it is not a preference ([LP](../specs/LP/behaviour.md#the-row-of-the-links)).

## Remote configuration
Status: Decided (mechanism, cache and keys).
- Mechanism: one PostHog feature flag per property, all read in one request, owned by `:data:config`. A flag has one property and its format never changes: no schema version, no flag that groups several properties. Telemetry is opt-in: with no consent, nothing is fetched. Every fetched value is cached in DataStore in `:data:config`, one independent key per property, and the cache is read with or without network and with or without consent; a refusal never clears it (`TEL-16`). See the [telemetry docs](../telemetry/README.md).
- Every property has a local default. A flag that is absent from the response falls back to its default, so does one whose value cannot be used, and a disabled one that carries a value is stored like any other, as [LT](../specs/LT/behaviour.md#the-flags) specifies.

| Flag key | Payload | Default | Used by |
|---|---|---|---|
| `genres` | list of tag names | the list below | Tags tab (Genres), lot L9 |
| `telemetry_error_sample_rate` | number from 0.0 to 1.0 | 1.0 | Sampling of non-fatal error reports, [LT](../specs/LT/behaviour.md#the-flags) |
| `telemetry_max_message_chars` | number, integer from 50 to 1000 | 300 | Length of a masked error message, [LT](../specs/LT/behaviour.md#the-flags) |
| `telemetry_max_errors_per_process` | integer, at least 0 | 20 | Non-fatal error reports per process, [LT](../specs/LT/behaviour.md#the-flags) |
| `min_supported_app_version` | text `major.minor.patch`, or none | none | No consumer yet, [LT](../specs/LT/behaviour.md#the-flags). Concerns the whole application, hence no `telemetry.` prefix. |
| `privacy_policy_url` | text, an absolute `https` URL | `https://herbeth1u.github.io/VNDBA/privacy/` | Link of the welcome screen and of the Preferences row, opened in a custom tab. [LT](../specs/LT/behaviour.md#the-flags) |
| `vndb_token_page_url` | text, an absolute `https` URL on `vndb.org` or one of its subdomains | `https://vndb.org/u/tokens` | The page that creates a VNDB token, opened from Login and My VN list. [LT](../specs/LT/behaviour.md#the-flags) |
| `vndb_list_fresh_seconds` | integer, at least 60 | 300 | Age from which an automatic synchronisation of the list is due |
| `vndb_list_full_read_seconds` | integer, at least 3600 | 86400 | Age from which a full read of the list is due |
| `vndb_details_fresh_seconds` | integer, at least 3600 | 86400 | Age from which the details and the characters of a VN, and the page of a character, are asked again |
| `vndb_releases_fresh_seconds` | integer, at least 3600 | 259200 | Age from which the releases of a VN, and the page of a release, are asked again |
| `vndb_bucket_capacity` | integer, at least 1 | 10 | Requests of the burst of the token bucket of the VNDB client (`API-CLI-2`) |
| `vndb_bucket_refill_ms` | integer, at least 1 | 1600 | Milliseconds to regain one token |
| `vndb_max_retries` | integer, at least 0 | 3 | Retries after a `429` (`API-CLI-4`) |
| `vndb_backoff_seconds` | list of numbers, each at least 0.001, at least as long as `vndb_max_retries` | `[2, 4, 8]` | Seconds waited before retry 1, 2, 3 when `Retry-After` is absent |
| `vndb_max_retry_after_seconds` | integer, at least 0 | 30 | A `Retry-After` above this ends the call with `RateLimited` |
| `vndb_max_pages` | integer, at least 1 | 500 | Most pages one paged request emits |
| `vndb_max_results_per_page` | integer, at least 1 | 100 | Upper bound of `results`, checked before a request (`API-CLI-8`) |
| `vndb_max_filter_predicates` | integer, at least 1 | 1000 | Upper bound of a filter (`API-FLT-4`) |
| `vndb_max_ids_in_or` | integer, at least 1 | 100 | Upper bound of identifiers in one `or` (`API-CLI-9`) |
| `vndb_connect_timeout_seconds` | number above 0 | 10 | Connect timeout (`API-CLI-3`) |
| `vndb_socket_timeout_seconds` | number above 0 | 10 | Socket timeout: the wait for the next bytes, reading or writing |
| `vndb_call_timeout_seconds` | number at least 0 (0 means none) | 15 | Timeout of a whole request (0 means none) |
| `vndb_max_error_body_chars` | integer, at least 0 | 200 | Longest error body kept |

The thirteen flags from `vndb_bucket_capacity` to `vndb_max_error_body_chars` are the members of `VndbClientSettings`, read by the VNDB client once per process. A `vndb_*` number has **no upper bound**, and a value below its minimum is invalid, so its default applies. A capacity above 13 can exceed the API limit of 200 requests per 5 minutes ([client rules](../api/client-rules.md#client-settings), [ADR 0022](../decisions/0022-vndb-client-in-two-support-modules.md)).

Default genres list (also the fallback when the remote value is absent):
`Action, Adventure, Cars, Comedy, Dementia, Demons, Drama, Ecchi, Fantasy, Game, Harem, Hentai, Historical, Horror, Josei, Kids, Magic, Martial Arts, Mecha, Military, Music, Mystery, Parody, Police, Psychological, Romance, Samurai, School, Sci-Fi, Seinen, Shoujo, Shoujo Ai, Shounen, Shounen Ai, Slice of Life, Space, Sports, Super Power, Supernatural, Thriller, Vampire, Yaoi, Yuri`

The comparison between a VN tag name and a genre name is case-insensitive.

## Open points
- None.
