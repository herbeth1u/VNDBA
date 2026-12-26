# Lot L2 - Behaviour
Purpose: state what the lot does, with every value, order and bound the implementation needs.
Status: draft, last reviewed 2026-12-16

## Behaviour
Lot L2 has no screen, no preference and no startup work. It builds the one HTTP client that talks to VNDB and the typed, tested request and response code of every endpoint that 5.0.0 reads. Nothing in L2 runs until a later lot calls a Repository: no `single` of [contracts](contracts.md#exposes) makes a request when it is created (`PROD-7`).

### Flow of one call
A call goes through the same layers in the same order, whatever the endpoint:
1. A `*Repository` function of a `:data` module calls the `*RemoteDataSource` of the same module, maps the DTOs it receives to models ([Models and mapping](#models-and-mapping)) and returns models and `Page`s. It adds no other logic.
2. The `*RemoteDataSource` builds a `VndbQuery` (or a path for a `GET`) from its field set constant and calls `VndbApi`.
3. `VndbApi` encodes the body, adds the `Authorization` header when `auth` is a `VndbAuth.Token`, and calls `HttpCaller.execute`.
4. `HttpCaller` takes a token from the `TokenBucket`, then sends the request through the Ktor client, which runs on the one `OkHttpClient`.
5. The Ktor plugins run in the client: `ContentEncoding` has added `Accept-Encoding: gzip` and `HttpTimeout` applies the three timeouts. `OkHttpClient` adds the `User-Agent` header and sends the request over HTTPS; the plugin decodes the gzip body.
6. `HttpCaller` maps the status to a result or a `NetworkException` ([Error mapping](#error-mapping)) and retries a `429` ([Retry on 429](#retry-on-429)).
7. `VndbApi` reads the typed body with `response.body<T>(type)`: the `ContentNegotiation` plugin decodes it with `NetworkJson` (errata E1). A failure of that read is mapped by the `Malformed` rule of [Error mapping](#error-mapping). It reports `Malformed` and `Unknown` errors ([Reporting](#reporting)) and rethrows every error unchanged.
8. The DataSource returns the DTOs and the Repository returns the models. Nothing is cached or stored in L2 (the caches are lots L3, L5, L8, L9, L12).

The caller owns the dispatcher: a DataSource function never calls `withContext`, and no code of L2 names a dispatcher (`ARCH-STATE-18`).

### How each DataSource calls VndbApi
The calls are written as below, with the type argument of the inline functions (the type information is taken from it); `api` is the `VndbApi` of the constructor. A `VndbAuth.Token(token)` is built when the function is called (a blank token throws `IllegalArgumentException` at that moment, before any request and before a flow is collected). Every path starts with `/`, and the `endpoint` string of an error is the method, one space and the path (`GET /authinfo`, `POST /vn`).
```
fetchAuthInfo(token)  = api.get<AuthInfoDto>("/authinfo", auth = VndbAuth.Token(token))
fetchStats()          = api.get<StatsDto>("/stats")
fetchLabels(token)    = api.get<UlistLabelsDto>("/ulist_labels", mapOf("fields" to "count"), VndbAuth.Token(token))
entryPages(token)     = api.pages<UlistEntryDto>(ulistQuery(LIST_CARD, null, UlistSort.Id, false, 100, 1), VndbAuth.Token(token))
recentEntryPages(token) = api.pages<UlistEntryDto>(ulistQuery(LIST_CARD, null, UlistSort.LastMod, true, 100, 1), VndbAuth.Token(token))
sweepPages(token)     = api.pages<UlistSweepDto>(ulistQuery(LIST_SWEEP, null, UlistSort.Id, false, 100, 1), VndbAuth.Token(token))
search(text, page)    = api.query<VnCardDto>(vnQuery(RANK_CARD, SearchFilter(text), VnSort.SearchRank, false, 20, page))
top(page)             = api.query<VnCardDto>(vnQuery(RANK_CARD, null, VnSort.Rating, true, 25, page))
fetchDetails(id)      = api.query<JsonObject>(vnQuery(VN_DETAILS, IdFilter(id), VnSort.Id, false, 1, 1)).results.firstOrNull()
                        ?.let { VnDetailsDto(api.decode<VnSummaryDto>(it, VndbEndpoint.Vn), ...the five other parts in the order of VnDetailsDto) }
characterPages(id)    = api.pages<CharacterDto>(characterQuery(CHARACTER_DETAILS, VnOfFilter(id), CharacterSort.Id, false, 100, 1))
releasePages(id)      = api.pages<ReleaseDto>(releaseQuery(RELEASE_DETAILS, VnOfFilter(id), ReleaseSort.Released, false, 100, 1))
```
`mostVoted`, `newlyAdded` and `newlyReleased` follow `top` with the sort, direction, filter and size of the table below. The six parts of `fetchDetails` are decoded with the type arguments `VnSummaryDto`, `VnTagsDto`, `VnScreenshotsDto`, `VnStaffDto`, `VnRelationsDto`, `VnLinksDto`, in this order. The `results` and predicate limits of the table below are checked by `VndbApi` against its settings, so a DataSource never repeats them.

### What each DataSource sends
`Auth` is `Token` when the function has a `token` parameter, `Anonymous` otherwise. `<FIELDS>` is the constant of [contracts](contracts.md#field-sets). The bodies list the members in the order of [Query body](#query-body).

| DataSource function | Request | Body or query | Result |
|---|---|---|---|
| `SessionRemoteDataSource.fetchAuthInfo(token)` | `GET /authinfo` | none | `AuthInfoDto` |
| `StatsRemoteDataSource.fetchStats()` | `GET /stats` | none | `StatsDto` |
| `VnListRemoteDataSource.fetchLabels(token)` | `GET /ulist_labels` | query parameter `fields=count` | `UlistLabelsDto` |
| `VnListRemoteDataSource.entryPages(token)` | `POST /ulist` | `{"filters":[],"fields":"<LIST_CARD>","sort":"id","reverse":false,"results":100,"page":N}` | pages of `UlistEntryDto` |
| `VnListRemoteDataSource.recentEntryPages(token)` | `POST /ulist` | `{"filters":[],"fields":"<LIST_CARD>","sort":"lastmod","reverse":true,"results":100,"page":N}` | pages of `UlistEntryDto` |
| `VnListRemoteDataSource.sweepPages(token)` | `POST /ulist` | `{"filters":[],"fields":"<LIST_SWEEP>","sort":"id","reverse":false,"results":100,"page":N}` | pages of `UlistSweepDto` |
| `VnCardsRemoteDataSource.search(text, page)` | `POST /vn` | `{"filters":["search","=",text],"fields":"<RANK_CARD>","sort":"searchrank","reverse":false,"results":20,"page":page}` | `VndbPage<VnCardDto>` |
| `VnCardsRemoteDataSource.top(page)` | `POST /vn` | `{"filters":[],"fields":"<RANK_CARD>","sort":"rating","reverse":true,"results":25,"page":page}` | `VndbPage<VnCardDto>` |
| `VnCardsRemoteDataSource.mostVoted(page)` | `POST /vn` | `{"filters":[],"fields":"<RANK_CARD>","sort":"votecount","reverse":true,"results":25,"page":page}` | `VndbPage<VnCardDto>` |
| `VnCardsRemoteDataSource.newlyAdded(page)` | `POST /vn` | `{"filters":[],"fields":"<RANK_CARD>","sort":"id","reverse":true,"results":25,"page":page}` | `VndbPage<VnCardDto>` |
| `VnCardsRemoteDataSource.newlyReleased(until, page)` | `POST /vn` | `{"filters":["released","<=","<until>"],"fields":"<RANK_CARD>","sort":"released","reverse":true,"results":25,"page":page}` | `VndbPage<VnCardDto>` |
| `VnDetailsRemoteDataSource.fetchDetails(id)` | `POST /vn` | `{"filters":["id","=","<id>"],"fields":"<VN_DETAILS>","sort":"id","reverse":false,"results":1,"page":1}` | `VnDetails?` |
| `VnDetailsRemoteDataSource.characterPages(id)` | `POST /character` | `{"filters":["vn","=",["id","=","<id>"]],"fields":"<CHARACTER_DETAILS>","sort":"id","reverse":false,"results":100,"page":N}` | pages of `CharacterDto` |
| `VnDetailsRemoteDataSource.releasePages(id)` | `POST /release` | `{"filters":["vn","=",["id","=","<id>"]],"fields":"<RELEASE_DETAILS>","sort":"released","reverse":false,"results":100,"page":N}` | pages of `ReleaseDto` |

- `search`: the text is sent as given (the caller trims it); a blank text throws `IllegalArgumentException` from `SearchFilter`.
- `newlyReleased`: `<until>` is `"2026-12-16"` for `ReleasedFilterValue.OfDate("2026-12-16")`, `"today"` for `Today` and `"unknown"` for `Unknown`. The lot that builds the Rankings screen chooses the value (see the open points of the [README](README.md#open-points)).
- `fetchDetails` returns null when `results` is empty. It never returns a partial `VnDetails`: a decoding failure of any of the six parts throws `Malformed`.
- The three `*Pages` functions of `/ulist` use `VndbApi.pages` and return a cold `Flow`: nothing is sent before the collector starts.

## Parameters
Every row down to `maxErrorBodyChars` is a member of `VndbClientSettings`, whose defaults are the constants of `VndbClientDefaults`, and is the remote flag of the last column from telemetry lot T5 (Q5). In L2 nothing reads a flag: the Koin binding `single { VndbClientSettings() }` gives the defaults. A flag has no upper bound; its minimum is the one that `VndbClientSettings.init` requires (contracts, block 4).
| Name | Default | Unit | Meaning | Settings member and remote flag (from T5) |
|---|---|---|---|---|
| `BUCKET_CAPACITY` | 10 | requests | Burst the bucket allows after a quiet period (`API-CLI-2`) | `bucketCapacity`, `vndb_bucket_capacity` (integer, at least 1) |
| `BUCKET_REFILL_INTERVAL` | 1,600 | milliseconds | Time to regain one token; 187 refills fit in 300 s | `bucketRefillInterval`, `vndb_bucket_refill_ms` (integer, at least 1) |
| `MAX_RETRIES` | 3 | retries | Retries after a `429`; a call sends at most 4 requests | `maxRetries`, `vndb_max_retries` (integer, at least 0) |
| `BACKOFF` | 2, 4, 8 | seconds | Wait before retry 1, 2, 3 when `Retry-After` is absent | `backoff`, `vndb_backoff_seconds` (list of numbers above 0, at least as long as `maxRetries`) |
| `MAX_RETRY_AFTER` | 30 | seconds | A `Retry-After` above this value ends the call with `RateLimited`; exactly 30 is waited | `maxRetryAfter`, `vndb_max_retry_after_seconds` (integer, at least 0) |
| `MAX_PAGES` | 500 | pages | Most pages one `pages` flow emits; 500 pages of 100 is 50,000 entries | `maxPages`, `vndb_max_pages` (integer, at least 1) |
| `MAX_RESULTS_PER_PAGE` | 100 | entries | Upper bound of `results`, checked by `VndbApi` (`API-CLI-8`) | `maxResultsPerPage`, `vndb_max_results_per_page` (integer, at least 1) |
| `MAX_FILTER_PREDICATES` | 1000 | predicates | Upper bound of a filter, checked by `VndbApi` (`API-FLT-4`) | `maxFilterPredicates`, `vndb_max_filter_predicates` (integer, at least 1) |
| `MAX_IDS_IN_OR` | 100 | identifiers | Upper bound of `anyOfIds`, passed by its caller (`API-CLI-9`) | `maxIdsInOr`, `vndb_max_ids_in_or` (integer, at least 1) |
| `CONNECT_TIMEOUT` | 10 | seconds | TCP and TLS connect (Ktor `connectTimeoutMillis`, `API-CLI-3`) | `connectTimeout`, `vndb_connect_timeout_seconds` (number above 0) |
| `SOCKET_TIMEOUT` | 10 | seconds | Wait for the next bytes of a response, or to send the next bytes of a request (Ktor `socketTimeoutMillis`) | `socketTimeout`, `vndb_socket_timeout_seconds` (number above 0) |
| `CALL_TIMEOUT` | 15 | seconds | The whole request of one attempt (Ktor `requestTimeoutMillis`); each attempt of `HttpCaller` is a new request with its own. 0 means none | `callTimeout`, `vndb_call_timeout_seconds` (number at least 0; 0 means none) |
| `MAX_ERROR_BODY_CHARS` | 200 | characters | Longest `Unknown.body` | `maxErrorBodyChars`, `vndb_max_error_body_chars` (integer, at least 0) |

The two rows that are not settings:
| Name | Default | Unit | Meaning | Where configured |
|---|---|---|---|---|
| `baseUrl` | `https://api.vndb.org/kana` | URL | The API root, without a trailing slash | `VndbConfig` |
| `User-Agent` | `VNDBA/<versionName>` | text | Sent on every request (`API-OVR-8`) | `vndbClientModule` |

## States
| State | Behaviour |
|---|---|
| Loading | Not applicable: L2 has no screen. A call is a suspend function or a cold `Flow`; the state is the caller's. |
| Empty | `results` is an empty list: `query` returns `VndbPage(emptyList(), more = false)` and `fetchDetails` returns null. An empty result is never an error. |
| Error | Every failure is a `NetworkException` ([Error mapping](#error-mapping)). The caller decides what to show; L2 shows nothing. |
| Offline | Any `IOException` is `NetworkException.Offline`, with no retry. L2 keeps no cached copy; the cache of each lot answers offline (`API-CLI-11`). |
| Read-only | Not applicable: L2 sends no write request (`PATCH`, `DELETE` are lot L10). |
| First run | Not applicable: L2 has no stored state. The bucket starts full (`bucketCapacity` tokens, 10 by default) each time the process starts. |

## Data and API
### Endpoints read by L2
| Endpoint | Method | Token | DTO | Evidence |
|---|---|---|---|---|
| `/authinfo` | GET | yes | `AuthInfoDto` | [sync](../../api/sync.md) |
| `/stats` | GET | no | `StatsDto` | [rankings and stats](../../api/rankings-and-stats.md) |
| `/ulist_labels` | GET | yes | `UlistLabelsDto` | [field sets](../../api/field-sets.md) |
| `/ulist` | POST | yes | `UlistEntryDto`, `UlistSweepDto` | [field sets](../../api/field-sets.md), [sync](../../api/sync.md) |
| `/vn` | POST | no | `VnCardDto`, the six parts of `VnDetails` | [field sets](../../api/field-sets.md), [rankings and stats](../../api/rankings-and-stats.md) |
| `/character` | POST | no | `CharacterDto` | [field sets](../../api/field-sets.md) |
| `/release` | POST | no | `ReleaseDto` | [field sets](../../api/field-sets.md) |

### Decoding rules (`API-FLD-2`)
- Every DTO is decoded with `NetworkJson`: an unknown key is ignored, an absent nullable member is null, an explicit `null` is accepted, and an explicit `null` for a non-null member that has a default falls back to the default (`coerceInputValues`, which also maps an unknown enum value to the default). A string where a number is expected is not coerced: it is a decoding failure, hence `Malformed` (errata E3). A required member (no default) that is absent or null is a decoding failure, hence `Malformed`.
- The members of every DTO are those of [contracts](contracts.md#5-data-modules): a member that the field set does not select is not in the DTO.
- Decimal members (`rating`, `average`, `sexual`, `violence`, `tags.rating`) are `Double?`. Counters are `Int?`. `extlinks.id` is `JsonPrimitive?` and `resolution` is `JsonElement?` because the API gives either a number or a string (the measured values are in [references](references.md#prototypes-and-measurements)).
- `relation` is a plain `String` (`API-PIT-9`): a value outside the five known ones decodes. `sex` and `gender` of a character are lists of strings (`API-PIT-2`), `birthday` is a list of two integers.

### Fixtures
| Module | Fixture files in `src/test/resources/fixtures/` | Kind |
|---|---|---|
| `:data:session` | `edge-authinfo.json` | invented: `{"id":"u0","username":"fixture-user","permissions":["listread","listwrite"],"unknown":1}` |
| `:data:stats` | `real-stats.json`, `edge-stats-missing-counter.json` | recorded (public) and hand-made |
| `:data:vncards` | `real-search-clannad.json`, `real-top.json`, `edge-card-states.json` | recorded (public) and hand-made |
| `:data:vndetails` | `real-vn-v4-details.json`, `real-vn-v71586-details.json`, `real-characters-v4.json`, `real-releases-v4.json`, `edge-vn-details-unknowns.json`, `edge-characters-shapes.json`, `edge-releases-shapes.json` | recorded (public) and hand-made |
| `:data:vnlist` | `edge-ulist-page.json`, `edge-ulist-sweep-page.json`, `edge-ulist-labels.json` | invented (`API-TEST-2`) |

Rules for the three kinds:
- `real-*`: the exact bytes of one response of the public API, recorded once with the request of the matching DataSource function and `results` set to 3 where the table says so (characters, releases, search, top). The `real-vn-*` files use `results` 1. No token is used to record them.
- `edge-*`: written by hand to hold the pitfall and nothing else. The cases are in [tests](tests.md#edge-cases).
- Invented files hold only `u0`, `fixture-user`, titles of public VNs and made-up numbers. They never hold a value copied from the owner's account (`API-TEST-2`, `SEC-2`).

### Hand-made fixture contents
Each file is written exactly as below (one JSON document per file; the line breaks are for reading only). `data/vncards`, file `edge-card-states.json`:
```json
{"results":[
{"id":"v1","title":"Card One","alttitle":null,"olang":"ja","image":{"thumbnail":"https://example.org/t1.jpg","sexual":0,"violence":0.5},"released":"2020-05-17","rating":71.5,"votecount":10,"length_minutes":600,"length":3,"zzz":1},
{"id":"v2","title":"Card Two","alttitle":"  ","olang":"en","image":{"thumbnail":"https://example.org/t2.jpg","sexual":1,"violence":0},"released":"2020-05","rating":null,"votecount":0},
{"id":"v3","title":"Card Three","alttitle":"Three","olang":"ja","image":null,"released":"2020"},
{"id":"v4","title":"Card Four","olang":"ko","image":{"thumbnail":null,"sexual":null,"violence":null},"released":"TBA"},
{"id":"v5","title":"Card Five","olang":"en","released":null}
],"more":false}
```
`data/session`, file `edge-authinfo.json`: `{"id":"u0","username":"fixture-user","permissions":["listread","listwrite"],"unknown":1}`. `data/stats`, file `edge-stats-missing-counter.json`: `{"chars":1,"producers":2,"releases":3,"staff":4,"tags":5,"traits":6}`. `data/vnlist`, file `edge-ulist-sweep-page.json`: `{"results":[{"id":"v1","lastmod":1700000100},{"id":"v2","lastmod":1700000300}],"more":false}`. `data/vnlist`, file `edge-ulist-labels.json`: `{"labels":[{"id":0,"private":false,"label":"No label","count":2},{"id":1,"private":false,"label":"Playing","count":1},{"id":10,"private":true,"label":"Custom A"}]}`.

`data/vnlist`, file `edge-ulist-page.json`:
```json
{"results":[
{"id":"v1","added":1700000000,"lastmod":1700000100,"voted":1700000050,"vote":85,"notes":"note","labels":[{"id":1,"label":"Playing"},{"id":7,"label":"Voted"}],"vn":{"title":"Card One","alttitle":null,"titles":[{"lang":"ja","title":"x","latin":"y","official":true,"main":true}],"olang":"ja","image":{"thumbnail":"https://example.org/t1.jpg","sexual":0,"violence":0.5,"dims":[100,150]},"released":"2020-05-17","length":3,"length_minutes":600,"length_votes":4,"rating":71.5,"votecount":10}},
{"id":"v2","added":1700000200,"lastmod":1700000300,"voted":null,"vote":null,"notes":null,"labels":[],"vn":{"title":"Card Two","olang":"en","image":null,"released":"TBA"}},
{"id":"v3","added":1,"lastmod":2,"labels":[],"vn":{"title":"Card Three","released":"2020"}},
{"id":"v4","added":1,"lastmod":2,"labels":[],"vn":{"title":"Card Four","released":"2020-05"}},
{"id":"v5","added":1,"lastmod":2,"labels":[],"vn":{"title":"Card Five","released":null}}
],"more":true}
```
`data/vndetails`, file `edge-vn-details-unknowns.json`:
```json
{"results":[{"id":"v1","title":"Fixture","alttitle":null,"titles":[{"lang":"ja","title":"x","latin":"","official":true,"main":true}],"olang":"ja","image":null,"released":"TBA","devstatus":0,
"extlinks":[{"url":"https://example.org/a","label":"A","name":"a","id":5},{"url":"https://example.org/b","label":"B","name":"b","id":"b1"},{"url":"https://example.org/c","label":"C","name":"c","id":null}],
"editions":[{"eid":1,"lang":null,"name":"E","official":true}],
"relations":[{"id":"v2","title":"R","alttitle":null,"relation":"zzz","relation_official":false,"released":null,"rating":null,"olang":"ja","devstatus":0,"image":null}],
"staff":[{"id":"s1","aid":1,"eid":null,"name":"N","original":null,"role":"scenario","note":null}],
"va":[{"note":null,"character":{"id":"c1","name":"C","original":null,"image":null},"staff":{"id":"s2","aid":2,"name":"V","original":null}}],
"tags":[{"id":"g1","name":"T","rating":2.5,"spoiler":1,"lie":true,"category":"cont"}],"screenshots":[],"zzz":1}],"more":false}
```
`data/vndetails`, file `edge-characters-shapes.json`:
```json
{"results":[
{"id":"c1","name":"Char One","original":null,"aliases":[],"description":null,"image":{"url":"https://example.org/c1.jpg","dims":[100,200],"sexual":0,"violence":0},"sex":["f","f"],"gender":["f","f"],"age":null,"birthday":[3,14],"blood_type":"a","height":150,"weight":40,"bust":80,"waist":55,"hips":82,"cup":null,
"traits":[{"id":"i1","name":"Trait","group_id":"i2","group_name":"Group","spoiler":0,"lie":false}],
"vns":[{"id":"v1","role":"main","spoiler":0,"release":null},{"id":"v2","role":"side","spoiler":1,"release":{"id":"r1"}}]},
{"id":"c2","name":"Char Two","image":null,"sex":[],"gender":[],"birthday":null,"traits":[],"vns":[]}
],"more":false}
```
`data/vndetails`, file `edge-releases-shapes.json`:
```json
{"results":[
{"id":"r1","title":"Rel One","alttitle":null,"languages":[{"lang":"en","title":"Rel One","latin":null,"mtl":false,"main":true}],"platforms":["win"],"media":[{"medium":"dvd","qty":2}],"released":"2020-05-17","minage":18,"patch":false,"freeware":false,"uncensored":null,"official":true,"has_ero":true,"voiced":1,"resolution":[1280,720],"engine":null,"gtin":null,"catalog":null,"notes":null,
"vns":[{"id":"v1","rtype":"complete"}],"producers":[{"id":"p1","name":"Prod","original":null,"developer":true,"publisher":false}],"extlinks":[{"url":"https://example.org/r1","label":"R","name":"r","id":"x1"}]},
{"id":"r2","title":"Rel Two","languages":[],"platforms":[],"media":[],"released":"TBA","resolution":"non-standard","vns":[],"producers":[],"extlinks":[]}
],"more":false}
```

## Specification
### Token bucket
State, all guarded by one `synchronized` block (no coroutine mutex, so no lock is held while a coroutine is suspended):
- `full` is `capacity * refillInterval`.
- `balance` is a `Duration` that starts at `initialTokens * refillInterval`. One token is worth one `refillInterval`. `balance` can be negative: that is a debt, the time the next waiters must wait.
- `mark` is a `TimeMark` of `timeSource`, taken when the bucket is created.

```
refill():                      // call only inside synchronized
    elapsed = mark.elapsedNow()
    mark = mark + elapsed
    balance = min(full, balance + elapsed)

acquire():
    wait = synchronized {
        refill()
        balance = balance - refillInterval
        if (balance < ZERO) -balance else ZERO
    }
    if (wait == ZERO) return
    try {
        delay(wait)
    } catch (e: CancellationException) {
        synchronized { balance = min(full, balance + refillInterval) }
        throw e
    }

drain():
    synchronized {
        refill()
        balance = min(balance, ZERO)
    }
```
1. A call that finds `balance >= refillInterval` takes a token and does not wait. A call that finds less waits for exactly the missing time: the bound of `L2-I2` follows because every returned call has consumed one `refillInterval` of the time that has passed plus `capacity * refillInterval` at the start.
2. Waiters are served in the order of their `synchronized` entry: each one increases the debt by one interval, so the n-th waiter waits n intervals minus the credit.
3. After `drain()` the balance is zero or negative, so the next call waits at least one full `refillInterval` (1.6 s with the defaults).
4. `Duration.INFINITE` never occurs: the constructor limits `capacity * refillInterval` to the range of `Duration`. A `refillInterval` so large that the product overflows is a programming error and is not guarded.

Worked values with the defaults (capacity 10, interval 1,600 ms), the test uses these numbers:
| Situation | Result |
|---|---|
| 10 sequential calls at time 0 | no wait |
| 11th call at time 0 | returns at 1.6 s |
| 17th call at time 0 | returns at 11.2 s (7 intervals) |
| 150 concurrent calls at time 0 | 10 at time 0, then one every 1.6 s, the last at 224 s |
| 400 sequential calls | the 400th is sent at 624 s; any window of 300 s holds at most 197 sends |
| 5 minutes of silence | the bucket is full again: 10 calls without a wait |

### Error mapping
The table is applied by `HttpCaller.execute` to every attempt, top to bottom; the first row that matches wins.
| Outcome of the attempt | Result |
|---|---|
| `CancellationException` | rethrown unchanged, never wrapped |
| `IOException` thrown while sending or reading (timeout, DNS, TLS, refused connection, cleartext refused, broken stream) | `Offline(endpoint, cause)` |
| any other `Exception` thrown by the client | `Unknown(endpoint, status = null, body = null, cause)` |
| status 200 to 299 | the response is returned |
| status 401 | `Unauthorized(endpoint)` |
| status 429 | [Retry on 429](#retry-on-429) |
| status 500 to 599 | `Server(endpoint, status)` |
| every other status (100 to 199, 300 to 399, 400, 403, 404, 405, 4xx other than 401 and 429, and anything above 599) | `Unknown(endpoint, status, body, null)` where `body` is the first 200 characters of the response text, or null when the text cannot be read |

Reading the body of a response is part of the attempt: an `IOException` thrown while the body is read (by `bodyAsText()` in `HttpCaller` for an error status, or in `VndbApi` for a 2xx status) is `Offline`, and is not retried. `VndbApi` adds one more row: a response with a 2xx status whose body cannot be decoded into the requested type is `Malformed(endpoint, reason)`, where `reason` follows the `Malformed` rule below.

`Malformed` rule (errata E1; the classes below were measured with Ktor 3.6.2 and kotlinx.serialization 1.13.0, on 2026-12-20). `VndbApi` catches exactly `io.ktor.serialization.ContentConvertException` (the plugin throws its subclass `JsonConvertException` for a body that cannot be decoded), `io.ktor.client.call.NoTransformationFoundException` (the plugin does not handle the content type, or there is no content type, or the response has no content) and `kotlinx.serialization.SerializationException` (thrown by `decodeWith`). It catches nothing else: an `IOException` is `Offline`, a `CancellationException` is rethrown, any other `Throwable` is not caught. The `reason` is, in this order: the simple class name of the `cause` when the caught exception has one (`MissingFieldException` for an absent required member, `JsonDecodingException` for a body that is not JSON, an empty body, `null` for a non-null type or a wrong type); otherwise the simple class name of the caught exception (`NoTransformationFoundException` for a 2xx response whose content type is not `application/json`, including `text/html`, `text/plain`, no content type and `204`). The message of the exception is never read: for a body that is not JSON or has a wrong type it holds a part of the body. A `Malformed` error has no `cause` and no other value in `reason`.

A 5xx response is not retried, a `Server` error is final for the call (`API-CLI-4` retries `429` only). A `400` or `404` is `Unknown` with its body, because the API explains a rejected query in the body (see the error table of [overview](../../api/overview.md)). The error texts hold the endpoint and the status, never the `Authorization` header and never the request body (`L2-I1`).

### Retry on 429
```
execute(endpoint, block):
    retries = 0
    loop:
        bucket.acquire()
        response = send(block)                 // exceptions: see Error mapping
        status = response.status
        if status in 200..299: return response
        if status != 429: throw mapped error    // 401, 5xx, others
        bucket.drain()
        retryAfter = parseRetryAfter(response.headers["Retry-After"])   // Duration? in whole seconds
        if (retryAfter != null && retryAfter > policy.maxRetryAfter) throw RateLimited(endpoint, retryAfter)
        if (retries >= policy.maxRetries) throw RateLimited(endpoint, retryAfter)
        delay(retryAfter ?: policy.backoff[retries])
        retries = retries + 1
```
1. `drain()` runs on every `429`, including the one that ends the call, so that the next call also waits.
2. `parseRetryAfter`: trim the header value; if it matches `[0-9]{1,9}` the result is that number of seconds, otherwise null (an HTTP date, a negative number, a decimal, an empty value and a missing header are all null).
3. `Retry-After: 0` is a valid value: the delay is zero, but `drain()` left no token, so the retry is sent after the bucket wait of one `refillInterval` (1.6 s with the defaults). In general the time between a `429` and its retry is the larger of the delay and one `refillInterval`: 2 s, 4 s and 8 s for the three backoff values, 30 s for `Retry-After: 30`.
4. With the defaults a call that always gets `429` without `Retry-After` sends 4 requests and waits 2 s, 4 s and 8 s plus the bucket waits, then throws `RateLimited(endpoint, null)`.
5. `Retry-After: 31` ends the call at once with `RateLimited(endpoint, 31 s)` after one request. `Retry-After: 30` waits 30 s and retries.
6. The delay of step `delay(...)` is a coroutine `delay`: it is cancellable, and cancellation is never wrapped.

### OkHttp factory
1. The client is built from `OkHttpClient.Builder()` with: the timeouts given to the factory (10 seconds each and a 15-second call by default; the `vndb` client is built with a call timeout of zero, and the Ktor `HttpTimeout` plugin carries the three values of [Parameters](#parameters)), `connectionSpecs` as given, `followRedirects(false)`, `followSslRedirects(false)`, `cache` as given when not null, then the `User-Agent` interceptor when `userAgent` is not null, then `interceptors` in order.
2. The `User-Agent` interceptor replaces the header: `request.newBuilder().header("User-Agent", userAgent)` (`header` replaces, `addHeader` would append).
3. The factory does not call `addNetworkInterceptor`, `eventListener`, `dns`, `proxy`, `sslSocketFactory`, `certificatePinner` or `hostnameVerifier`: the platform defaults apply (`SEC-3`).
4. Tests that talk to `mockwebserver3` pass `connectionSpecs = listOf(ConnectionSpec.CLEARTEXT)`; production code never does.
5. The result is built once per library and is shared by the Ktor client only. Coil and PostHog build their own with the same factory in their own lots (ADR 0016).

### Filter JSON
A predicate is `[name, operator, value]`. The JSON is built with `JsonArray` and `JsonPrimitive` and printed by the serializer, never by string concatenation (`API-FLT-1`).
| Filter | JSON |
|---|---|
| `IdFilter(v17)` | `["id","=","v17"]` |
| `SearchFilter("clannad")` | `["search","=","clannad"]` |
| `LanguageFilter("en")` | `["lang","=","en"]` |
| `OriginalLanguageFilter("ja")` | `["olang","=","ja"]` |
| `PlatformFilter("win")` | `["platform","=","win"]` |
| `TagFilter("g505")` (both defaults) | `["tag","=","g505"]` |
| `TagFilter("g505", maxSpoiler = 1, minLevel = 1.5)` | `["tag","=",["g505",1,1.5]]` |
| `TagFilter("g505", maxSpoiler = 0, minLevel = 1.0)` | `["tag","=",["g505",0,1.0]]` |
| `LengthFilter(NotEqual, 3)` | `["length","!=",3]` |
| `ReleasedFilter(GreaterOrEqual, OfDate("2020-01-01"))` | `["released",">=","2020-01-01"]` |
| `ReleasedFilter(LessOrEqual, Today)` | `["released","<=","today"]` |
| `ReleasedFilter(Equal, Unknown)` | `["released","=","unknown"]` |
| `RatingFilter(GreaterOrEqual, 80)` | `["rating",">=",80]` |
| `VoteCountFilter(GreaterOrEqual, 100)` | `["votecount",">=",100]` |
| `DevStatusFilter(Equal, 0)` | `["devstatus","=",0]` |
| `LabelFilter(7, NotEqual)` | `["label","!=",7]` |
| `VnOfFilter(v4)` | `["vn","=",["id","=","v4"]]` |
| `AndFilter([a, b])` | `["and",<a>,<b>]` |
| `OrFilter([a, b])` | `["or",<a>,<b>]` |

Rules:
1. The operator symbol is the `symbol` of the enum. Ordering operators exist only on the filters whose constructor takes `OrderingOperator`; `LengthFilter`, `DevStatusFilter` and `LabelFilter` take `EqualityOperator`, so `length >= 3` cannot be written (`API-FLT-2`).
2. `TagFilter` with `maxSpoiler = 0` and `minLevel = 0.0` is always the plain id form; any other pair is the three-element form. `maxSpoiler` is written as an integer, `minLevel` as a decimal that always has a fractional part (`1.0`, `1.5`).
3. Predicate count: each predicate above counts 1, except `VnOfFilter`, which counts 2 (the outer predicate and the inner `id` predicate). `AndFilter` and `OrFilter` count the sum of their operands and add nothing for the combinator. The count of `anyOfIds` of 100 ids is 100.
4. The endpoints of each filter are in [contracts](contracts.md#4-vndb-protocol-supportvndbclient); the ranges are checked by `require` in the constructor, with a message that names the filter and never holds a user value longer than 40 characters.
5. `LanguageFilter` and `OriginalLanguageFilter` reject the code `zh` (`API-PIT-20`): the valid Chinese codes are `zh-Hans` and `zh-Hant`. `PlatformFilter` accepts any non-blank code: the list of platforms is not in L2.
6. `TagFilter.tagId` matches `g[0-9]+`.

### Query body
`VndbQuery.toJson()` returns a `JsonObject` with these members, always, in this order:
1. `filters`: the JSON of the filter, or `[]` (an empty array) when the filter is null.
2. `fields`: the string of the field set.
3. `sort`: the `key` of the sort enum.
4. `reverse`: the boolean.
5. `results`: the integer.
6. `page`: the integer.

The body is sent as the compact JSON text of that object, with the header `Content-Type: application/json`. No other member is ever sent (`user`, `count`, `compact_filters` and `normalized_filters` are not used: `API-PIT-22`).

Checks, in this order, each a `require` that throws `IllegalArgumentException` (the first failing check wins):
1. `results` is at least 1.
2. `page` is at least 1.
3. The filter, when not null, accepts the endpoint of the query.
4. When the sort key is `searchrank`: the filter is a `SearchFilter`, or an `AndFilter` with exactly one `SearchFilter` among its direct operands (`API-PIT-17`).

`withPage(page)` runs the same checks again with the new page.

`VndbApi.query` and `VndbApi.pages` then check, before any request and with no report, that `results` is at most `settings.maxResultsPerPage` (100 by default) and that the filter holds at most `settings.maxFilterPredicates` predicates (1000 by default); each failure is an `IllegalArgumentException`. The bounds are inclusive: 100 results and 1,000 predicates are accepted, 101 and 1,001 are not.

### Pagination
```
pages(query, serializer, auth) = flow {
    var page = query.page
    var emitted = 0
    while (true) {
        val result = fetchPage(query.withPage(page), serializer, auth)   // reported once on failure
        emit(result)
        emitted = emitted + 1
        if (!result.more) return
        if (emitted == settings.maxPages) throw reportedMalformed("POST " + query.endpoint.path, "PageLimitExceeded")
        page = page + 1
    }
}
```
1. The first request is the page of the query (1 for every DataSource function of L2). Each next request sends the same body with `page` plus one.
2. A page is emitted before the next one is requested, so a collector that stops after the first page causes one request.
3. A flow that was already collected can be collected again: it starts from the first page again (the flow is cold).
4. `emit` is called outside the `try` that reports errors, so an exception thrown by the collector is never reported as a network error (exception transparency).
5. With 100 results per page, `more` is the only stop signal. A page with fewer results than asked and `more == true` is followed (no inference from the size).

### Reporting
1. `VndbApi` reports an error with `errorReporter.capture(error)` only when it is not an `ExpectedFailure` (today `Malformed` or `Unknown`), once per failed call, then rethrows the same instance.
2. `Offline`, `Unauthorized`, `RateLimited` and `Server` are expected conditions: they implement `ExpectedFailure` and are not reported (`L2-I14`, `L2-I17`).
3. A `pages` flow that fails on page 3 reports one error, for that page. The error of the 500-page limit is reported once too.
4. `capture` is a suspend function that never throws. If the coroutine is cancelled during `capture`, the cancellation is rethrown instead of the error.
5. A `CancellationException` is never reported.
6. An `ExpectedFailure` is never reported by any path: `AppErrorReporter` ignores it, so it stays silent when it escapes to `onEachReporting` or to the exception handler (`ARCH-STATE-20`, `L2-I18`).
7. An unexpected failure is reported once: `VndbApi` reports it, and `AppErrorReporter` ignores the same instance when the last net hands it over again. A wrapper that holds it as a cause is another instance and is reported on its own (`L2-I19`).

### Released parsing
`Released.parse(raw)`:
```
if raw == null or raw.isBlank(): return null
if raw == "TBA": return Tba                       // exact, case-sensitive
if raw matches [0-9]{4}:                          // ASCII digits only
    year = raw.toInt(); return if (year >= 1) YearOnly(year) else Unrecognised(raw)
if raw matches [0-9]{4}-[0-9]{2}:
    return if (year >= 1 and month in 1..12) YearAndMonth(year, month) else Unrecognised(raw)
if raw matches [0-9]{4}-[0-9]{2}-[0-9]{2}:
    return if (LocalDate.of(year, month, day) is valid) FullDate(year, month, day) else Unrecognised(raw)
return Unrecognised(raw)
```
The checks use `java.time.LocalDate.of` and catch `DateTimeException`; no other date API. `"2024-02-30"` and `"0000"` and `"2024-13"` are `Unrecognised`. The input is not trimmed: `" 2024"` is `Unrecognised`. The function never throws.

### Title rule
`DisplayTitles.of(title, alttitle)` is `DisplayTitles(romanized = title, original = alttitle.nullIfBlank() ?: title)` (`API-FLD-3`). A `latin` that is blank is read through `nullIfBlank()` by the caller; L2 does not apply it inside a DTO.

### VN identifier
1. `VnId.parse("v17")` is `VnId(17)`.
2. `VnId.parse` returns null for: the empty string, `v`, `V17`, `v0`, `v017`, `v-1`, `v+1`, `v1.5`, `v 17`, `17`, `v2147483648` (above `Int.MAX_VALUE`) and any string with a non-ASCII digit. It is `v2147483647` that is the largest accepted.
3. The constructor throws `IllegalArgumentException` for 0 and negative numbers.
4. The serializer writes `"v17"` and reads a JSON string through `parse`; a JSON number, `null` for a non-null member or an invalid string fails the decoding with `SerializationException`.

### Authorization header
1. `VndbApi` is the only class that writes `Authorization`. It writes `Authorization: Token <value>` for a `VndbAuth.Token` and nothing for `Anonymous`.
2. The request URL is always `config.baseUrl` plus the path, so the header only goes to the configured host.
3. A redirect is never followed (`followRedirects = false` in Ktor, `followRedirects(false)` in OkHttp): a `3xx` is an `Unknown` error, so the header cannot reach another host.
4. No log, interceptor or exception reads a header value (`API-CLI-12`).

### Contract tests
1. A test class named `*ContractTest` calls the live public or authenticated API with the same DataSource and `VndbApi` as the app, built with `createVndbApi(createOkHttpClient(userAgent = "VNDBA-contract-test"), reporter)`.
2. It reads the token from the environment variable `VNDB_TOKEN` only when its endpoint needs one, and skips with `Assume.assumeTrue("VNDB_TOKEN is not set", token != null)` when the variable is missing or blank. The token is never printed, written to a file or put in an assertion message.
3. It sends at most 20 requests per class and respects the bucket of the client it uses.
4. It only reads. The only contract tests that may write are those of lot L10.
5. The contract tests of L2 are in [tests](tests.md#tests); they are run by `./gradlew contractTest` and never by `check`.

### Models and mapping
The rule is in [contracts](contracts.md#56-models-mapping-and-repositories). The three conversions that need code are exact:
```
sizeOf(dims):      if (dims != null && dims.size == 2) ImageSize(dims[0], dims[1]) else null
birthdayOf(list):  if (list != null && list.size == 2) Birthday(month = list[0], day = list[1]) else null
resolutionOf(e):   if (e is JsonArray && e.size == 2 && e[0].isInt() && e[1].isInt()) Resolution(e[0].int, e[1].int) else null
                   // isInt(): a JsonPrimitive that is not a string and whose content parses with toIntOrNull()
extLinkIdOf(p):    if (p == null || p is JsonNull) null else p.content      // a JSON number 5 gives "5", a string "b1" gives "b1"
```
1. `sizeOf` and `birthdayOf` check the count only: `[0, 0]` and `[13, 40]` are kept as they are.
2. `resolutionOf` returns null for `[1280]`, `[1280, 720, 1]`, `["a", "b"]`, `[1280.5, 720]`, `"non-standard"`, `null` and an object.
3. `Instant.ofEpochSecond(0)` is a valid value: an `added` of 0 is the 1st of January 1970, not an absent date.
4. The Repository applies the mapping on the dispatcher of its caller, once per item, in the order of the page. A page whose `results` is empty maps to a `Page` whose `items` is empty.
5. `VndbPage.count` is not carried to `Page`: no query of 5.0.0 asks for it (`API-PIT-22`).
