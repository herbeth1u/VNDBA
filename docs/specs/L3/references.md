# Lot L3 - References
Purpose: keep the evidence behind the lot (hypotheses, prototypes, measurements, rejected options, sources), read only on demand.
Status: draft, last reviewed 2026-12-21

## Hypotheses
| ID | Hypothesis (a sentence that can be false) | Confirmed if | Result |
|---|---|---|---|
| H1 | The three sections of a VN (details, characters, releases) stored as gzip blobs, one row per VN and per section, are read and written by Room fast enough for a screen, and the database of one VN is smaller than with normalised tables | On the largest VN sampled (`v487`, 80 characters), the read of the three sections with the decode has a p95 at or below 20 ms and the database file is smaller than the file of the normalised tables | Measured (JVM, 2026-12-21): read median 4.88 ms, p95 8.10 ms; write median 8.62 ms, p95 14.42 ms; 69,632 bytes against 352,256 bytes for the tables. Decided (Q1). The tables read faster (median 3.19 ms, p95 6.30 ms), by 1.7 ms at the median; the cost is accepted. The prototype stored the raw JSON of the API; the stored text is now the JSON of the database records (Q11), so the conversions between the models and the records are not in these figures and M5 measures the real path |
| H2 | The text filter of My VN list, run in memory on the cards that are already loaded, answers each keystroke within a frame for 3,000 entries | `filterByText` on 3,000 cards has a p95 at or below 5 ms (threshold of M3) | Measured (JVM, 2026-12-21): pooled median 0.086 ms, p95 0.329 ms. Decided (Q3); replayed by M3 |
| H3 | The sort and the structured filters, run in memory on the loaded cards, cost less than the read of the list from SQL | `applyCriteria` on 3,000 cards has a p95 at or below 15 ms for each of the 18 sort states (threshold of M2) | Measured (JVM, 2026-12-21): pooled median 0.565 ms, p95 0.932 ms; the slowest state is Rating ascending, p95 1.154 ms. Decided (Q7); replayed by M2 |
| H4 | Building 3,000 cards from rows, with the derived keys, costs less than 20 ms | `VnListRow` to `VnListCard` for 3,000 rows has a p95 at or below 20 ms (threshold of M1) | Measured (JVM, 2026-12-21): median 1.379 ms, p95 2.130 ms; reading the 3,000 rows from SQL costs a median of 5.544 ms and a p95 of 6.729 ms. Replayed by M1 and M4 |
| H5 | The version `3.0.3` of `room3-testing` runs `MigrationTestHelper` in a pure JVM `:data` module and validates an `AutoMigration` from version 1 to version 2 | One JVM test of `:data:vnlist` creates the version 1 database, migrates it and validates the schema of the version 2 | Measured (JVM, 2026-12-21): 1 test, 0 failure. The test fails to compile, then fails with `NoSuchMethodError`, when it runs as a JVM test of `:app`: a test of a migration cannot live in `:app` (`L3-I20` was removed, errata E8). The manual `Migration` from version 2 to version 3 was not run: see the line "Confirm at implementation" of the [README](README.md#open-points) |
| H6 | Room `3.0.3` supports the DAO design of the contracts: a `@Transaction` method with a body in an interface DAO, `@Upsert`, and a junction table with a composite primary key and `withoutRowId = true` | A throwaway database compiles with KSP, opens, writes and reads these three constructs | Measured (JVM, 2026-12-21): the probe compiled and passed |
| H7 | An `AutoMigration` that adds a `NOT NULL` column needs a default value on the column | The generation of the version 2 schema without the default fails and passes with `@ColumnInfo(defaultValue = "''")` | Measured (JVM, 2026-12-21): it failed without the default and passed with it. The migration probe of step 9 carried the default (the probe was removed, errata E8) |
| H8 | `room3-testing` `3.0.3` exists on Google Maven and `3.0.3` is the latest stable version of the `room3` artifacts | The Maven metadata lists `3.0.3` and lists no stable version above it | Measured (2026-12-21): the metadata lists `3.0.3` and, above it, `3.1.0-alpha01`, `3.1.0-alpha03`, `3.1.0-alpha04` and `3.1.0-rc01`, none of them stable (`DEPS-1`) |
| H9 | The documents of VNDB give no hour range for the length categories 1 to 5 | The help page of the visual novel form and the API documentation hold no range | Measured (2026-12-21): the help page describes the length as a "very rough estimate" and gives no range, and the API documentation describes `length` as an integer from 1 (very short) to 5 (very long) with no hour range. The thresholds 120, 600, 1800 and 3000 minutes are project constants, see the line "Confirm at implementation" of the [README](README.md#open-points) |
| H10 | The public API returns `null` as an element of the `sex` and `gender` arrays of a character, so a `List<String>` fails to decode | A `POST /character` request for the characters of `v487` returns an element `null` inside `gender` or `sex`, and the decode of `CharacterDto` fails | Measured (2026-12-21): the response holds `"gender":["m",null]` and `"sex":[null,"b"]` for characters of `v487`, and the decode fails. The owner ordered the audit of every DTO (Q1, step 10) |
| H11 | Room 3.0.3 does not recreate a database whose file holds the declared version and another schema: it throws at the open, and `fallbackToDestructiveMigration` acts only when the versions differ | The code of the connection manager checks the identity hash at the open and raises an exception on a mismatch with an equal version, and the destructive fallback is in the migration callback only | Read in the sources (`room3-runtime` 3.0.3, `RoomConnectionManager.kt`, 2026-12-21), not run: the open calls `checkIdentity`, which throws `IllegalStateException` ("Room cannot verify the data integrity. Looks like you've changed schema but forgot to update the version number"), and the destructive fallback is in `onMigrate`, which runs only when the stored version differs from the declared one. Consequence for Q8: with the version kept at 1, a changed layout on an existing debug database is cleared with `adb -s emulator-5554 shell pm clear org.vndba.app`; the acceptance criterion 10 checks the start after it |

## Prototypes and measurements
Every figure below was taken on a JVM on the development PC (Windows, bundled SQLite 3.50.x), on 2026-12-21, and not on an emulator: the figures are indicative, and the replay on the emulator is Deferred in the [README](README.md#open-points). The code was throwaway: it lived in a copy of `v5` made with `git archive` in `%TEMP%\l3-proto`, outside the repository, and was deleted at the end of the work. Nothing of it is committed. The calls to the public API only read, carried no token and used a generic client name.

### P1 Blobs against tables for the details
- Data: the public VNs `v4` (30 characters, 69 releases), `v97` (9 characters, 54 releases) and `v487` (80 characters, 32 releases), recorded with the six detail field sets, the `character` and the `release` endpoints.
- Method: a JVM test with an in-file Room database, one VN per run, 150 warm-up runs then 100 measured runs, median and p95 of each operation. Three layouts: 15 reduced normalised tables (one row per element of the lists, 1,931 rows for `v4`, 793 for `v97`, 3,146 for `v487`; the complete design offered to the owner had more tables than the 15 of the prototype, so the table figures are a lower bound of its cost), a text blob (compact JSON), and a gzip blob (compact JSON, three sections gzipped separately). The read includes the decode into the DTOs, and the gunzip is part of the gzip read.
- Figures (milliseconds; the sizes in bytes are the database file of one VN):
| VN | Layout | Write median / p95 | Read of the three sections median / p95 | Gunzip part of the read median / p95 | Database file |
|---|---|---|---|---|---|
| `v4` | tables | 4.06 / 10.68 | 1.92 / 3.44 | none | 274,432 |
| `v4` | text blob | 2.25 / 3.68 | 2.78 / 4.31 | none | 274,432 |
| `v4` | gzip blob | 6.34 / 8.90 | 3.82 / 6.97 | 1.35 / 2.42 | 57,344 |
| `v97` | tables | 2.02 / 7.04 | 0.91 / 1.84 | none | 200,704 |
| `v97` | text blob | 1.08 / 1.75 | 1.91 / 2.84 | none | 135,168 |
| `v97` | gzip blob | 2.42 / 3.25 | 1.68 / 2.61 | 0.60 / 0.76 | 36,864 |
| `v487` | tables | 8.72 / 16.38 | 3.19 / 6.30 | none | 352,256 |
| `v487` | text blob | 3.03 / 5.13 | 3.08 / 6.06 | none | 393,216 |
| `v487` | gzip blob | 8.62 / 14.42 | 4.88 / 8.10 | 1.68 / 3.28 | 69,632 |
- The sections gzip to 39,974 bytes (`v4`), 22,849 bytes (`v97`) and 52,706 bytes (`v487`), for 255,885, 120,438 and 372,034 characters of compact JSON.
- The read of the details section alone with the gzip layout: 1.72 ms median and 2.97 ms p95 for `v4`, 0.85 and 1.34 for `v97`, 0.91 and 2.06 for `v487`.
- Allocation of one full read of `v487`: 6,690 KB with the gzip blob and 978 KB with the tables. This is the memory cost that the owner asked about in Q1: the blob of a section is read whole, and the biggest section sampled (the characters of `v487`) is 312 KB of JSON.
- What the prototype did not do: it stored the compact JSON of the API, decoded into the DTOs. The product stores the JSON text of database records (Q11): the write adds the conversion of the models to the records and the read adds the conversion back, so the figures above are a lower bound, and the measurement M5 of [tests](tests.md#measurements) replays the real path.
- What the layouts cannot do: a blob cannot answer a SQL query that crosses VNs (for example "my VNs with the tag X"). The owner accepted this for L3 in Q1; the recommendations of lot L15 keep their own table.

### P2 Text filter: LIKE, FTS5 and memory
- Data: 3,000 synthetic entries whose searchable text is 48 characters on average, mixed Latin and Japanese. Queries `t`, `to`, `tom`, `tome`, `ome`, a three-character Japanese string, a one-character Japanese string, and a query with no match.
- Method: a JVM test, 15 warm-up runs then 40 measured runs for the SQL layouts; 100 warm-up runs then 200 measured runs for the memory layout.
- Figures (milliseconds, pooled over the queries):
| Layout | Median / p95 | Database file | Remark |
|---|---|---|---|
| `LIKE '%q%'` on one normalised column | 0.82 / 2.01 | 258,048 bytes | one-character query: 1.73 / 2.26 |
| FTS5 `unicode61` | 0.07 / 1.17 | 548,864 bytes | prefix match only: `ome` finds 0 of the 102 entries that contain it |
| FTS5 `trigram` | 0.17 / 1.70 | 909,312 bytes | the query must be three characters or more; shorter queries fall back to `LIKE` |
| In memory on the loaded cards | 0.086 / 0.329 | not applicable | no table, no column, no index |
- In memory, other figures: normalising the key of 3,000 cards (NFD, strip the marks, lower case) costs 0.85 ms at the median and 1.83 ms at the p95; reading the whole list from SQL into 3,000 cards costs 5.54 ms and 6.73 ms.
- Decision: Q3 chose the memory layout. No SQL layout is needed for the list, which is loaded whole anyway, and the memory layout matches the substring semantics without a tokeniser.

### P5 Sort and structured filters in memory
- Data: 3,000 synthetic cards of 13 values, 100 warm-up runs then 200 measured runs.
- Figures (milliseconds): derive the keys and build the cards 1.379 / 2.130; each of the 18 sorts 0.02 to 0.78 at the median and 1.154 at most at the p95; the 18 sorts pooled 0.565 / 0.932; the pipeline structured filter, sort and text filter (20 matches) 0.258 / 0.322; the worst case with no structured filter, sort and text filter (304 matches) 0.684 / 1.207; the sort of 10,000 cards by romanised title 3.325 / 5.692.
- Decision: Q7 chose the memory layout for the sort and the structured filters. This removes the SQL builder, the derived key columns and the table of titles that the first design needed.

### The independent oracle of the golden orders
A Python script (`%TEMP%\l3-oracle.py`, 5,873 bytes, throwaway, run with Python 3.12.3 under WSL) implements the rules of [behaviour](behaviour.md#specification) separately from the Kotlin code: the normalisation, the release key, the length band, the nine sorts in both directions, the ties by id, and the four filter combinations. It produced the golden orders of F0 in [tests](tests.md#tests). The script also checked the property that the order of a filtered list is the golden order restricted to the ids that match, and the property held. The console of Windows mangled the Japanese titles in the output, but the order of the ids was identical to the one worked out by hand.

### Findings that changed the specification
- `CharacterDto` fails to decode the characters of `v487`: the API returns `"gender":["m",null]` and `"sex":[null,"b"]` and the DTO declares `List<String>`. The pitfall `API-PIT-2` lists the nullable members of the DTOs but not the element type inside a generic. This is a defect of the merged lot L2 and of the lot that shows the characters (L9). The owner ordered a dedicated step, step 10 of [steps](steps.md#steps), that audits every field of every DTO against the official documentation, including the types inside generics.
- The statement of the VNDB length bands (1 to 5 as hour ranges) was first given to the owner as a fact; it is in no document that was read (H9). The owner chose the rule "band first, then minutes" in Q5, and the thresholds are project constants.
- `MigrationTestHelper` of `room3-testing` `3.0.3` cannot run as a JVM unit test of `:app` (H5): the compile mismatch and then `NoSuchMethodError` came from the mixed classpath of an Android application module. No test of the mechanism is kept (errata E8).
- The repository documents asserted "in SQL" for the sort and the filters, with the status "Recommended" only (`ARCH-DATA-8`, the section on the list query of the data layer, the lot L3 entry of `docs/process/lots.md`). The owner chose memory (Q7), and step 1 of [steps](steps.md#steps) amends those sentences.

### Maven Central and Google Maven (2026-12-21)
- `androidx.room3:room3-testing` lists `3.0.0-alpha01` to `3.0.0-alpha06`, `3.0.0-rc01`, `3.0.0`, `3.0.1`, `3.0.2`, `3.0.3`, `3.1.0-alpha01`, `3.1.0-alpha03`, `3.1.0-alpha04` and `3.1.0-rc01`. The version catalog holds `room3 = "3.0.3"`.
- The pages of the Sources answered HTTP 200 on 2026-12-21.

## Rejected options
- Normalised tables for the details (one table per list, more than the 15 tables of the prototype: titles, tags, screenshots, staff, voice actors, relations, links, characters and their traits, releases and their languages and producers): not chosen by the owner (Q1). It needs 1,931 to 3,146 rows per VN in the 15 tables of the prototype, a read that is only 1.7 ms faster at the median on `v487`, a database file five times larger, and a tested migration for every change of a field set. The cross-VN SQL queries that it would allow are not a requirement of L3: the recommendations of lot L15 keep their own storage.
- A text blob without compression: not chosen by the owner (Q1). On `v487` the database file is 393,216 bytes against 69,632 for the gzip blob, and the gzip costs 1.8 ms at the median on the read.
- Measuring on the emulator before deciding: offered in Q1 and not chosen. The replay on the emulator is Deferred in the [README](README.md#open-points).
- One blob per VN instead of one per section: rejected by the architect, because the three sections are fetched by three different requests at three different times, and a refresh of one section would rewrite the other two.
- A ceiling of 200 VNs or of 50 VNs: not chosen by the owner (Q2), who chose 100 VNs, the least recently accessed evicted first, any VN that was visited counting, whether or not it is in the list.
- A ceiling of 100 VNs in which the VNs of the user's list are never evicted: not chosen by the owner (Q2). It needs the membership of the list inside `:data:vndetails`, which means an in-memory composition of two Repositories (`ARCH-DEP-6`), and the cache can grow to the size of the list (527 VNs for the test account).
- A `search_text` column filtered with `LIKE`: not chosen by the owner (Q3). The list is loaded whole for the sort, the memory filter costs a median of 0.09 ms, and a change of the search scope by lot L7 would need a migration of the derived column.
- FTS5 with the `unicode61` tokeniser: not chosen (Q3). It matches the beginning of a word only: the query `ome` finds none of the 102 entries that contain it.
- FTS5 with the `trigram` tokeniser: not chosen (Q3). It needs three characters or more, its database file is 909,312 bytes against 258,048 bytes for `LIKE`, and it needs a second code path for the short queries.
- A SQL builder for the sort and the structured filters, with derived key columns (`released_key`, `length_band`, `title_key`), a table of titles (`vn_title`) and `@RawQuery(observedEntities)`: not chosen by the owner (Q7). It was the design of the repository documents before this lot. It needed the equivalence of the 72 states between SQL and a reference implementation, and a test against a stale `Flow` caused by an incomplete `observedEntities`. The memory sort has a p95 of at most 1.154 ms.
- `@RawQuery` for a dynamic `ORDER BY`: rejected (Q7), because the query is fixed and the sort is a pure function.
- `java.text.Collator` for the title order: rejected, because the order would depend on the locale of the device and the golden orders could not be fixed in a test. The key is compared with `String.compareTo` on the UTF-16 code units.
- For the release date, the three orders offered in Q4 (`TBA` then no date after the dated entries in both directions; `TBA` and no date mixed and ordered by id; no date then `TBA`): not chosen. The owner wrote the rule: ascending, the dated entries, then `TBA`, then no date; descending, `TBA`, then the dated entries from the newest, then no date.
- For the length, the two other sorts offered in Q5: representative minutes for an entry that has only a category (60, 360, 1200, 2400 and 3600 for the categories 1 to 5), and minutes only. Not chosen by the owner, who chose the band first, then the known minutes, then the id. The first would order two VNs of the same category by whether their minutes are known; the second puts every entry that has no minutes last, even when its category is known.
- Storing the raw JSON of the API in the blobs, written by the DatabaseDataSource from the response of the RemoteDataSource: rejected by the owner (Q11), because the DatabaseDataSource would then use a format that belongs to the RemoteDataSource, and a change of a field set would change what the database holds. The blobs hold the JSON text of database records, converted from the models by the DatabaseDataSource.
- A hash of the field sets of the requests to tell whether a stored row is current: replaced by the hash of the layout of the records (`layout_hash`), which changes exactly when the stored text can no longer be read back, and which needs no constant to raise by hand.
- Public DataSource classes, so that `Module.verify()` can see their constructor: rejected by the owner (Q12). The Koin controls resolve the class with `get()`, and the `verify()` of the whole graph stays in `AppModuleTest`.
- A DataSource named after the module only (`VnListDataSource`): rejected by the owner (Q9), because the name must carry the type of the source.
- One schema version per pull request (2 after the list, 3 after the details) with a destructive fallback in debug builds: rejected by the owner (Q8). The version stays 1 until the release 5.0.0, and the first `Migration` is written for the first schema change after it.
- Deleting the database file in code when Room reports a different identity at the same version, or a Gradle task that does it: not chosen. The developer clears the application data of the emulator (H11); a code path that deletes the user's database would be a release risk.
- `SELECT *` in a read query: rejected by the owner (Q10), because the columns of a read must be listed for performance and predictability (`L3-I22`).
- A `@Database` and its schema directory in a shared `:data` module: rejected by ADR 0003 (`ARCH-DEP-7`, `ARCH-DATA-3`).
- `MigrationTestHelper` in a JVM test of `:app`: rejected, it does not run there (H5).
- A test database for the migration mechanism: written in pull request 4 and removed on the review of the owner (errata E8), because it tested Room and not the application.
- A migration test on the real `AppDatabase` in L3: not done, because `MigrationTestHelper` does not run in a JVM test of `:app` (H5) and no released version of the schema exists yet; Deferred to L16.
- Foreign keys with `ON DELETE CASCADE` between `ulist`, `ulist_label` and `vn`: rejected, because the deletes are explicit and transactional in chunks of 500 ids (`L3-I9`), and a cascade would hide a missing delete from the tests.
- A local `count` of a label read from `UlistLabel.count`: rejected, because the server counts the entries on its side and the local number must follow the rows that exist locally (`ARCH-DATA-12`).
- A Time To Live inside the Repository of the details: rejected, because the freshness rule belongs to the screen lot that shows the data (L9). `cachedDetails` returns the age with the value.

## Sources
- Room 3 release notes: https://developer.android.com/jetpack/androidx/releases/room3
- Maven metadata of `room3-testing`: https://dl.google.com/android/maven2/androidx/room3/room3-testing/maven-metadata.xml
- SQLite, clustered indexes and the `WITHOUT ROWID` optimisation: https://www.sqlite.org/withoutrowid.html
- Room 3 runtime sources, `androidx.room3:room3-runtime` 3.0.3 (sources of `RoomConnectionManager.kt`), on Google Maven: https://maven.google.com
- VNDB API v2 (Kana): https://api.vndb.org/kana
- VNDB help page "Adding/Editing a Visual Novel" (the length field): https://vndb.org/d2
- [Data layer](../../architecture/data-layer.md), [dependencies](../../architecture/dependencies.md), [state and ViewModels](../../architecture/state-and-viewmodels.md), [pitfalls](../../api/pitfalls.md), [filters and sorting](../../api/filters-and-sorting.md), [field sets](../../api/field-sets.md): the repository documents that this lot makes executable.
