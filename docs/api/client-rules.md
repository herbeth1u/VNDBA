# VNDB client rules

Purpose: define how the app must call the VNDB API: rate limit, timeouts, retries, loading order, compression, payload limits and cache lifetimes.
Status: draft for 5.0.0, last reviewed 2026-12-14

Evidence: see "How to read the evidence" in [overview](overview.md). API timings are "PC to API", not device timings.

## Rules
| ID | Rule | Status |
|---|---|---|
| API-CLI-1 | One HTTP stack: Ktor with the OkHttp engine, with its own `OkHttpClient` built by the factory of `:core:network`; Coil and PostHog have their own clients, built the same way. See [dependencies](../architecture/dependencies.md) (`DEPS-7`) and [ADR 0016](../decisions/0016-one-okhttpclient-per-library.md). | Decided; Measured |
| API-CLI-2 | The client throttles itself with a token bucket that sustains about 1 request every 1.5 seconds (200 requests per 5 minutes). The bucket capacity and the way the bucket is shared by the screens are to specify in lot L2. | Recommended |
| API-CLI-3 | The request timeout is at least 10 seconds. | Recommended |
| API-CLI-4 | On `429`, the client waits and retries with a backoff, honours `Retry-After` when the header is present, and reports `RateLimited` when it gives up. The backoff values are to specify in lot L2. | Recommended |
| API-CLI-5 | The tabs of the VN details page load one after the other, lazily (when the tab is opened), and each result is cached. Two details requests are never in flight together. | Recommended |
| API-CLI-6 | Responses are compressed with gzip. Exactly one layer negotiates and decodes the compression: either OkHttp or the Ktor `ContentEncoding` plugin, never both. Brotli is not needed. Lot L2 checks the bytes on the wire. | Recommended |
| API-CLI-7 | A query never selects the `vns` or `tags` of related entities, and never nests entity fields deeper than the sets of [field sets](field-sets.md). | Measured |
| API-CLI-8 | List queries ask for at most 100 results and use the small field sets. A details request asks for one VN. | Measured |
| API-CLI-9 | A list of identifiers is fetched with one filter of at most 100 `or` predicates, never with the same list and increasing `page` values. | VNDB docs |
| API-CLI-10 | Every screen backed by a cache has a pull-to-refresh that forces the refresh of its own data. | Decided |
| API-CLI-11 | Offline, a screen shows its cached copy. A screen without a cached copy shows the offline state. Edits are disabled (`PROD-3`). | Decided |
| API-CLI-12 | Request headers, and especially the token, are never written to a log (`SEC-2`). No logging plugin that prints headers is installed. | Decided |
| API-CLI-13 | The client maps failures to the error types `Offline`, `Unauthorized`, `RateLimited`, `Server`, `Malformed` and `Unknown`, see [overview](overview.md). | Recommended |

## The limits of the API
| Limit | Value | Evidence |
|---|---|---|
| Requests | 200 per 5 minutes | VNDB docs |
| Server execution time | 1 second per minute | VNDB docs |
| A single request | aborted after 3 seconds | VNDB docs |
| Results per page | 100 at most | VNDB docs |
| Filter predicates in one request | 1000 at most | VNDB docs |
| "Too much data selected" | The server estimates the number of JSON keys from `fields` and `results`; the request fails above a threshold | VNDB docs |

## What was observed
Status: Measured on 2026-12-10, PC to API, 527-entry account.

| Observation | Value |
|---|---|
| Requests sent | 277 in 16 minutes, one every 1.7 seconds at least |
| `429` answers | 0 |
| Most requests in any 5-minute window | 105 |
| Sum of request times in the busiest minute | 5.2 seconds, without any throttling. The limit of 1 second per minute applies to the server execution time, which is much smaller than the wall time of a request (at least 37 ms of each call is network round trip) |
| Latency outliers on calls that normally take 40 to 100 ms | 297, 445, 531, 1,109 and 1,424 ms |
| Heavy request | A `/vn` request with every field set at 100 results: 3.3 MB, 878 ms. Never do this in the UI |

Why the timeout is at least 10 seconds: the outliers above reach 1.4 seconds on a fast connection, and a mobile network is slower and was not measured. The server itself aborts a request after 3 seconds, so a longer client timeout only covers the network.

## "Too much data selected" (Measured)
- The check is an estimate of the number of JSON keys. A request for the full details of one VN is always fine (31 to 50 KB).
- The request with all detail field sets (staff, voice actors, relations, tags, screenshots, extlinks, editions) at 100 results on `/vn` succeeded (3.3 MB).
- A request that nested the `vns` and `tags` of related entities failed with `Too much data selected (estimated 124100 fields)`. A deeper chain (`va.character.vns.relations.title` with `va.character.vns.tags.name`) failed at an estimate of 335,400.
- On `/ulist`, a request with `vn.staff`, `vn.va`, `vn.tags`, `vn.screenshots`, `vn.relations`, `vn.developers`, `vn.extlinks` and the release fields at 100 results succeeded (590 KB, 367 ms).
- Rule of thumb that follows: never nest `vns` or `tags` of related entities.

## Budget
Status: Measured (sizes), Recommended (the scenarios are estimates built from the measured sizes).

| Scenario | Requests | Payload | Notes |
|---|---|---|---|
| First synchronisation, 527 entries | 8 (authinfo 1, labels 1, list 6 pages) | 331 KB uncompressed, about 95 KB on the wire with gzip (ratio 28 %, measured on another request), about 0.9 s of request time | 4 % of one 5-minute window. The number of list pages is the number of entries divided by 100, rounded up |
| Optional deletion sweep | 6 | 19 KB | See [sync](sync.md) |
| Typical session | about 50 | 2.5 to 3 MB, about 5 s of cumulative request time | 1 incremental sync, 10 VN pages with their characters and releases (30), 5 searches with a second page (8), 4 rankings with 2 pages each (8) |
| Heavy session | about 150 | - | 30 VN pages and 15 searches. Under 200 but close: tabs load lazily and are cached |

Cover thumbnails are not API calls. For the whole test list, 527 thumbnails of about 37 KB are about 19 MB from the image host, cacheable for 300 days.

## Cache lifetimes
Status: Decided. The same table is in [data layer](../architecture/data-layer.md); the rankings and statistics rows are detailed in [rankings and stats](rankings-and-stats.md).

| Data | Lifetime | Refresh |
|---|---|---|
| VN details (summary, tags, screenshots, staff, relations, extlinks) | 24 hours, revalidated when the page opens | Pull-to-refresh on the page |
| Characters | 24 hours | Pull-to-refresh |
| Releases | 24 to 72 hours, to fix at lot L9 | Pull-to-refresh |
| Rankings | 72 hours | Pull-to-refresh on each ranking |
| `/stats` | 72 hours | Pull-to-refresh |
| Labels | At every synchronisation | - |
| The user's list | Local mirror, see [sync](sync.md) | Pull-to-refresh, return to foreground |
| Search results | Not cached beyond the session | - |

Why the app keeps its own lifetimes: the API sends no cache headers. Why the lifetimes were chosen: an early proposal was 6 to 12 hours for rankings and 24 hours for `/stats`; the project owner decided 72 hours for both and a pull-to-refresh everywhere.

## Open points
- Token bucket capacity and sharing, backoff values, exact timeout values: lot L2.
- Which layer decompresses (OkHttp or Ktor): lot L2.
- A simulated heavy session against the limit of 200 requests per 5 minutes: to measure in lot L2.
- Behaviour of the limits on a mobile network: not measured.
