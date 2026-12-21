# Lot L3 - Local database
Purpose: build the local database of VNDBA, the cache of the VN details, and the in-memory sort and filters of My VN list, so that the synchronisation lot and the screen lots read and write the device without making a storage, ordering or filtering decision.
Status: draft, last reviewed 2026-12-21

## Identification
- Needs: L0 and L2, and the code of LA that is already merged into `v5` (`AppDispatchers`, `ErrorReporter`, `AppInfo`). Base: `v5`.
- Consumes: the version catalog and the module graph of L0, the VNDB vocabulary, the list models and the details field sets of L2, and the three LA contracts. The table is in [contracts](contracts.md#consumes).
- Exposes: the `@Database` of `:app`, the list tables with their DAO, Repository and models, the pure functions that sort and filter the list, the details cache with its Repository functions, and the corrected DTOs. The signatures are in [contracts](contracts.md#exposes).
- Risk: medium, the sort rules and the cache layout are fixed here and read by L5, L7, L8 and L9: a wrong rule would reach four lots. The golden order of the 72 states, the reactivity tests and the cache tests are the answer.

## Scope
In, in order:
1. Documents: ADR 0024, the amended rules of the data layer, the proposal of `room3-testing` (step 1).
2. `:data:vnlist`: the four entities, the two row types and the DAO; the placeholder DataSource is deleted (step 2).
3. `:data:vnlist`: the models, the sort and filter functions, the text filter (step 3).
4. `:data:vnlist`: the database source, the mappers and the local functions of the Repository; in `:support:vndbmodel`, the canonical text of a release date (step 4).
5. `:app`: the `@Database` at version 1, the builder, the Koin bindings, the schema file and the three architecture tests 18 to 20 (step 5).
6. `:data:vndetails`: the two cache tables and their DAO (step 6).
7. `:data:vndetails`: the database source, the records, the blob codec, the refresh and cached functions (step 7).
8. `:app`: the details entities in the `@Database`, still at version 1 (step 8).
9. The test of the migration mechanism with `MigrationTestHelper` (step 9).
10. The audit of the nullability of every DTO (step 10).
11. The closing of the lot (step 11).

Out:
- Synchronisation: when entries are fetched, the stop on `lastmod`, the deletion sweep and the resume after an interruption: lot L5. L3 gives it `refreshLabels`, `refreshAllEntries`, `saveEntries`, `deleteEntries`, `entryIds`, `highestLastmod` and `clearList`.
- Screens and their ViewModels, the Time To Live checks and the pull-to-refresh: lots L7, L8 and L9.
- The cache of the rankings (lot L12, in `:data:vncards`), of the statistics (lot L13, in `:data:stats`) and of the session (lot L4, in `:data:session`). Search results are not cached.
- Tables or columns for the tags of the VNs of the list: lot L15.
- FTS5 and any `search_text` column: they are not used (ADR 0024).
- Wiring the data Koin modules into `appModule`: each feature lot includes the ones it needs.

## Modules touched
| Module | Change | Edges (all checked against `ARCH-DEP-1`) |
|---|---|---|
| `:app` | `@Database` at version 1, `buildAppDatabase`, `databaseModule`, `Clock`, the schema file `1.json`, tests, the architecture tests 18 to 20 | adds `:data:vndetails` (`:app -> :data`), because its entities are listed in `@Database` (`ARCH-DEP-7`); keeps `:data:vnlist`, `:core:common`, `:core:info`, `:core:logging` |
| `:data:vnlist` | entities, rows, DAO, models, sort and filter functions, `VnListDatabaseDataSource` (the placeholder `VnListDataSource` is deleted), Repository, tests, migration test | uses `:core:common`, `:support:vndbmodel` (`api`) and `:support:vndbclient` (`implementation`), all existing |
| `:core:common` | `gzipText`, `gunzipText`, `describeSerialLayout`, `serialLayoutHash` and their tests (errata E6); the module gains `api(libs.kotlinx.serialization.json)` | none (a library of the catalog, no new project edge) |
| `:data:vndetails` | KSP for tests only, entities, DAO, `VnDetailsDatabaseDataSource`, records, `VnDetailsBlobCodec` (the format and the layouts of this module), Repository, tests | adds `:core:common` and `:core:logging` (`:data -> :core`) |
| `:support:vndbmodel` | `Released.toRaw()` and its test, and the nullability corrections of its DTOs | none |
| `:data:session`, `:data:stats`, `:data:vncards`, `:support:vndbclient` | nullability corrections of DTOs and the `DtoNullabilityTest` of each | none |
| `gradle/libs.versions.toml` | the library `room3-testing` | none |

Any other module or library: stop.

## Rules applied
- Architecture and data: `ARCH-DEP-1`, `ARCH-DEP-6`, `ARCH-DEP-7`, `ARCH-MOD-4`, `ARCH-DATA-1`, `ARCH-DATA-3`, `ARCH-DATA-4`, `ARCH-DATA-5`, `ARCH-DATA-6`, `ARCH-DATA-8`, `ARCH-DATA-10`, `ARCH-DATA-11`, `ARCH-DATA-12`, `ARCH-DATA-13`, `ARCH-STATE-18`, `ARCH-STATE-19`, `ARCH-STATE-20`. Step 1 creates ARCH-DATA-15 (no `SELECT *`), ARCH-DATA-16 (the chain of conversions) and ARCH-MOD-12 (the DataSources), which the lot then applies. Owners: [dependency rules](../../architecture/dependency-rules.md), [modules](../../architecture/modules.md), [data layer](../../architecture/data-layer.md), [state and ViewModels](../../architecture/state-and-viewmodels.md).
- Libraries and build: `DEPS-1`, `DEPS-3`, `DEPS-5`, `DEPS-6`, `BUILD-6`. Owners: [dependencies](../../architecture/dependencies.md), [build and toolchain](../../architecture/build-and-toolchain.md).
- API: `API-PIT-2`, `API-PIT-3`, `API-PIT-11`, `API-PIT-12`, `API-PIT-13`, `API-PIT-19`, `API-PIT-23`, `API-PIT-26`, `API-PIT-27`. Owners: [pitfalls](../../api/pitfalls.md), [filters and sorting](../../api/filters-and-sorting.md).
- Security and product: `SEC-2`, `SEC-6`, `PROD-5`, `PROD-7`. Owners: [security and privacy](../../architecture/security-and-privacy.md), [overview](../../product/overview.md).
- Quality: `QUAL-2`. Owner: [quality gates](../../architecture/quality-gates.md).

## Questions answered
| ID | Question | Answer (final) | Decided by |
|---|---|---|---|
| Q1 | How are the details of a VN stored? | As gzip blobs, one row per VN and per section (details, characters, releases) in `vn_details_blob`, never as normalised tables. A section is written and read whole, and no SQL query crosses VNs for the details. Step 10 audits the nullability of every field of every DTO against the official documentation, including the element types inside generics: `CharacterDto.sex` and `gender` accept `null` elements | owner, 2026-12-21 |
| Q2 | What is the ceiling of the details cache and what is evicted? | 100 VNs. The least recently accessed VN goes first. Any VN that was visited counts, whether or not it is in the user's list | owner, 2026-12-21 |
| Q3 | Where does the text filter of My VN list run? | In memory, on the list that is already loaded: `filterByText` on `title` and `alttitle`. There is no FTS5 and no `search_text` column | owner, 2026-12-21 |
| Q4 | How are the release dates ordered? | Ascending: the dated entries, a partial date after the complete dates of its period, then `TBA`, then the entries without a date. Descending: `TBA`, then the dated entries from the newest, then the entries without a date | owner, 2026-12-21 |
| Q5 | How does one sort compare `length_minutes` and the 1 to 5 category? | By band first (1 to 5, from the minutes when they are known, otherwise from the category), then by known minutes, then by id. An entry with no band is last in both directions. The band thresholds are the project constants 120, 600, 1800 and 3000 minutes | owner, 2026-12-21 |
| Q6 | How do the filters of My VN list combine? | The groups are Status (Playing, Finished, Stalled, Dropped), Wishlist (Wishlist, Blacklist), Vote (the chips 1 to 10, Any vote, No vote) and the custom labels. The groups combine with AND. Inside Vote and inside the custom labels the values combine with OR. Status and Wishlist hold one value at a time | owner, 2026-12-21 |
| Q7 | Where do the sort and the structured filters run? | In memory too: Room reads one fixed query that returns every entry with its label ids, and `applyCriteria` sorts and filters the result. There is no SQL builder and no derived key column | owner, 2026-12-21 |
| Q8 | What is the schema version of the database until the release 5.0.0? | It stays 1. Before 5.0.0: destructive recreations on schema version 1 only, with no `Migration`, no `2.json` and no `3.json`. From 5.0.0: every schema change ships a `Migration` with a test; destructive recreation in debug only. The migration mechanism of step 9 stays for the first migration | owner, 2026-12-21, review of the pull request |
| Q9 | How are the DataSources named? | `<Module><Source>DataSource`, with the source type in the name: `VnListDatabaseDataSource`, `VnDetailsDatabaseDataSource`, and the existing `VnListRemoteDataSource` and `VnDetailsRemoteDataSource`. The placeholder `VnListDataSource` is deleted. ARCH-MOD-12 records it | owner, 2026-12-21, review of the pull request |
| Q10 | Which columns does a read query select? | The columns that the use case needs, and never `SELECT *`, for performance and predictability. ARCH-DATA-15 records it | owner, 2026-12-21, review of the pull request |
| Q11 | Which source converts which format? | The RemoteDataSource converts the response to a DTO. The Repository converts the DTO to a business model. The DatabaseDataSource converts the business model to its database model and back. The Repository is the only orchestrator of the sources. For the details cache this means that the table holds the JSON text of database records, not the JSON of the API. ARCH-DATA-16 records it | owner, 2026-12-21, review of the pull request |
| Q12 | Must a DataSource be public? | No: every DataSource is `internal` (ARCH-MOD-12). The public visibility of the first draft only let `Module.verify()` see the constructor; the Koin controls resolve the class with `get()` instead | owner, 2026-12-21, review of the pull request |

### Architect decisions
The owner validates these by merging the pull request that holds this specification. Each is written as final in the other files.
| Decision | Value | Where |
|---|---|---|
| List tables | `vn`, `ulist`, `label`, `ulist_label`; the card keeps every scalar value of the field set `LIST_CARD`; the `titles` list is not stored and has no table | [contracts](contracts.md#2-entities-rows-and-dao-of-datavnlist) |
| Reading the list | one fixed `@Query` joined on `ulist` and `vn`, label ids concatenated in the query, ordered by `vn_id`; no `@RawQuery` | [contracts](contracts.md#2-entities-rows-and-dao-of-datavnlist), `L3-I8` |
| Keys | `normaliseKey`, `releasedSortKey`, `lengthBand` and the status key are computed when the card is built, never stored | [behaviour](behaviour.md#specification) |
| String order | the UTF-16 code units of the normalised key (`String.compareTo`); no `Collator`, so the order does not depend on the device locale | [behaviour](behaviour.md#specification), `L3-I1` |
| Order rules | the ties go to the id ascending; a null key is last in both directions | [behaviour](behaviour.md#specification), `L3-I2` |
| Time columns | `added`, `lastmod`, `voted` and `fetched_at` in epoch seconds; `last_accessed_at` in epoch milliseconds | [contracts](contracts.md#exposes) |
| Deletes | explicit and transactional, in chunks of 500 ids, with no foreign key | [contracts](contracts.md#2-entities-rows-and-dao-of-datavnlist), `L3-I9` |
| Label counts | the number of `ulist_label` rows of the label; `UlistLabel.count` is ignored | `L3-I11` |
| Dispatchers | the Room queries run on `AppDispatchers.io` through `setQueryCoroutineContext`, and each Repository function also switches to it | [contracts](contracts.md#1-the-database-in-app), `L3-I18` |
| DataSource visibility and names | every DataSource is `internal` and named `<Module><Source>DataSource`; the Koin controls resolve with `get()` | [contracts](contracts.md#4-datasource-repository-and-koin-module-of-datavnlist), `L3-I23` |
| Database models of the details | 27 `internal` record classes in `:data:vndetails`, one per model class, converted by `toRecord` and `toModel`; `Released` goes through `Released.toRaw()` of `:support:vndbmodel`, shared with `:data:vnlist` | [contracts](contracts.md#6-datasource-codec-models-and-repository-of-datavndetails), `L3-I13` |
| Blob layout | gzip of the compact UTF-8 JSON text of the records, `format` 1, `layout_hash` of 16 hexadecimal characters computed from the serial descriptor of the records, a table that keeps its rowid | [contracts](contracts.md#6-datasource-codec-models-and-repository-of-datavndetails), `L3-I13` |
| Read queries | no `SELECT *`; every read lists its columns | [contracts](contracts.md#2-entities-rows-and-dao-of-datavnlist), `L3-I22` |
| Separation of the formats | no `*DatabaseDataSource` imports a DTO and no `*RemoteDataSource` imports an entity, a row or a record | [contracts](contracts.md#6-datasource-codec-models-and-repository-of-datavndetails), `L3-I24` |
| Corrupt blob | a miss, the row deleted, one report through `ErrorReporter` | [behaviour](behaviour.md#specification), `L3-I16` |
| Cache API | `cached*` reads, `refresh*` fetches and stores; the Time To Live stays with the lot that shows the data | [contracts](contracts.md#6-datasource-codec-models-and-repository-of-datavndetails) |
| Bookkeeping | `fetched_at` and `last_accessed_at` are cache bookkeeping and not data of the account; `ARCH-DATA-1` says so after step 1 | [steps](steps.md#steps) |
| Schema version | 1 until the release 5.0.0, `1.json` regenerated by the build; an existing debug database whose layout differs is cleared with `adb -s emulator-5554 shell pm clear org.vndba.app` (Room throws at the open, see [references](references.md#hypotheses)) | [contracts](contracts.md#1-the-database-in-app), `L3-I19` |
| Migration test | `MigrationTestHelper` runs in `:data:vnlist` on a test database, because it does not run in a JVM test of `:app` (measured, see [references](references.md#prototypes-and-measurements)) | [steps](steps.md#steps), `L3-I20` |
| Test library | `room3-testing`, the version of `room3`, test scope, validated by merging this specification (`DEPS-5`) | [steps](steps.md#steps) |
| Clock | `java.time.Clock`, bound to `Clock.systemUTC()` in `appStateModule` | [contracts](contracts.md#1-the-database-in-app) |
| Nullability rule | a property is as nullable as the official documentation says; when the documentation is silent, the property is nullable with a default of `null` | [steps](steps.md#steps), `L3-I21` |
| Measurements | replayed by hand on the emulator when the measured code changes, never asserted in a test (`TEST-11`) | [tests](tests.md#measurements) |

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
- A SQL or entity error surfaces only when `:app` is compiled, because the annotation processing of `:data` generates nothing in the main source set: steps 5 and 8 build `:app`, and the fix goes in the DAO or the entity, never in the test.
- The length band thresholds are project constants and the documents of VNDB give no hour ranges: the line "Confirm at implementation" below fixes the rule.
- The figures of the prototypes were taken on a JVM and not on an emulator: the emulator replay is Deferred below, and no test asserts on elapsed time (errata E3).
- A details blob cannot be queried across VNs: a feature that needs a cross-VN query on the details (the recommendations of lot L15) stores its own data and changes nothing in L3.
- A change of a record layout turns every old row into a miss, because the layout hash changes: nothing is reported and the next refresh replaces the row. A change of the stored text that keeps the layout (another encoding or compression) raises `DETAILS_BLOB_FORMAT` in the same pull request.
- A debug database of version 1 whose layout differs from the entities makes Room throw `IllegalStateException` at the first open, because the version did not change: clear the application data of the emulator with `adb -s emulator-5554 shell pm clear org.vndba.app`, never on the physical phone.
- The measurement M5 of the prototype was taken on the raw JSON of the API, and the stored text is the JSON of the records: the replay of M5 goes through `VnDetailsDatabaseDataSource`, and a p95 above the alert level is a stop condition.
- `MigrationMechanismTest` proves the tooling, not the migrations of the real `AppDatabase`: the first schema change after 5.0.0 adds a test on the real database, see the open points.

## Stop conditions
Stop and ask the owner if: a step needs a library other than `room3-testing`; the schema of `AppDatabase` has to gain or lose a table or a column that this specification does not list; a replayed measurement exceeds its alert level; the official documentation of the API contradicts a nullability that this specification states; `MigrationTestHelper` cannot run in `:data:vnlist`; a rule of `AGENTS.md` blocks a step; a physical phone is the only device attached for the check of the acceptance criterion 10.

## Open points
- Deferred to L7: the default sort of My VN list and which of the two title sorts a screen uses (the preference "Titles language"). Until then: `VnListCriteria()` sorts by id ascending, and both title sorts exist.
- Deferred to L7: the precedence of the status sort when an entry has more than one of the labels 1 to 4. Until then: the status key is the lowest label id among 1 to 4, and an entry with none of them is last in both directions.
- Deferred to L7: the mapping of the vote chips 1 to 10 to ranges of the raw vote, and the scope of the text search (notes, titles other than `title` and `alttitle`). Until then: the criteria carry explicit `VoteSelection.Range` values, and `filterByText` reads `title` and `alttitle` only.
- Deferred to L7: the count shown for the virtual labels 0 and 7. Until then: the count of a label is the number of `ulist_label` rows that carry its id, whatever the id.
- Deferred to L4: whether logout also clears the details cache. Until then: logout calls `clearList()` only, and `clearDetailsCache()` exists.
- Deferred to L7: the replay of the measurements M1 to M4 on the emulator, API 26 and API 36, pinned with `-s emulator-5554`. Until then: no check guards the time of these functions, and the figures of the prototypes are the reference.
- Deferred to L8: the replay of the measurement M5 on the emulator. Until then: no check guards the time of this function, and the figure of the prototype is the reference.
- Deferred to L15: where the tags of the VNs of the list are stored. Until then: no table or column of L3 holds them.
- Deferred to L16: a migration test on the real `AppDatabase`, at the first schema change after 5.0.0. Until then: the mechanism is tested on the test database of `:data:vnlist`.
- Confirm at implementation: whether the documents of VNDB give hour ranges for the length categories 1 to 5 (the API documentation and the help pages of VNDB). Rule: if they give ranges, the four constants `LENGTH_BAND_*_MINUTES` take their bounds and the owner is told in the pull request; if they give none, the constants stay. Fallback: 120, 600, 1800 and 3000 minutes.
- Confirm at implementation: the form of the list argument of `MigrationTestHelper.runMigrationsAndValidate` in `room3-testing` 3.0.3. Rule: pass the manual `Migration` in the form that compiles, a list or a vararg. Fallback: only the `AutoMigration` case is tested, and the manual case is written in [errata](errata.md) as Deferred to L16.
