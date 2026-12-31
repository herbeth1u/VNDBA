# VNDB kana API overview

Purpose: describe the VNDB kana (v2) HTTP API as VNDBA uses it: base URL, authentication, the query model, pagination, the response envelope, errors and the `User-Agent`.
Status: draft for 5.0.0, last reviewed 2026-12-14

## How to read the evidence
- Status words are the usual four: `Decided`, `Measured`, `Recommended`, `Open`.
- The column "Evidence" says where a fact comes from. `VNDB docs` means the official kana documentation (read on 2026-12-10, last change-log entry 2026-01-10) and a fact that was not re-checked by a call. `Live` means a call to the real API on 2026-12-10, from a Windows PC on a home connection to `api.vndb.org`. No phone and no emulator were involved, so every API timing is "PC to API" and is not a device benchmark.
- The live account used for the measurements had 527 list entries. Only aggregate figures are used in these documents.

## Rules
| ID | Rule | Status |
|---|---|---|
| API-OVR-1 | The base URL is `https://api.vndb.org/kana`. All traffic is HTTPS (`SEC-3`). The sandbox `https://beta.vndb.org/api/kana` is not used by the app. | Decided (HTTPS); VNDB docs (URLs) |
| API-OVR-2 | Database queries are `POST` requests with a JSON body and `Content-Type: application/json`. Simple requests (`/stats`, `/authinfo`, `/ulist_labels`, `/schema`, `/user`) are `GET`. | VNDB docs; Live |
| API-OVR-3 | The token is sent in the header `Authorization: Token <token>`. The token never appears in a URL, a log or a document (`SEC-2`). | Decided |
| API-OVR-4 | Public endpoints work without a token. The app never forces a login (see [navigation and screens](../product/navigation-and-screens.md)). | Decided |
| API-OVR-5 | The app asks for the permissions `listread` and `listwrite`, reads the real permissions with `GET /authinfo`, and switches to read-only mode when `listwrite` is missing (`SEC-5`). | Decided |
| API-OVR-6 | Every request lists its `fields` explicitly. There is no wildcard. See [field sets](field-sets.md). | VNDB docs; Live |
| API-OVR-7 | Lists are paged with `page` and the `more` flag of the response. `count` is not used on `/ulist`, where it is broken (see [pitfalls](pitfalls.md)). | Measured; Recommended |
| API-OVR-8 | Every request sends an explicit `User-Agent`. It contains the application name and version and nothing else: no token, no user name, no personal data. The exact string is `VNDBA/<versionName>`, for example `VNDBA/5.0.0`, and nothing else. | Decided |
| API-OVR-9 | Client behaviour (rate limit, timeouts, retries, compression, caches) is in [client rules](client-rules.md). | - |

## Usage terms (VNDB docs)
- The service is free for non-commercial use and is provided on a best-effort basis, with no guarantee of stability. The data is subject to the VNDB Data License.
- Rate limit: up to 200 requests per 5 minutes and up to 1 second of execution time per minute. A request that takes longer than 3 seconds is aborted. Details and the client policy are in [client rules](client-rules.md).
- A filter may contain at most 1000 predicates (change of 2025-05-02).

## Authentication
- Tokens are created by the user in the VNDB profile form, tab "Applications". A token looks like groups of lowercase z-base-32 characters separated by dashes. The dashes are optional (VNDB docs).
- Header: `Authorization: Token <token>`. An invalid token returns `401` (VNDB docs).
- `GET /authinfo` validates a token and returns `id`, `username` and `permissions` (VNDB docs). Live: the test token answered in 37 ms (median of 6 runs, 0.1 KB) with `listread` and `listwrite`.
- Permissions: `listread` allows reading private labels and entries of the user's list; `listwrite` allows writing the list (VNDB docs).
- The cookies of vndb.org are understood by the API but are for scripts running on the site. They are not used.
- `user` in a request body is optional when the request is authenticated: a plain `POST /ulist` returns the token owner's list (Live).
- How the token is stored is in [security and privacy](../architecture/security-and-privacy.md). The screens are specified at lot L4.

## Endpoints used by 5.0.0
| Endpoint | Method | Auth | Used for | Where specified |
|---|---|---|---|---|
| `/authinfo` | GET | token | Validate the token, read permissions | [sync](sync.md), lot L4 |
| `/ulist_labels` | GET | token | Label names, ids and counts (`fields=count`) | [sync](sync.md) |
| `/ulist` | POST | token | First sync and incremental sync of the user's list | [sync](sync.md) |
| `/ulist/<id>` | PATCH, DELETE | token with `listwrite` | Edit or remove a list entry | [list editing](list-editing.md) |
| `/vn` | POST | none | VN details, Search, rankings, relations | [field sets](field-sets.md), [rankings and stats](rankings-and-stats.md) |
| `/character` | POST | none | Characters tab | [field sets](field-sets.md) |
| `/release` | POST | none | Releases tab | [field sets](field-sets.md) |
| `/stats` | GET | none | The seven global counters | [rankings and stats](rankings-and-stats.md) |
| `/schema` | GET | none | Enumerations and field names. Not used at runtime by any specified feature | see Open points |
| `/quote` | POST | none | Quotes of visual novels | lot L17 |
| `/producer` | POST | none | Page of a producer | lot L18 |
| `/tag`, `/trait` | POST | none | Pages of a tag and of a trait | lot L19 |
| `/staff` | POST | none | Page of a staff member, if lot L9 decides that there is one | lot L9 |
| `/rlist/<id>` | PATCH, DELETE | token with `listwrite` | Release list. No screen of 5.0.0 uses it | [list editing](list-editing.md) |

## Query model
A query is a JSON object. All members are optional (VNDB docs). Defaults:
```json
{
  "filters": [],
  "fields": "",
  "sort": "id",
  "reverse": false,
  "results": 10,
  "page": 1,
  "user": null,
  "count": false,
  "compact_filters": false,
  "normalized_filters": false
}
```
| Member | Meaning and rules |
|---|---|
| `filters` | The predicates that select entries. Syntax and limits in [filters and sorting](filters-and-sorting.md). |
| `fields` | Comma-separated list of fields. Dot notation selects nested objects (`image.url`); the brace form `image{id,url,dims}` is equivalent to `image.id,image.url,image.dims`. Every field of interest, and every sub-field, must be named: selecting `image` without sub-fields is an error. The top-level `id` is always selected. |
| `sort` | The sort key. The accepted keys depend on the endpoint, see [filters and sorting](filters-and-sorting.md). |
| `reverse` | `true` sorts in descending order. |
| `results` | Results per page, at most 100. `0` returns no result and is useful with `count`. |
| `page` | Page number, starting at 1. |
| `user` | A user id. Mainly for `/ulist`. It also sets the default user of the `label` filter. Defaults to the authenticated user. |
| `count` | Adds the total `count` to the response. It has a considerable performance impact and is avoided when the count is not needed. |
| `compact_filters`, `normalized_filters` | Debug members that echo the filters in two other representations. Not used by the app. |

## Response envelope
```json
{ "results": [], "more": false, "count": 1 }
```
- `results`: the entries.
- `more`: `true` when repeating the query with `page + 1` yields more results. It is a cheaper form of pagination than `count` (VNDB docs).
- `count`: present only when the query had `"count": true`.
- The `/ulist` response has its own structure: each result has the VN id as its top-level `id`, the list fields (`added`, `lastmod`, `voted`, `vote`, `notes`, `labels`) and the VN fields under `vn`. Live: the top-level `id` of an entry is the VN id, so `vn.id` need not be selected.
- Simple requests return plain JSON objects: `/stats` returns `{"chars":..,"producers":..,"releases":..,"staff":..,"tags":..,"traits":..,"vn":..}`; `/ulist_labels` returns `{"labels":[...]}`.

## Pagination
- `page` plus `more` is the pagination of the app. With the default sort on `id`, VNDB docs also describe pagination by filtering on `["id",">","<last id>"]`; it does not work as well with other sorts. The app does not use it.
- Do not repeat a list of identifiers with increasing `page` values: put at most 100 identifiers in one filter and make one call (VNDB docs).
- Page sizes: 100 for the list synchronisation, 25 for rankings, 20 to 25 for Search. See [field sets](field-sets.md).

## Identifiers and dates
- A `vndbid` is a type prefix and a number: `v17` is a visual novel, `sf190` a screenshot, `r12` a release, `c200` a character, `p30` a producer, `u3` a user. The API returns ids as JSON strings. Filters also accept bare integers when the prefix is unambiguous from the context (VNDB docs).
- A release date is `"YYYY-MM-DD"`, `"YYYY-MM"`, `"YYYY"`, or `"TBA"` for an unspecified future date. In filters the values `"unknown"` and `"today"` are also supported (VNDB docs). Partial dates sort after complete dates of the same period. The consequences are in [pitfalls](pitfalls.md).
- `added`, `voted` and `lastmod` of a list entry are integer unix timestamps. `started` and `finished` are `"YYYY-MM-DD"` strings or null (VNDB docs).

## Errors
Successful responses are `200 OK` with a JSON body, or `204 No Content` for `PATCH` and `DELETE`. An error response is typically followed by a `text/plain` or `text/html` body, not JSON (VNDB docs).

| Code | Meaning (VNDB docs) | Seen live |
|---|---|---|
| 400 | Invalid request body or query. The message "hopefully points at the problem". | Yes: unknown filter field, invalid sort key, invalid operator, `Missing "user" parameter and not authenticated`, `Too much data selected (estimated N fields)` |
| 401 | Invalid authentication token | No (the test token was valid) |
| 404 | Invalid API path or HTTP method | No |
| 429 | Throttled | No: 0 times in 277 requests |
| 500 | Server error, usually a bug if it persists | No |
| 502 | Server down, should be temporary | No |

Mapping to the six client error types (`Offline`, `Unauthorized`, `RateLimited`, `Server`, `Malformed`, `Unknown`), Decided in lot L2: any `IOException` (no network, timeout, TLS) gives `Offline`; `401` gives `Unauthorized`; `429` gives `RateLimited` after the retries of `API-CLI-4`; every `5xx` gives `Server`; a `2xx` body that cannot be decoded gives `Malformed`, which carries the message of the decoder. Every other status, `400` and `404` included, gives `Unknown` with the status and the first 200 characters of the body, because the API explains a rejected query in the body. A `400` is a client bug, not a user error. See [client rules](client-rules.md) (`API-CLI-13`).

## Response headers and compression (Live)
- The only headers returned are `Date`, `Server: nginx`, `Content-Type` and `Vary: accept-encoding`. There is no `Cache-Control`, no `ETag`, no `X-RateLimit-*` and no `Retry-After`. `Retry-After` was never seen because no `429` occurred, so it is unknown whether it is sent. The app therefore throttles itself and implements its own staleness policy ([client rules](client-rules.md)).
- Compression: for a 100-result `/vn` request the response was 20,440 bytes without `Accept-Encoding`, 5,703 bytes with `gzip` (72 % smaller) and 5,456 bytes with `br`.

## Images
- Images come from the public host `t.vndb.org`, without authentication. Their URLs and dimensions come from the API fields (`image.url`, `image.thumbnail`, `image.dims`, `image.thumbnail_dims`, `screenshots.*`); the client never builds them.
- Shapes seen live: cover `https://t.vndb.org/cv/<id mod 100>/<id>.jpg` (600 x 900, 127 KB in the sample), thumbnail `cv.t/` (256 x 384, 36.9 KB), screenshot `sf/` (1280 x 720, 361 KB), screenshot thumbnail `sf.t/` (136 x 77, 8.3 KB). VNDB docs warn that VN images can be larger than 256 x 400 px since 2024-05-11.
- Headers on all four: `Content-Type: image/jpeg`, `ETag`, `Last-Modified`, `Cache-Control: max-age=25920000` (300 days), `Expires`, `Accept-Ranges: bytes`. A HEAD request took 35 to 37 ms (211 ms for the first one, with TLS). The host answers `304 Not Modified` to `If-None-Match` and to `If-Modified-Since`.
- The cache policy of the app is in [data layer](../architecture/data-layer.md) (`ARCH-DATA-14`).

## Open points
- Whether the app needs the enumerations of `GET /schema` for the media and the staff roles: lot L9. The names of the platforms and of the languages are in the code since lot L8, and an external link brings its own label.
- Behaviour on a mobile network and on a phone: not measured.
