# ADR 0022: The VNDB client is split into a generic `:core:network`, two `:support` modules and one `:data` module per consumer

Purpose: record where the VNDB client lives, how it limits and retries requests, how it maps errors and reports them, which models the Repositories return, and the one exception to `ARCH-DEP-10` that lets features name the shared VNDB vocabulary.
Status: Accepted. Amended by [0032](0032-telemetry-in-one-lot.md)
Date: 2026-12-20

This record specifies the module map that [ADR 0002](0002-core-generic-support-root-session-and-stats.md) left open ("which concerns are extracted into `:support` modules: lot L2") and the factory that [ADR 0016](0016-one-okhttpclient-per-library.md) left open. It amends `ARCH-DEP-10` of ADR 0002. The full contracts are in the [specification of lot L2](../specs/L2/README.md).

## Context
- Lot L2 builds the one HTTP client of VNDBA and the typed code of every endpoint that 5.0.0 reads. `:core` is generic (`ARCH-DEP-3`), so the VNDB protocol cannot live there. A `:support` module exists for VNDB logic shared by two or more `:data` modules (`ARCH-MOD-6`), and there is no catch-all module.
- Five consumers need the client: `/authinfo`, `/stats`, Search and rankings, VN details, and `/ulist`. They share the protocol (query body, filters, pagination, authentication, error reporting) and a small vocabulary (`VnId`, `Released`, `DisplayTitles`, the image and title DTOs, `Page`). They share no field set (`API-FLD-1`).
- The API allows 200 requests per 5 minutes and 1 second of execution time per minute ([client rules](../api/client-rules.md)). A 527-entry synchronisation costs 8 requests and a heavy session about 150.
- A `Repository` must expose models that do not depend on the wire format, so that a change of a DTO does not reach a screen. The owner decided this on 2026-12-16.
- Features need to name `VnId`, `Page` and `ReleasedFilterValue`, but `ARCH-DEP-10` forbids a dependency of `:app`, `:feature` and `:domain` on a `:support` module.
- Ktor `ContentNegotiation` and `ktor-serialization-kotlinx-json` bring a YAML stack (`kaml`, `snakeyaml-engine-kmp`) in the dependency tree. A test on 2026-12-20 shows that R8 removes it from the release dex (see Evidence), so it does not decide the choice.

## Decision
Status: Decided (the owner, 2026-12-16, in the questions Q1 to Q6 of the L2 specification), except where a line says Recommended.

### Module map
- `:core:network` is generic: the `OkHttpClient` factory, the token bucket, the retry policy, the six error types, the HTTP caller and the JSON configuration. It holds no VNDB word (`ARCH-DEP-3`).
- `:support:vndbmodel` holds the vocabulary: `VnId`, `Released`, `DisplayTitles`, `ReleasedFilterValue`, `Page` and the image and title DTOs and models. It depends on no project module.
- `:support:vndbclient` holds the protocol: `VndbApi`, `VndbClientSettings`, queries, typed filters and sorts, pagination, authentication, reporting and the Koin module. It depends on `:core:network`, `:core:logging`, `:core:info` and `:support:vndbmodel`.
- Each consumer has its own `:data` module with its field sets, internal DTOs, remote DataSource, models, mappers and Repository: `:data:session`, `:data:stats`, `:data:vncards` (Search and the four rankings), `:data:vndetails`, and the existing `:data:vnlist`, which gains the remote part of `/ulist` and `/ulist_labels`.
- A field set is one constant in the `:data` module that makes the query; none is shared (`API-FLD-1`).

### Token bucket and settings
- One `TokenBucket` per `VndbApi`, a Koin `single`, so every screen shares it (`API-CLI-2`). Capacity 10, one token per 1,600 ms: at most 10 plus 187 refills, that is 197 requests, in any window of 300 seconds, under the limit of 200. A retry takes a token like any request, and every `429` drains the bucket.
- The algorithm keeps a credit and a debt under `synchronized`, holds no coroutine mutex while waiting, and gives the slot back when a waiter is cancelled.
- `VndbClientSettings` holds thirteen values with minimums and no upper bound: the bucket capacity and refill interval, the retries, the backoff list, the longest `Retry-After`, the page, result, predicate and identifier limits, the three timeouts (connect, socket, call) and the length of an error body. Each becomes a remote flag in telemetry lot T5. In L2 nothing reads a flag: `vndbClientModule` binds the defaults. `baseUrl` and the `User-Agent` stay constants.
- Timeouts: connect 10 seconds, socket 10 seconds, call 15 seconds, set by the Ktor `HttpTimeout` plugin (`API-CLI-3`).

### Retry and errors
- A `429` is retried at most 3 times, after 2, 4 and 8 seconds, or after `Retry-After` when it is a whole number of seconds up to 30. A larger value ends the call with `RateLimited`. Nothing else is retried: a `5xx` is final (`API-CLI-4`).
- There are six error types: `Offline` (any `IOException`), `Unauthorized` (401), `RateLimited`, `Server` (5xx), `Malformed` (a 2xx body that cannot be decoded) and `Unknown` (every other status, with the first 200 characters of the body). `400` and `404` are `Unknown`, because the API explains a rejected query in the body. A `CancellationException` is never wrapped (`API-CLI-13`).
- `Malformed` carries no part of the body. No error holds a header value or the request body.
- Reporting: only `Malformed` and `Unknown` are reported to `ErrorReporter`, once per failed call, by `VndbApi`, which rethrows the same instance. `Offline`, `Unauthorized`, `RateLimited` and `Server` are expected conditions, marked by `ExpectedFailure` ([ADR 0023](0023-expected-failures-are-never-reported-unexpected-ones-once.md)).

### Ktor plugins: one gzip layer, JSON, timeouts and debug logging
- `:core:network` stays generic: `createHttpClient(okHttpClient, timeouts, encodings, logging)` installs the Ktor plugins that its arguments ask for, and `:support:vndbclient` gives the VNDB values (owner decision, 2026-12-20).
- `ContentNegotiation` with `json(NetworkJson)` is always installed (artifacts `ktor-client-content-negotiation` and `ktor-serialization-kotlinx-json`).
- `ContentEncoding` with `gzip` is the one layer that negotiates and decodes gzip (`API-CLI-6`, artifact `ktor-client-encoding`). Measured: it sends `Accept-Encoding: gzip` once, which turns off the transparent gzip of OkHttp, and it decodes an ok body, an error body and a plain body.
- `HttpTimeout` carries the connect, socket and request timeouts (`API-CLI-3`). Measured: the connect timeout ends the call at 523 ms against 513 ms for OkHttp, and the request timeout at 1,024 ms against 1,013 ms for the call timeout of OkHttp; a socket timeout is a `SocketTimeoutException` like the read timeout. The one difference is that the plugin has a single socket timeout for reading and writing, so there is no separate write timeout; the requests are small queries and the owner accepted it. Every timeout error is an `IOException`, hence `Offline`. A value of the plugin wins over the same value of the OkHttp client (measured: a socket timeout of 300 ms over a read timeout of 60 s ends at 388 ms), but it does not replace the call timeout of the OkHttp client when it sets none, so the `vndb` client is built with a call timeout of zero and the plugin carries the call timeout.
- `Logging` (artifact `ktor-client-logging`) is installed only when `createVndbApi` receives an `HttpLogging`, which `vndbClientModule` builds only when `AppInfo.isDebug`: level `HEADERS` at most (the type has no `BODY`), the header `Authorization` sanitized, and a sink `HttpLogSink` that `:app` binds to `android.util.Log`. Measured: at `INFO`, `HEADERS` and `BODY` the token never appears (`Authorization: ***`), while `BODY` prints the request and the response bodies, which is why it is excluded (`API-CLI-12`). DTOs keep the usual `@Serializable` and `@SerialName` annotations. The `VndbApi` members `query<T>`, `get<T>` and `pages<T>` are inline and reified: they give the `TypeInfo` of `VndbPage<T>` or `T` to `response.body(type)`, so a DataSource names the DTO once and no public function takes a serializer. A successful response whose body cannot be decoded, or whose content type is not JSON (including `204`), makes the plugin throw `JsonConvertException` or `NoTransformationFoundException`; `VndbApi` maps exactly those, plus `SerializationException` from `decode`, to `Malformed`. The `reason` is the simple class name of the cause when there is one (`MissingFieldException`, `JsonDecodingException`), else of the exception itself, and the exception message is never read because it can hold part of the body. Every other failure keeps its own error. Owner decision of 2026-12-20: the standard Ktor behaviour is kept.
- `NetworkJson` uses `ignoreUnknownKeys`, `explicitNulls = false`, `coerceInputValues` and `encodeDefaults = false` (`API-FLD-2`).
- The `OkHttpClient` of the Ktor client is registered by `:support:vndbclient` under the name `vndb`, built by the factory of `:core:network` ([ADR 0016](0016-one-okhttpclient-per-library.md)).

### Authentication
- `Authorization: Token <value>` is written only by `:support:vndbclient`, only for a `VndbAuth.Token`, only to the host of `VndbConfig.baseUrl`. No redirect is followed, so a `3xx` is an `Unknown` error and the header cannot reach another host. `VndbAuth.Token` is a plain class, not a data class, and its `toString` is masked (`SEC-2`, `API-OVR-3`). A data class generates `toString`, `copy`, `componentN`, `equals` and `hashCode` from the token value, so the token could leak through a log line, a destructuring or a comparison. Overriding `toString` alone would still leave `copy` and `component1()` exposing it.
- The `User-Agent` is `VNDBA/<versionName>` and nothing else (`API-OVR-8`).
- Recommended: a Konsist guard fails when a file outside `support/vndbclient/src/main` writes the header, and another fails when a file names `LogLevel.BODY`, `LogLevel.ALL` or `HttpLoggingInterceptor` (`API-CLI-12`).

### Typed requests
- A query is built from a typed filter, a sort per endpoint and a field set. It cannot be built with a result count or a page below 1, with a filter that its endpoint does not accept, or with the sort `searchrank` and no search filter. The upper limits (100 results, 1,000 predicates) are settings that `VndbApi` checks before any request.
- Only the filters that 5.0.0 uses exist. There is no negation helper.
- `VndbApi` has the reified members `query<T>`, `pages<T>`, `get<T>` and `decode<T>` beside the forms that take a serializer, so that a DataSource names the DTO once.
- `pages` follows `more` and nothing else, and stops with `Malformed` after 500 pages.

### Models and mapping
- A Repository takes models from its DataSource and returns models and `Page` only. A DTO and a field set are `internal` in the package `remote` of their module; a model is a plain data class in the package `model`, with no Room or serialization annotation. The mapping follows ten rules and makes no other transformation: no trimming, sorting or filtering, no invented default. A mapping never throws.
- The placeholder `VnListRepository` is replaced by the remote one under the same name. The Room placeholder classes stay for lot L3.
- Recommended: a Konsist guard fails on a DTO, a `@Serializable` or a `kotlinx.serialization` import outside the `remote` package of `app`, `feature`, `domain` and `data` modules. One exemption: a file that declares a `NavKey` may import `kotlinx.serialization` and use `@Serializable`, because `rememberNavBackStack` saves the keys with their `kotlinx.serialization` serializers ([navigation and adaptive](../architecture/navigation-and-adaptive.md), `ARCH-NAV-13`); the `Dto` word stays forbidden there. Decided by the owner, 2026-12-20 (errata E12 of lot L2).

### Amendment of `ARCH-DEP-10`
`:app`, `:feature` and `:domain` never declare a dependency on a `:support` module. The one exception: a `:data` module exposes `:support:vndbmodel` with `api`, and the modules above it then name its types transitively. `:support:vndbclient` stays reachable only from `:data` and `:support` modules, and a `:data` module declares it with `implementation`. The graph task `checkModuleGraph` accepts an exposed edge to `:support:vndbmodel` from `:app`, `:feature` and `:domain`, and rejects every declared edge and every exposed edge to another `:support` module.

### Tests
- `MockEngine` proves everything above the wire; `mockwebserver3` proves the OkHttp stack. Fixtures are `real-*` (recorded from the public API without a token), `edge-*` and invented files, in `src/test/resources/fixtures/` of the module that owns them.
- Contract tests are classes named `*ContractTest`, run by the task `contractTest`, which `test` and `check` never run. They need `VNDB_TOKEN` only for authenticated endpoints, are read-only, and send at most 20 requests per class.

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| One `:support` module for the vocabulary and the protocol | Every `:data` module would see the whole protocol to read a vocabulary type, and the two change at different rates |
| A `:support` module that holds every DTO and field set | A change to one screen's field set would rebuild every consumer, and `API-FLD-1` puts a constant next to its DTO |
| A catch-all `:data:vndb` module | Forbidden by the owner ([ADR 0002](0002-core-generic-support-root-session-and-stats.md)) |
| One `:data` module per ranking | Search and the four rankings use the same `RANK_CARD` set and one DTO |
| A `:data` module that holds the shared vocabulary | It needs an exception to `ARCH-MOD-4` (a Repository and a DataSource in every `:data` module), and the name of a model-only module is misleading |
| Features declare `:support:vndbclient` | It exposes `VndbApi`, the filters and the queries to the screens and breaks `ARCH-DEP-10` for the whole module |
| Plain `String` and `Int` at the Repository boundary | Every consumer would parse the date and the identifier again, and the title and release rules would not be shared types |
| Repositories that return DTOs | A Repository must expose models; the serializer types stay in the module (owner, Q4) |
| Read the body as text and call `NetworkJson.decodeFromString` in `VndbApi`, with no Ktor plugin | Considered first and rejected by the owner on 2026-12-20 in favour of the standard behaviour. It saves about 41 KB of APK (scratch project, R8, indicative) and one dependency, and costs an explicit decode that the plugin does by itself |
| OkHttp's transparent gzip as the one layer | Owner decision of 2026-12-20: the Ktor plugin carries the same features (measured) and `:support:vndbclient` configures it while `:core:network` stays generic. It costs one artifact, `ktor-client-encoding` |
| The four timeouts on the OkHttp client | Owner decision of 2026-12-20: the plugin matches connect, read and call; the only loss is a separate write timeout, accepted because the requests are small. The values of `VndbClientSettings` are then applied in one place |
| A coroutine `Mutex` around the bucket | A mutex held during `delay` makes a cancelled waiter block the next one |
| A remote capacity bounded to 1 to 10 | Rejected by the owner (Q5): no upper limit on a remote value. A bound can be added in the telemetry lots |
| Retry a `5xx` | `API-CLI-4` retries `429` only, and a retry of a server error can repeat a heavy query |
| `VndbAuth.Token` as a data class | `toString`, `copy` and `component1` would expose the token |

## Consequences
- Later lots call a Repository and make no HTTP, JSON or rate-limit decision. The DTOs and field sets are invisible outside their module.
- A change of the common HTTP logic is made once, in the factory. Coil and PostHog build their own clients with it in their own lots.
- Eight modules are added or changed. `:app` neither depends on the four new data modules nor includes them: each feature lot depends on the data modules it needs and includes their Koin modules (errata E14 of lot L2).
- A remote capacity above 13 can exceed 200 requests in 300 seconds, because a window holds at most the capacity plus 187 refills. There is no upper bound, so the API answers `429` and the client retries it. The telemetry lots decide whether to add a bound.
- The one exception to `ARCH-DEP-10` needs code in the graph task and tests that prove both directions.
- Documents changed with this record: [dependency rules](../architecture/dependency-rules.md), [modules](../architecture/modules.md), [data layer](../architecture/data-layer.md), [dependencies](../architecture/dependencies.md), [client rules](../api/client-rules.md), [API overview](../api/overview.md), [field sets](../api/field-sets.md), [filters and sorting](../api/filters-and-sorting.md), [fixtures and tests](../api/fixtures-and-tests.md), [rankings and stats](../api/rankings-and-stats.md), [testing](../process/testing.md), [lots](../process/lots.md), the [roadmap](../roadmap.md), [preferences](../product/preferences.md) and the telemetry lot 5 (deleted since, replaced by [LT](../specs/LT/README.md)).

## Evidence summary
- Arithmetic: 300 s divided by 1.6 s is 187.5, so 187 whole refills and at most 197 requests in a window. A capacity of 13 gives exactly 200. 150 concurrent requests finish at 224 s and the 17th sequential request at 11.2 s. A first synchronisation of 527 entries is 8 requests with no wait.
- The live JSON types of the public endpoints were read on 2026-12-16 (PC to API, one run each, no token): decimals for `image.sexual`, `image.violence`, `rating` and `average`, a string for `extlinks.id` in every sample, `[int, int]` for `resolution` in the sample, and nullable members for `staff.eid`, `va.note`, `cup`, `age` and `catalog`. This is why `extlinks.id` is `JsonPrimitive?` and `resolution` is `JsonElement?`.
- Ktor 3.6.2 and OkHttp 5.5.1 are the latest stable versions on Maven Central (2026-12-16), and their release-notes URLs answer 200.
- Scratch project, 2026-12-20 (outside the repository, release build with R8, Ktor 3.6.2, OkHttp 5.5.1, kotlinx.serialization 1.13.0, one endpoint, one DTO; indicative): the APK is 400,278 bytes without the plugin and 441,316 bytes with `ContentNegotiation` and `ktor-serialization-kotlinx-json`, so 41,038 bytes more (10.3 %), 139 more classes (40 in `io.ktor`, 79 in `kotlinx.serialization`). The release dex holds 0 class of `org.yaml`, `it.krzeminski` or `com.charleskorn` in both builds: R8 removes the YAML stack. Before R8 the JARs are `kaml` 198,522 bytes and `snakeyaml-engine-kmp` 444,908 bytes, both Apache-2.0 according to their POM. The F-Droid scanner was not run on these APKs. Exceptions measured on a JVM scratch project with `MockEngine` (same versions): a missing required member gives `JsonConvertException` caused by `MissingFieldException`; a body that is not JSON, an empty body, a wrong type and the JSON `null` give `JsonConvertException` caused by `JsonDecodingException`, and the message holds a part of the body for a body that is not JSON and for a wrong type; a content type that is not JSON, no content type and `204` give `NoTransformationFoundException` with no cause.
- JVM scratch project with `mockwebserver3` 5.5.1, 2026-12-20 (Ktor 3.6.2, OkHttp 5.5.1; indicative): `ContentEncoding` gives a request with `Accept-Encoding: gzip` once and decodes the body; the logged `Authorization` header is `***` at every level; the timeouts are those of the paragraph above. The read-timeout run of OkHttp alone took 1,489 ms in the first scenario, which holds the JVM warm-up, and was not repeated.
- Not verified: that a timeout error of the plugin is `Offline` on Android (all of them are `IOException` on the JVM); that `POST /ulist` accepts `"filters":[]`; that the release build, with R8, decodes a generic `VndbPage<T>` through the plugin: the scratch project of 2026-12-20 built the release APK but did not run it.

## Open points
- Whether `POST /ulist` accepts `"filters":[]`. If not, `VndbQuery.toJson()` omits `filters` for that endpoint when the filter is null: lot L2, step 8.
- How the cached values of the thirteen flags reach the binding of `VndbClientSettings` without blocking startup and without `:support:vndbclient` depending on `:data:config`: telemetry lot T5.
- Whether a remote value has an upper bound: telemetry lot T5.
