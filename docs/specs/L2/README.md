# Lot L2 - VNDB API client
Purpose: build the one HTTP client of VNDBA, its rate limiting and error mapping, the typed VNDB requests and the DTOs of every endpoint that 5.0.0 reads, so that later lots call the API without making an HTTP, JSON or rate-limit decision.
Status: draft, last reviewed 2026-12-16

## Identification
- Needs: L0, and the code of LA that is already merged into `v5` (`ErrorReporter`, `AppInfo`). Base: `v5`.
- Consumes: one line per source. The table is in [contracts](contracts.md#consumes): the convention plugins and the module graph task of L0, `ErrorReporter`, `AppInfo` and `AppDispatchers` of LA, and [ADR 0016](../../decisions/0016-one-okhttpclient-per-library.md).
- Exposes: a generic network module, a VNDB vocabulary module, a VNDB protocol module and five `:data` modules with a Repository and a remote DataSource each. The signatures are in [contracts](contracts.md#exposes).
- Risk: medium, the first contact between the typed code and the live API: every DTO and field set is decoded from recorded responses, and one real difference (a type, a null) is a `Malformed` error in a later lot. The contract tests and the `edge-*` fixtures are the answer.

## Scope
In, in order:
1. Documents: ADR 0022, the amended rules (among them `ARCH-DEP-10`) and the thirteen remote-config flags of the client settings (step 1).
2. The catalog entries of Ktor, OkHttp and `mockwebserver3`, the `contractTest` task and the exposure exception of the module graph rules (step 2).
3. `:core:network`: OkHttp factory, token bucket, retry policy, error types, HTTP caller, `NetworkJson` (step 3).
4. `AppInfo.versionName`, for the `User-Agent` (step 4).
5. `:support:vndbmodel`: `VnId`, `Released`, `DisplayTitles`, `ReleasedFilterValue`, `Page`, the shared image and title models, and the image and title DTOs (step 5).
6. `:support:vndbclient`: `VndbApi` with its reified members, `VndbClientSettings`, queries, typed filters and sorts, pagination, authentication, reporting and the Koin module (step 6).
7. `:data:session`, `:data:stats`, `:data:vncards`, `:data:vndetails` and the remote part of `:data:vnlist`: field sets, internal DTOs, remote DataSources, business models, mappers, Repositories that return models, and fixtures (step 7).
8. The wiring in `:app`, three Konsist guards, the R8 check, the contract tests and the measurements (step 8).

Out:
- Any Room table, cache, synchronisation or screen: L3, L5 and the feature lots.
- The `/user` play-time statistics request: lot L13.
- `PATCH` and `DELETE` on `/ulist`: lot L10. L2 sends no write request.
- The Coil client and the PostHog client: they call the same `createOkHttpClient` in their own lots (ADR 0016).
- Reading the thirteen remote flags of the client settings: telemetry lot T5. L2 only records them in the documents; the settings are `VndbClientSettings` with the defaults of the table [Parameters](behaviour.md#parameters).
- The `producer`, `staff`, `tag` and `trait` endpoints and the filters of `developer`, `staff`, `release`, `character`, `has_anime` and `anime_id`: no consumer in 5.0.0.

## Modules touched
| Module | Change | Edges (all checked against `ARCH-DEP-1`) |
|---|---|---|
| `:core:network` (new) | generic HTTP client | none to a project module |
| `:core:info` | `AppInfo.versionName` | none |
| `:support:vndbmodel` (new) | VNDB vocabulary and shared models | none to a project module |
| `:support:vndbclient` (new) | VNDB protocol and Koin module | `:core:network`, `:core:logging`, `:core:info`, `:support:vndbmodel` (`:support -> :core`, `:support -> :support`) |
| `:data:session` (new) | `/authinfo` | `:support:vndbclient` (`implementation`), `:support:vndbmodel` (`api`) (`:data -> :support`) |
| `:data:stats` (new) | `/stats` | the same |
| `:data:vncards` (new) | Search and ranking cards | the same |
| `:data:vndetails` (new) | VN details, characters, releases | the same |
| `:data:vnlist` | remote DataSource of `/ulist` and `/ulist_labels` | adds the same two edges to its existing `:core:common` |
| `:app` | single report, `HttpLogSink` binding, three guards, R8 rules | adds `:core:network` (`:app -> :core`, for `HttpLogSink`). It declares no dependency on `:data:session`, `:data:stats`, `:data:vncards`, `:data:vndetails` and includes none of the five data modules: the feature lots bring them (errata E14). It declares no dependency on a `:support` module; it reaches `:support:vndbmodel` only through the `api` of the data modules (`ARCH-DEP-10` as amended in step 1) |
| `build-logic` | `contractTest` task; `ModuleGraphRules` accepts an exposed edge to `:support:vndbmodel` | none |

Any other module or library: stop.

## Rules applied
- Architecture and dependencies: `ARCH-DEP-1`, `ARCH-DEP-2`, `ARCH-DEP-3`, `ARCH-DEP-5`, `ARCH-DEP-10`, `ARCH-MOD-4`, `ARCH-MOD-6`, `ARCH-MOD-9`, `ARCH-MOD-10`, `ARCH-STATE-18`, `ARCH-STATE-19`, `ARCH-STATE-20`. Owners: [dependency rules](../../architecture/dependency-rules.md), [modules](../../architecture/modules.md), [state and ViewModels](../../architecture/state-and-viewmodels.md).
- Libraries and build: `DEPS-1`, `DEPS-3`, `DEPS-6`, `DEPS-10`, `BUILD-6`. Owners: [dependencies](../../architecture/dependencies.md), [build and toolchain](../../architecture/build-and-toolchain.md).
- API: `API-OVR-1`, `API-OVR-2`, `API-OVR-3`, `API-OVR-8`, `API-CLI-2`, `API-CLI-3`, `API-CLI-4`, `API-CLI-6`, `API-CLI-7`, `API-CLI-8`, `API-CLI-9`, `API-CLI-12`, `API-CLI-13`, `API-FLD-1`, `API-FLD-2`, `API-FLD-3`, `API-FLD-7`, `API-FLT-1`, `API-FLT-2`, `API-FLT-4`, `API-RNK-1`, `API-RNK-2`, `API-RNK-3`, `API-TEST-1`, `API-TEST-2`, `API-TEST-3`, `API-TEST-4`, `API-TEST-6`, `API-TEST-7`, and the pitfalls `API-PIT-2`, `API-PIT-3`, `API-PIT-5`, `API-PIT-9`, `API-PIT-17`, `API-PIT-20`, `API-PIT-22`. Owners: [API overview](../../api/overview.md), [client rules](../../api/client-rules.md), [field sets](../../api/field-sets.md), [filters and sorting](../../api/filters-and-sorting.md), [rankings and stats](../../api/rankings-and-stats.md), [pitfalls](../../api/pitfalls.md), [fixtures and tests](../../api/fixtures-and-tests.md).
- Security and product: `SEC-2`, `SEC-3`, `PROD-7`. Owners: [security and privacy](../../architecture/security-and-privacy.md), [overview](../../product/overview.md).
- Quality: `QUAL-1`, `QUAL-2`, `QUAL-7`, `TEST-2`, `TEST-4`, `TEST-5`, `TEST-8`, `TEST-9`, `TEST-10`. Owners: [quality gates](../../architecture/quality-gates.md), [testing](../../process/testing.md).

## Questions answered
| ID | Question | Answer (final) | Decided by |
|---|---|---|---|
| Q1 | Which modules hold the VNDB client (`ARCH-MOD-6`)? | `:core:network` is generic. `:support:vndbclient` holds the protocol and the Koin module. `:support:vndbmodel` holds `VnId`, `Released`, `DisplayTitles` and the image and title DTOs. Each consumer has its own `:data` module with its field sets, DTOs and remote DataSource: `:data:session`, `:data:stats`, `:data:vncards` (Search and rankings), `:data:vndetails`, and the existing `:data:vnlist`. The existing `VnListRepository` is not changed; `VnListRemoteDataSource` is used by L5 directly. | owner, 2026-12-16 |
| Q2 | What are the capacity and the refill of the token bucket (`API-CLI-2`)? | Capacity 10, one token per 1,600 ms: at most 197 requests in any window of 300 s, under the limit of 200. | owner, 2026-12-16 |
| Q3 | Is the capacity configurable? | In L2 it is the default of `VndbClientSettings.bucketCapacity`, 10, with no remote reading. The documents record it as the remote flag `vndb_bucket_capacity`, read in telemetry lot T5 when the remote configuration exists. | owner, 2026-12-16 |
| Q4 | Does L2 introduce business models and does each Repository map its DTOs to them? | Yes, for every data module including `/ulist`. A model is a plain data class with no Room or serialization annotation. A Repository takes models from its DataSource and returns models only. | owner, 2026-12-16 |
| Q5 | Which parameters become remote configuration? | Every row of the table [Parameters](behaviour.md#parameters) down to `maxErrorBodyChars`, in the telemetry lots (T5). There is no upper limit on a value. `baseUrl` and the `User-Agent` stay constants. | owner, 2026-12-16 |
| Q6 | How do features name `VnId`, `Page` and the other shared types of `:support:vndbmodel` without breaking `ARCH-DEP-10`? | `:app`, `:feature` and `:domain` may reach `:support:vndbmodel`, and only it, through the `api` of a `:data` module. No declared edge to a `:support` module is allowed, and `:support:vndbclient` stays hidden behind `implementation`. | owner, 2026-12-16 |

### Architect decisions
The owner validates these by merging the pull request that holds this specification. Each is written as final in the other files.
| Decision | Value | Where |
|---|---|---|
| Compression | the Ktor `ContentEncoding` plugin is the only gzip layer; `ContentNegotiation`, `ContentEncoding` and `HttpTimeout` are always installed by the VNDB client, `Logging` in debug builds only (errata E1, E2) | [contracts](contracts.md#1-generic-http-client-corenetwork), `L2-I3` |
| JSON settings | `ignoreUnknownKeys`, `explicitNulls = false`, `coerceInputValues`, `encodeDefaults = false` | [contracts](contracts.md#1-generic-http-client-corenetwork) |
| Timeouts | connect, read, write 10 s; call 15 s | [behaviour](behaviour.md#parameters) |
| `User-Agent` | `VNDBA/<versionName>` and nothing else | [contracts](contracts.md#4-vndb-protocol-supportvndbclient) |
| Retry | 3 retries on `429` only, backoff 2 s, 4 s, 8 s, `Retry-After` in whole seconds honoured up to 30 s | [behaviour](behaviour.md#retry-on-429) |
| Errors | six types; `Malformed` carries no body; `Unknown` keeps 200 characters; cancellation is never wrapped | [contracts](contracts.md#1-generic-http-client-corenetwork), `L2-I4`, `L2-I12` |
| Reporting | an expected failure is never reported, an unexpected one (`Malformed`, `Unknown`) once, on every path: the marker `ExpectedFailure` and `AppErrorReporter` (pull request 5) | [behaviour](behaviour.md#reporting), `L2-I14`, `L2-I17` to `L2-I19`, [ADR 0023](../../decisions/0023-expected-failures-are-never-reported-unexpected-ones-once.md) |
| Token bucket algorithm | credit and debt under `synchronized`, no mutex held while waiting, cancelled waiters give their slot back | [behaviour](behaviour.md#token-bucket) |
| Query rules | a query cannot be built with a result count or page below 1, a filter not accepted by its endpoint, or a `searchrank` sort without a search filter; the upper limits are settings checked by `VndbApi` | [contracts](contracts.md#4-vndb-protocol-supportvndbclient), `L2-I6` |
| Settings | `VndbClientSettings` holds the thirteen values of the table Parameters, with minimums and no upper bound; `vndbClientModule` binds the defaults until T5 | [contracts](contracts.md#4-vndb-protocol-supportvndbclient), [behaviour](behaviour.md#parameters) |
| Reified generics | `VndbApi` has `query<T>`, `pages<T>`, `get<T>` and `decode<T>` beside the forms that take a serializer | [contracts](contracts.md#4-vndb-protocol-supportvndbclient) |
| Models and mapping | models in `<module>.model`, DTOs `internal` in `<module>.remote`, ten mapping rules, no transformation beyond them | [contracts](contracts.md#56-models-mapping-and-repositories), `L2-I16` |
| `/ulist` Repository | the placeholder `VnListRepository` is replaced by the remote one (same name); the Room placeholder classes stay for L3 | [contracts](contracts.md#53-datavnlist-existing-module-remote-part-added) |
| Module visibility | data modules: `api` on `:support:vndbmodel` and on coroutines, `implementation` on `:support:vndbclient`, serialization and Koin | [contracts](contracts.md#5-data-modules) |
| Filters | only the filters that 5.0.0 uses; no negation helper | [contracts](contracts.md#4-vndb-protocol-supportvndbclient) |
| Pagination | `more` is the only stop signal; at most 500 pages | [behaviour](behaviour.md#pagination), `L2-I11` |
| Field sets | one constant per set in the `:data` module that makes the query; none is shared | [contracts](contracts.md#field-sets) |
| Decimal and mixed types | `Double?` for ratings and image scores; `JsonPrimitive?` for `extlinks.id`; `JsonElement?` for `resolution` | [contracts](contracts.md#5-data-modules) |
| Koin | `vndbClientModule` is included by each data module; `:app` includes none of the data modules, each feature lot includes the ones it needs (errata E14) | [contracts](contracts.md#4-vndb-protocol-supportvndbclient), [steps](steps.md) |
| Contract tests | the task `contractTest`, never part of `check`, skipped without `VNDB_TOKEN` | [contracts](contracts.md#6-contract-test-task-build-logic), `L2-I13` |
| Fixtures | `real-*` recorded from the public API, `edge-*` and invented files written by hand, in the module that owns them | [behaviour](behaviour.md#fixtures) |

## Reading order
| Order | File | Read when |
|---|---|---|
| 1 | [README.md](README.md) | always |
| 2 | [contracts.md](contracts.md) | always |
| 3 | [behaviour.md](behaviour.md) | always |
| 4 | [steps.md](steps.md) | always |
| 5 | [tests.md](tests.md) | always |
| 6 | [references.md](references.md) | only when a step or a criterion cites it |
| 7 | [errata.md](errata.md) | before correcting a document, and at the end of the lot |

## Known risks
- A recorded fixture can differ from the live API on a type that the samples did not show: the contract tests fail. The reaction is to record the new response, add an `edge-*` case, fix the DTO and write the change in [errata](errata.md).
- `/ulist` may reject `"filters":[]`: `VnListContractTest` fails with a `400`. The reaction is the second `Confirm at implementation` point below.
- The VNDB limit of one second of execution time per minute can answer `429` to a heavy query before the 200-request limit is reached: `HttpCaller` retries it like any `429`, and the lot that sends the heavy query decides whether to split it.
- A remote capacity above 13 can exceed 200 requests in 300 s, because a window holds at most the capacity plus 187 refills. There is no upper bound (Q5), so the API answers `429` and `HttpCaller` retries it. The telemetry lots decide whether to add a bound.
- A `:data` module that declares `:support:vndbmodel` with `implementation` instead of `api` hides the vocabulary from the features: the feature lots then fail to compile and must not add a declared edge (stop condition below).
- R8 can remove a class that a serializer needs: the contract tests do not run on the release build, so step 8 runs one decoding on the emulator with the release build before the pull request is opened. With no data module included in `:app` (errata E14) the client is unreachable from the app and R8 removes it: the check is meaningful again in the first lot that includes a data module.

## Stop conditions
Stop and ask the owner if:
- an edge of the module graph is rejected by `checkModuleGraph`, in particular a declared edge to a `:support` module from `:app`, `:feature` or `:domain`;
- a library other than those of step 2 is needed, or a version cannot be resolved;
- a rule ID has to be created, or a rule has to change in a way that [steps](steps.md) step 1 does not list;
- R8 asks for a `-keep` rule, a package wildcard `-dontwarn`, or a rule on a DTO;
- `verify()` names a DTO, a Repository or a project type as a missing extra type;
- a recorded fixture contains a value that came from an authenticated call, or a token;
- a contract test would send a write request, or more than 20 requests in one class;
- two documents of the repository disagree on a value that this specification writes (write the question, do not choose).

## Open points
- Deferred to T5: how the cached values of the thirteen flags (`vndb_bucket_capacity` and the twelve others of the table [Parameters](behaviour.md#parameters)) reach the binding of `VndbClientSettings` without blocking startup and without `:support:vndbclient` depending on `:data:config`. Until then: `vndbClientModule` binds `VndbClientSettings()` with the defaults and nothing reads a remote value.
- Deferred to T5: whether a remote value has an upper bound. Until then: none, and a capacity above 13 can exceed the limit of the API (see the known risks).
- Deferred to L8: whether `VN_SUMMARY` keeps the deprecated `popularity`. Until then: `VN_SUMMARY` does not select it and `VnSummaryDto` has no member for it.
- Deferred to L9: which fields the Characters, Releases and Staff tabs show. Until then: `CHARACTER_DETAILS`, `RELEASE_DETAILS` and `VN_STAFF` select the full documented sets.
- Deferred to L12: whether `newlyReleased` receives a date computed by the client or the value `"today"`. Until then: `VnCardsRemoteDataSource.newlyReleased` takes a `ReleasedFilterValue` and L2 computes no date.
- Deferred to L4: which module includes `sessionDataModule`. Until then: no module includes it (errata E14).
- Deferred to L5: which module includes `vnListDataModule` for the remote part. Until then: no module includes it (errata E14).
- Deferred to L8: which module includes `vnDetailsDataModule`. Until then: no module includes it (errata E14).
- Deferred to L11: which module includes `vnCardsDataModule`. Until then: no module includes it (errata E14).
- Deferred to L13: which module includes `statsDataModule`, and the `/user` play-time request. Until then: no module includes it (errata E14) and no function reads `/user`.
- Confirm at implementation: whether `POST /ulist` accepts `"filters":[]` (read the status of `VnListContractTest.firstPageOfEntriesStillDecodes`). Rule: status 200 keeps the design. Fallback: `VndbQuery.toJson()` omits `filters` when the filter is null and the endpoint is `/ulist`, and the change is written in errata.
- Confirm at implementation: the name of the member of the Ktor OkHttp engine configuration that takes an existing `OkHttpClient` (read the 3.6.2 sources). Rule: use the member that the sources name. Fallback: `preconfigured`.
- Confirm at implementation: the versions of Ktor and OkHttp on the day of pull request 2 (`DEPS-6`). Rule: the latest stable version on Maven Central whose release-notes URL answers 200. Fallback: Ktor 3.6.2 and OkHttp 5.5.1.
- Confirm at implementation: the `Missing class` warnings of R8 on `assembleRelease`. Rule: one `-dontwarn` per reported class, commented, never a wildcard. Fallback: stop and ask.
- Confirm at implementation: whether `module { single<VnListRepository> { error("never built") } }` fails `verify()` in `AppModuleTest.negativeControlAModuleWithoutItsIncludesFailsToVerify`. Rule: if it fails, keep the control. Fallback: delete that control, keep the resolve control, and write it in errata.
- Confirm at implementation: the extra types that `Module.verify()` reports for the new modules. Rule: add exactly the reported generic types (for example `HttpCaller`, `Json`, `Duration`, `TimeSource`). Fallback: stop and ask when the report names a DTO or a Repository. Result: `:app` includes no data module (errata E14), so `appModule.verify()` needs no extra type in L2; on the earlier commit that included them it reported `HttpCaller` only. The first lot that includes a data module adds it.
