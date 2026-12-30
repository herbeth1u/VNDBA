# ADR 0024: The list is sorted and filtered in memory, and the details are cached as gzip blobs of database records

Purpose: record how My VN list is read, sorted and filtered, how the details of a VN are cached, and the rules of the data layer that lot L3 fixes.
Status: Accepted. Amends [0004](0004-room-3-with-the-bundled-sqlite-driver.md). Amended by [0033](0033-my-vn-list-selection-panel-and-covers.md). Amended by [0036](0036-details-page-gallery-and-shared-components.md)
Date: 2026-12-21

## Context
- The repository documents written before lot L3 said that the list is sorted and filtered in SQL, by one SQL builder over `@RawQuery(observedEntities = ...)`, with derived key columns and, "strongly recommended", FTS5 for the text filter (`ARCH-DATA-8`, `ARCH-DATA-11`, [0004](0004-room-3-with-the-bundled-sqlite-driver.md), [0011](0011-offline-first-one-way-sync.md)). They carried the status Recommended and an open hypothesis: blobs against normalised tables for the details, and the ceiling of the cache.
- Lot L3 measured the alternatives on a JVM (2026-12-21, figures in the [references of lot L3](../specs/L3/references.md#prototypes-and-measurements)). The list is loaded whole anyway: 3,000 entries of 13 values.
- The VNs of the user's list are not a separate population from the VNs that the user visits: a VN can be in both.
- `ARCH-DATA-1` forbids a column or a table that the VNDB account does not hold.
- The merged lot L2 declares `CharacterDto.sex` and `gender` as `List<String>`, and the API returns `"gender":["m",null]` for characters of `v487`: the decode fails.
- Room 3.0.3 throws at the open of a database whose file holds the declared version and another layout, and `MigrationTestHelper` of `room3-testing` 3.0.3 does not run in a JVM test of `:app` (both read or measured in lot L3).

## Decision
Status: Decided by the project owner on 2026-12-21 (questions Q1 to Q12 of lot L3).

**The details cache.**
- The details, the characters and the releases of a VN are stored as gzip blobs, one row per VN and per section, in `vn_details_blob`, never as normalised tables. A section is written and read whole.
- The blob holds the compact UTF-8 JSON text of database records, not the JSON of the API (`ARCH-DATA-16`). The records are `internal` classes of `:data:vndetails`, converted from and to the models by the DatabaseDataSource.
- A row has a `format` (the layout of the stored bytes) and a `layout_hash` (a hash of the serial descriptor of the records). A row whose format or hash differs from the current one is a miss and is replaced by the next refresh. A corrupt row is a miss, is deleted and is reported once.
- The ceiling is 100 VNs. The least recently accessed VN is evicted first. Any VN that was visited counts, whether or not it is in the user's list. This amends "only VNs not in the list" of the table of `:data` modules in [data layer](../architecture/data-layer.md).
- `fetched_at` and `last_accessed_at` are cache bookkeeping, not data of the account, and are allowed by `ARCH-DATA-1`.
- The Repository exposes `cached*` (read) and `refresh*` (fetch and store). The Time To Live stays with the lot that shows the data. Replaced by `observe*` and by `refresh*` with a maximal age ([ADR 0036](0036-details-page-gallery-and-shared-components.md)).

**The list.**
- Room reads the list with one fixed `@Query` that returns every entry with its label ids. There is no `@RawQuery`, no SQL builder and no derived key column (`ARCH-DATA-8`).
- The sort and every structured filter are pure Kotlin functions on the loaded list. The text filter is `filterByText` on `title` and `alttitle`, in memory. FTS5 is not used and there is no `search_text` column (`ARCH-DATA-11`).
- The order of strings is the order of the UTF-16 code units of a normalised key (`String.compareTo`), with no `Collator`, so that it does not depend on the locale of the device.
- Nine sort orders, ascending and descending, ties by id ascending, a null key last in both directions.
- Release dates: ascending, the dated entries, a partial date after the complete dates of its period, then `TBA`, then the entries without a date. Descending: `TBA`, then the dated entries from the newest, then the entries without a date. `released` is stored as its canonical text (`ARCH-DATA-13`).
- Length: by band first (1 to 5, from the minutes when known, otherwise from the category), then by known minutes, then by id. An entry with no band is last. The band thresholds are project constants (120, 600, 1800 and 3000 minutes), because the documents of VNDB give no hour ranges.
- Filters: the groups Status, Wishlist, Vote and custom labels combine with AND. Inside Vote and inside the custom labels the values combine with OR. Status and Wishlist hold one value at a time.

**The schema version.** It stays 1 until the release 5.0.0. Before 5.0.0 the schema changes by destructive recreation on version 1 only, with no `Migration`, no `2.json` and no `3.json`; the developer clears the application data of the emulator when the layout changes. From 5.0.0 every schema change ships a `Migration` with a test, and a destructive recreation is allowed in debug only (`ARCH-DATA-10`). A migration is tested on the real database, never on a test database made for the test (amended on 2026-12-21, review of the pull request 178).

**The structure of the data modules.**
- A read query lists its columns and never uses `SELECT *` (`ARCH-DATA-15`).
- Each source converts its own format and nothing else: the RemoteDataSource gives a DTO, the Repository converts the DTO to a model, the DatabaseDataSource converts the model to its database model and back, and the Repository is the only orchestrator (`ARCH-DATA-16`).
- A DataSource is `internal` and is named `<Module><Source>DataSource` (`ARCH-MOD-12`). The placeholder `VnListDataSource` is replaced by `VnListDatabaseDataSource`.
- Three architecture tests make these rules checkable (tests 18 to 20 of [dependency rules](../architecture/dependency-rules.md#architecture-tests-to-write-at-lot-l0)).

**The test library.** `room3-testing` (`MigrationTestHelper`) is allowed, in test scope, to test the migrations of the real database after 5.0.0 (`DEPS-5`). It is not in the catalog now: the first lot that ships a `Migration` adds it, at the version of `room3`. The pull request 4 of lot L3 added it with a test database and removed both on the review of the owner (2026-12-21): Room has its own tests of its migration mechanism, so a test database proves nothing about the application.

**The nullability of the DTOs.** A property is as nullable as the official documentation says, including the type of the elements inside a generic. When the documentation is silent, the property is nullable with a default of `null`. Lot L3 audits every DTO against this rule, and `CharacterDto.sex` and `gender` become `List<String?>`.

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| Normalised tables for the details | 1,931 to 3,146 rows per VN for 15 reduced tables, a database file five times larger, a read only 1.7 ms faster at the median on `v487`, and a tested migration for every change of a field set. Cross-VN queries are not a requirement of L3 |
| A text blob without compression | 393,216 bytes against 69,632 bytes on `v487`, for 1.8 ms saved on a read |
| One blob per VN | The three sections are fetched by three requests at three times: a refresh of one would rewrite the other two |
| The raw JSON of the API in the blobs | The DatabaseDataSource would use a format that belongs to the RemoteDataSource, and a change of a field set would change what the database holds |
| A ceiling of 50 or 200 VNs, or a ceiling that never evicts the VNs of the list | The owner chose 100. Exempting the list needs the membership of the list inside `:data:vndetails`, which is a composition of two Repositories in memory (`ARCH-DEP-6`), and the cache would grow with the list |
| A `search_text` column filtered with `LIKE` | The list is loaded whole for the sort and the memory filter is fast; a change of the search scope by lot L7 would need a migration |
| FTS5 with `unicode61` | It matches the beginning of a word only: the query `ome` finds none of the 102 entries that contain it |
| FTS5 with `trigram` | Three characters or more, a database file of 909,312 bytes against 258,048 bytes for `LIKE`, and a second code path for short queries |
| A SQL builder with derived key columns, a title table and `@RawQuery(observedEntities)` | It was the design of the documents before this lot. It needs an equivalence test between SQL and a reference, and a test against a stale `Flow` when `observedEntities` is incomplete. The memory sort costs a p95 of at most 1.154 ms |
| `java.text.Collator` for titles | The order would depend on the locale of the device, and the golden orders could not be fixed in a test |
| Representative minutes for an entry that has only a length category, or minutes only | The first orders two VNs of the same category by whether their minutes are known; the second puts every entry without minutes last, even when its category is known |
| One schema version per pull request, with a destructive fallback in debug builds | The owner chose version 1 until 5.0.0 |
| Deleting the database file in code when the identity differs at the same version | A code path that deletes the user's database is a release risk. The developer clears the application data of the emulator |
| Public DataSource classes, so that `Module.verify()` sees their constructor | The Koin controls resolve the class with `get()`, and `verify()` of the whole graph stays in `AppModuleTest` |
| A DataSource named after its module only | The name must carry the type of the source |
| `MigrationTestHelper` in a JVM test of `:app` | It does not run there (measured) |
| A test database and tests of the migration mechanism in `:data:vnlist`, before the first real migration | Owner, review of the pull request 178: it tests Room, not the application, and it costs a dependency, a `room.schemaLocation` argument and three schema files |
| Foreign keys with `ON DELETE CASCADE` | The deletes are explicit and transactional in chunks of 500 ids, and a cascade would hide a missing delete from the tests |

## Consequences
- The list is read once per change of the database, never once per keystroke or per change of sort or filter. The cost is a list held in memory (3,000 cards in the measurements).
- No SQL query can cross VNs for the details. A feature that needs one (the recommendations of lot L15) stores its own data.
- A change of a record layout turns every old row into a miss: nothing is reported, and the next refresh replaces the row. A change of the stored text that keeps the layout raises `DETAILS_BLOB_FORMAT` in the same pull request.
- A debug database of version 1 whose layout differs from the entities makes Room throw at the open: the developer runs `adb -s emulator-5554 shell pm clear org.vndba.app`, never on the physical phone.
- A SQL or entity error surfaces only when `:app` is compiled, because the annotation processing of `:data` generates nothing in the main source set.
- The sentence "sorts and filters are 100 % local, in SQL, with eight sorts" of [0011](0011-offline-first-one-way-sync.md) is superseded by this record: they are local, in memory, with nine sort orders.
- The audit of the nullability changes the DTOs and the models that follow them in lot L3.
- Documents changed with this record: [data layer](../architecture/data-layer.md), [modules](../architecture/modules.md), [dependency rules](../architecture/dependency-rules.md), [dependencies](../architecture/dependencies.md), [filters and sorting](../api/filters-and-sorting.md), [pitfalls](../api/pitfalls.md), [navigation and screens](../product/navigation-and-screens.md), [scope](../product/scope.md), [lots](../process/lots.md), [roadmap](../roadmap.md).

## Evidence summary
Every figure was taken on a JVM on the development PC (bundled SQLite 3.50.x), on 2026-12-21, and not on an emulator: the figures are indicative. The code was throwaway and is not committed. Details: [references of lot L3](../specs/L3/references.md#prototypes-and-measurements).
- Blobs against tables, on the public VNs `v4`, `v97` and `v487` (150 warm-up runs, 100 measured runs). On `v487` (80 characters): the gzip blob reads the three sections in a median of 4.88 ms (p95 8.10 ms), writes them in 8.62 ms (p95 14.42 ms) and takes 69,632 bytes; the 15 reduced tables read in 3.19 ms (p95 6.30 ms), write in 8.72 ms (p95 16.38 ms) and take 352,256 bytes. The prototype stored the raw JSON of the API: the conversions to and from records are not in these figures, and the measurement M5 of lot L3 replays the real path.
- Text filter on 3,000 entries: in memory, a pooled median of 0.086 ms and a p95 of 0.329 ms; `LIKE` 0.82 ms and 2.01 ms; FTS5 `unicode61` 0.07 ms and 1.17 ms, prefix match only; FTS5 `trigram` 0.17 ms and 1.70 ms.
- Sort and filters in memory on 3,000 cards: building the cards 1.379 ms median and 2.130 ms p95; the 18 sort states pooled 0.565 ms and 0.932 ms, at most 1.154 ms at the p95 for one state; reading the 3,000 rows from SQL 5.544 ms and 6.729 ms.
- `MigrationTestHelper` of `room3-testing` 3.0.3 validated an `AutoMigration` from version 1 to version 2 in a JVM test of a pure `:data` module, and failed to compile and then raised `NoSuchMethodError` in a JVM test of `:app`. An `AutoMigration` that adds a `NOT NULL` column needs a default value.
- Room 3.0.3: the open checks the identity hash and throws `IllegalStateException` on a mismatch at an equal version (read in the sources, not run); the destructive fallback runs only when the stored version differs.
- `room3-testing` 3.0.3 is on Google Maven and is the latest stable version (`3.1.0-rc01` is the highest version above it and is not stable).
- The documents of VNDB give no hour range for the length categories 1 to 5.
- The API returned `"gender":["m",null]` and `"sex":[null,"b"]` for characters of `v487`, and the decode of `CharacterDto` failed.
- The measurements M1 to M4 were replayed on the emulator by lot L7: [data layer](../architecture/data-layer.md#list-query-and-reactivity). M5 was replayed by lot L8 (emulator, indicative, 2026-12-30): in compiled code, the p95 is at most 21 ms for the write and 46 ms for the read, for a threshold of 100 ms; in the debug build, at most 50 ms and 120 ms ([data layer](../architecture/data-layer.md#cache-lifetimes)).

## Open points
- Whether logout also clears the details cache: lot L4.
- Where the tags of the VNs of the list are stored: lot L15.
- A migration test on the real `AppDatabase`, at the first schema change after 5.0.0: lot L16. Which module runs it (`MigrationTestHelper` does not run in a JVM test of `:app`) is decided then.
