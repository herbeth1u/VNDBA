# Lot L2 - References
Purpose: keep the evidence behind the lot (hypotheses, prototypes, measurements, rejected options, sources), read only on demand.
Status: draft, last reviewed 2026-12-16

## Hypotheses
| ID | Hypothesis (a sentence that can be false) | Confirmed if | Result |
|---|---|---|---|
| H1 | A token bucket of the default capacity 10 and one token per 1,600 ms never lets more than 197 requests through in any 300 s window | The arithmetic holds (10 plus 187 whole refills in 300 s) and `HeavySessionTest` finds a maximum of 197 on 400 sequential requests | Decided (arithmetic, replayed by the test in step 6) |
| H2 | A first synchronisation of 527 entries costs 8 requests and needs no wait | 1 `/authinfo`, 1 `/ulist_labels` and 6 pages of 100 entries are at most 10 requests | Decided (arithmetic, replayed by the test in step 6) |
| H3 | With the Ktor `ContentEncoding` plugin on OkHttp, the request carries one `Accept-Encoding: gzip` and the body is decoded once | `GzipOnTheWireTest` records the request and reads the decoded body | Measured (JVM, `mockwebserver3`, 2026-12-20); replayed by the test |
| H4 | With `ContentNegotiation`, R8 still leaves no YAML class (`kaml`, `snakeyaml`) in the release dex (measured on a scratch project, 2026-12-20) | `apkanalyzer dex packages --defined-only` lists no class of `org.yaml`, `com.charleskorn.kaml` or `org.snakeyaml` | Open (acceptance criterion 7) |
| H5 | `POST /ulist` accepts `"filters":[]` like the other endpoints | `VnListContractTest.firstPageOfEntriesStillDecodes` gets a `200` | Confirmed on 2026-12-20 (pull request 4, `./gradlew contractTest`, the three tests of `VnListContractTest` ran and passed, the first request of `firstPageOfEntriesStillDecodes` carries `"filters":[]`); the design stays. `[]` is the documented default of `filters` in [overview](../../api/overview.md) |
| H6 | The recorded JSON types of the public endpoints are the ones the DTOs use | Every `real-*` fixture decodes and the live shapes listed below match | Measured (2026-12-16, PC to API) |
| H7 | Ktor 3.6.2 and OkHttp 5.5.1 are the latest stable versions and exist as the artifacts of step 2 | The Maven metadata lists them and their release-notes URLs answer 200 | Measured (2026-12-16) |

## Prototypes and measurements
No prototype code was kept. The live probes were throwaway PowerShell commands run on 2026-12-16 from the development PC against the public API, without a token and outside the repository. They only read.

### Live JSON types (2026-12-16, PC to API, one run each)
Requests: `POST /vn` for v4 with the six detail sets, `POST /character` and `POST /release` for v4, one `RANK_CARD` page, and `GET /stats`. The figures are the types seen, not timings.
| Member | Seen | Type chosen |
|---|---|---|
| `image.sexual`, `image.violence` | decimals (for example 0.5) | `Double?` |
| `image.id`, `image.dims`, `image.thumbnail_dims` | string such as `cv75895`; two integers | `String?`, `List<Int>?` |
| `rating`, `average` | decimals | `Double?` |
| `votecount`, `length_*` | integers | `Int?` |
| `tags.rating`, `tags.spoiler`, `tags.lie`, `tags.category` | decimal, integer, boolean, string | `Double?`, `Int?`, `Boolean?`, `String?` |
| `extlinks.id` | string in every sample | `JsonPrimitive?` (a number or a null is possible and must not fail) |
| `staff.eid`, `staff.aid` | `eid` can be null; `aid` is an integer | `Int?` for both |
| `va.character.image`, `va.note`, `developers.original`, `relations.rating`, `titles.latin` | can be null | nullable members |
| `editions.eid` | integer | `Int` |
| `sex`, `gender` of a character | arrays of 2 strings | `List<String>` |
| `birthday` | `[month, day]` integers | `List<Int>?` |
| `blood_type`, `cup`, `age`, `catalog` | `cup`, `age` and `catalog` can be null | nullable members |
| `height`, `weight`, `bust`, `waist`, `hips` | integers | `Int?` |
| `vns[].release` of a character | null or an object with `id` | `CharacterReleaseRefDto?` |
| `traits[]` of a character | `id`, `name`, `group_id`, `group_name`, `spoiler` (integer), `lie` (boolean) | `CharacterTraitDto` |
| `resolution` of a release | `[int, int]` in the sample | `JsonElement?` (other shapes are possible) |
| `voiced`, `minage` | integers | `Int?` |
| `uncensored` | can be null | `Boolean?` |
| `media[]`, `producers[]`, `languages[]`, `vns[].rtype` | `medium` and `qty`; `developer` and `publisher` booleans; `lang`, `title`, `latin`, `mtl`, `main`; a string | the DTOs of [contracts](contracts.md#55-datavndetails) |
| `/stats` | seven integers | `StatsDto` |
| A search or ranking card | matches the `RANK_CARD` set | `VnCardDto` |

### Arithmetic of the token bucket
- Capacity 10 and refill 1,600 ms: in a window of 300 s, 300 / 1.6 = 187.5, so 187 whole refills, so at most 10 + 187 = 197 requests. The limit is 200 per 5 minutes ([client rules](../../api/client-rules.md)). The margin is 3 requests.
- A capacity of 13 gives exactly 200 and no margin; a capacity of 14 or more gives 201 or more by arithmetic (capacity plus 187). The owner chose no upper bound for the remote value (Q5), so this is a known risk of the [README](README.md#known-risks), and the default stays 10.
- 150 concurrent requests: 10 at time 0, then one per 1.6 s; the 150th is the 140th refill: 140 x 1.6 s = 224 s.
- 17 sequential requests: the 17th is the 7th refill: 7 x 1.6 s = 11.2 s.
- 400 sequential requests: the 400th is the 390th refill: 390 x 1.6 s = 624 s.

### Maven Central and release notes (2026-12-16)
- `io.ktor:ktor-client-core`, `ktor-client-okhttp`, `ktor-client-content-negotiation`, `ktor-serialization-kotlinx-json` and `ktor-client-mock` list 3.6.2 as the latest stable version.
- `com.squareup.okhttp3:okhttp` and `mockwebserver3` list 5.5.1 as the latest stable version.
- The two release-notes URLs of the Sources answered HTTP 200. The page `https://square.github.io/okhttp/changelogs/changelog/` answered 404 and is not used.

## Rejected options
- A single `:support:vndbclient` that also holds `VnId`, `Released` and the shared DTOs: rejected, because every `:data` module would see the whole protocol to read a vocabulary type, and the vocabulary has a different rate of change from the protocol.
- A `:support` module that holds every DTO and field set: rejected, because a change to one screen's set would rebuild every consumer, and `API-FLD-1` puts a constant next to its DTO.
- One `:data:vncards`-style module per ranking: rejected, because Search and the four rankings use the same `RANK_CARD` set and one DTO.
- Decoding the response text by hand without a Ktor plugin: considered first, rejected by the owner on 2026-12-20 in favour of the standard `ContentNegotiation` (errata E1, [ADR 0022](../../decisions/0022-vndb-client-in-two-support-modules.md)).
- OkHttp's transparent gzip as the one layer: rejected by the owner on 2026-12-20, the Ktor plugin carries the same features and is configured by the VNDB module (errata E2).
- The four timeouts on the OkHttp client: rejected by the owner on 2026-12-20, the Ktor `HttpTimeout` plugin matches connect, read and call (errata E2).
- A coroutine `Mutex` around the token bucket: rejected, because a mutex held during `delay` makes a cancelled waiter block the next one, and the credit and debt model needs no lock while waiting.
- A remote capacity bounded to 1 to 10 (the first design): rejected by the owner (Q5), who wants no upper limit on any remote value. A bound can be added in the telemetry lots.
- Repositories that return the DTOs, with the mapping left to the consumers (the first design): rejected by the owner (Q4), because a Repository must expose agnostic business models and keep the serializer types in its module.
- A `:data` module that holds the shared vocabulary so that features may use it: rejected, because it needs an exception to the rule that every `:data` module has a Repository and a DataSource (`ARCH-MOD-4`), and the name of a model-only module is misleading.
- Plain `String` and `Int` at the Repository boundary instead of `VnId`, `Released` and `Page`: rejected, because every consumer would parse the date and the identifier again and the title and release rules would not be shared types.
- Giving features a declared dependency on `:support:vndbclient`: rejected, because it exposes `VndbApi`, the filters and the queries to the screens and breaks `ARCH-DEP-10` for the whole module.
- Retrying a `5xx`: rejected, because `API-CLI-4` retries `429` only, and a retry of a server error can repeat a heavy query.
- `VndbAuth.Token` as a `data class`: rejected, because `toString`, `copy` and `component1` would expose the token.
- A `Retry-After` given as an HTTP date: not supported (treated as absent), because the API sends no such header that was ever seen (`API-PIT-32`) and a clock-dependent wait cannot be tested with virtual time without a second source of time.

## Sources
- Ktor 3.6.2 release notes: https://github.com/ktorio/ktor/releases/tag/3.6.2
- OkHttp 5.5.1 release notes: https://github.com/square/okhttp/releases/tag/parent-5.5.1
- Maven metadata of Ktor client core: https://repo1.maven.org/maven2/io/ktor/ktor-client-core/maven-metadata.xml
- Maven metadata of OkHttp: https://repo1.maven.org/maven2/com/squareup/okhttp3/okhttp/maven-metadata.xml
- [API overview](../../api/overview.md), [client rules](../../api/client-rules.md), [field sets](../../api/field-sets.md), [filters and sorting](../../api/filters-and-sorting.md), [rankings and stats](../../api/rankings-and-stats.md), [pitfalls](../../api/pitfalls.md), [fixtures and tests](../../api/fixtures-and-tests.md): the repository documents that this lot makes executable.
