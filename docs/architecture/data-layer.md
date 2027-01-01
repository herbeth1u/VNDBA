# Data layer

Purpose: define the offline-first model, the Room 3 setup and its module split, the synchronisation algorithms, the cache lifetimes and the image stack.
Status: draft for 5.0.0, last reviewed 2026-12-23

## Rules
| ID | Rule | Status |
|---|---|---|
| ARCH-DATA-1 | Offline-first, one-way sync from VNDB to the local database. No column and no table holds data that the VNDB account does not hold. Cache bookkeeping (`fetched_at`, `last_accessed_at`, the row of `list_sync`) is not data of the account and is allowed. | Decided |
| ARCH-DATA-2 | Room 3.0.3 with KSP 2.3.16 and the bundled SQLite driver (`androidx.sqlite` 2.7.1). The framework SQLite is not used. | Decided |
| ARCH-DATA-3 | `:data` modules that use Room are pure JVM modules with `api("androidx.room3:room3-runtime")` and no KSP and no Room plugin. KSP, the Room plugin and `schemaDirectory` are applied only in `:app`. The one exception is the `ksp` plugin with `kspTest` in `:data:vnlist`, `:data:vndetails`, `:data:character` and `:data:release`, for the tests of the DAOs. | Decided; Measured |
| ARCH-DATA-4 | The `@Database` class, the builder and the driver are in `:app`. `*_Impl` classes are generated in `:app`. Koin provides the DAOs to the DataSources. | Decided; Measured |
| ARCH-DATA-5 | Every `:data` module that owns entities tests its DAOs on a small test database of its own, with `kspTest`, the JVM bundled driver and no Android dependency. | Decided; Measured |
| ARCH-DATA-6 | Every pure junction table is declared `@Entity(withoutRowId = true)`, and a test reads `sqlite_master` and asserts `WITHOUT ROWID`. | Measured |
| ARCH-DATA-7 | No SQL across modules; see `ARCH-DEP-6`. | Recommended |
| ARCH-DATA-8 | The list is read by one fixed `@Query` that returns every entry with its label ids. The sort and every filter are Kotlin functions on that list. A reactivity test is mandatory: a write to each table that the query reads gives a new emission. | Decided; Measured |
| ARCH-DATA-9 | The R8 keep rule `-keep class * extends androidx.room3.RoomDatabase { <init>(); }` is the only Room rule. | Measured |
| ARCH-DATA-10 | The schema JSON is exported. Before 5.0.0: destructive recreations on schema version 1 only. From 5.0.0: every schema change ships a `Migration` with a test; destructive recreation in debug only. A migration is tested on the real database, never on a test database that exists only for the test: the migration mechanism of Room has its own tests. `room3-testing` (`MigrationTestHelper`) is allowed for that, from 5.0.0 (owner, review of the pull request 178, 2026-12-21). Before 5.0.0, a development build whose layout has changed cannot open its old database: each screen that reads it shows "could not be loaded" or "could not be read", and Logcat says "Room cannot verify the data integrity" (tag `VNDBA`). Clear the data of the emulator with `adb -s emulator-5554 shell pm clear org.vndba.app`, never on the phone. | Decided |
| ARCH-DATA-11 | FTS5 is not used in 5.0.0. The text filter of My VN list works in memory ([ADR 0024](../decisions/0024-local-sorting-and-filtering-and-the-details-cache.md)). Out of scope for 5.0.0: tag and trait tables, tag closure, dumps, a collaborative recommender. | Decided |
| ARCH-DATA-12 | Remote entries that disappear are physically deleted locally. There is no tombstone and no local-only column. Label counters are computed from local rows. | Decided |
| ARCH-DATA-13 | `released` is stored as its canonical text. The sort key is computed in memory: dated entries by date, a partial date after the complete dates of its period, then `TBA`, then entries without a date; descending puts `TBA` first and the entries without a date last. | Decided |
| ARCH-DATA-14 | Images use Coil with its own OkHttp client (built by the factory of `:core:network`) and its default cache behaviour. | Decided; Measured |
| ARCH-DATA-15 | No read query uses `SELECT *`: every `@Query` lists the columns that its use case needs, for performance and predictability. | Decided |
| ARCH-DATA-16 | Each source converts its own format and nothing else. The RemoteDataSource converts the response to a DTO. The Repository converts the DTO to a business model. The DatabaseDataSource converts the business model to its database model (entity, row or record) and back. The Repository is the only orchestrator of the sources: a DataSource never calls another DataSource, a DatabaseDataSource imports no DTO, and a RemoteDataSource imports no entity, row or record. | Decided |
| ARCH-DATA-17 | A DataStore file is built in one way only: the factory, the DataSource, the Repository and the Koin definitions of [A DataStore file](#a-datastore-file). The file is the only source of truth, and the Repository has neither a scope nor a copy of the values in memory. A deviation needs a decision record. | Decided (owner, 2026-12-28, review of the pull request 215) |
| ARCH-DATA-18 | A model of a `:data` module gives a typed value, never a raw id or code that the layers above must interpret: `LabelId`, `LengthBand`, `Platform` and `Language` of `:support:vndbmodel`. The type has a case that keeps an unknown raw value. DTOs, database rows, records and DataStore files keep the raw value, and the mapper converts it. The type holds no text of the UI. See [ADR 0038](../decisions/0038-typed-vndb-values-and-one-formatting-module.md), whose open points name the codes that are still raw. | Decided (owner, 2026-12-30, review of the pull request 226) |
| ARCH-DATA-19 | A cleanup never evicts the row that was just written, whatever its access time. The write and the cleanup are in one transaction, the cleanup receives the key of this row and keeps it first, and a test writes a row whose access time is older than all the others. This holds for every cache with a ceiling or an expiry. See [The cleanup of a cache](#the-cleanup-of-a-cache). | Decided (owner, 2027-01-01, pull request 246) |

## Why the bundled SQLite driver
Measured: on an API 26 emulator (indicative) the framework SQLite is 3.18.2. It has no UPSERT, no `NULLS LAST` and no FTS5 (FTS4 and recursive CTE work). An API 36.1 emulator has 3.50.4 with no FTS5 either. The bundled driver is 3.50.1 everywhere.
- On API 26 with the framework driver, the synchronisation benchmark failed on the UPSERT statement.
- The bundled driver synchronised 3,000 entries in 255.9 ms on API 26 and 278 to 332 ms on API 36 (emulator, indicative), against 1,251 to 1,340 ms with the framework driver on API 36.
- Cost: four `libsqliteJni.so` files (1.14 to 1.28 MB each), 4.67 MiB more in the universal release APK (1.28 MB for arm64 alone). The F-Droid scanner (version 2.4.6) found nothing on the full stack, but it does not inspect `.so` files. Their provider is `androidx.sqlite:sqlite-bundled-android` (Apache-2.0 POM); the SQLite source licence compiled inside was not read.
- Room does not validate SQL against minSdk. With the bundled driver this class of error disappears.
- Repli (not retained): framework driver with SQL valid on SQLite 3.18.

## Room module split
Measured on a spike with two pure-JVM `:data` modules and an Android `:app` (JDK 21, KSP 2.3.15, Room 3.0.3).

Gradle shape of a `:data` module that uses Room:
```kotlin
plugins { kotlin("jvm") /* via the project convention plugin */ }
dependencies {
    api(libs.room3.runtime)          // api, because the entities and the DAOs expose Room types to :app
    testImplementation(libs.sqlite.bundled)
    kspTest(libs.room3.compiler)     // only if the module tests its DAOs on a test database
}
```
Gradle shape of `:app`:
```kotlin
plugins { /* android application, ksp, androidx.room3 */ }
room3 { schemaDirectory("$projectDir/schemas") }   // the extension is `room3`, the plugin id is `androidx.room3`
dependencies {
    ksp(libs.room3.compiler)
    implementation(libs.sqlite.bundled)
}
```
Facts:
- `room3-common` is enough when no DAO uses `RoomRawQuery`; otherwise `room3-runtime` is needed (three `Unresolved reference 'RoomRawQuery'` errors otherwise).
- KSP in a `:data` module generates nothing in the main source set and does not validate SQL. A wrong `@Query` fails only when `:app` is compiled. The `*_Impl` DAO classes land in `:app`, in the DAO's own package (split packages across modules, harmless on Android).
- Schema export works from `:app` only; `:data` modules with the Room plugin export nothing. Re-exporting after an entity change with the same version number overwrote the file without error, so a migration discipline has to come from review or from a migration test.
- Adding an entity is a change in two places: the `:data` module and the `entities` list of the `@Database`. Forgetting the list compiles in `:data` and fails in `:app` (`ARCH-DEP-7`).
- Reactivity: invalidation is per table name inside the one database. A write through one module does not re-emit another module's `@RawQuery` flow unless its `observedEntities` lists those tables. Composition in memory between Repositories works (a combined flow followed an upstream title change).
- Results on device: R8 with only the `RoomDatabase` rule ran correctly on an API 36.1 emulator and the F-Droid scanner found nothing.
- Pure-JVM Room has no `@ConstructedBy` expect/actual: Room loads `*_Impl` by reflection, hence the keep rule (`ARCH-DATA-9`).
- Room 3 callbacks and migrations are suspend and take a `SQLiteConnection`; use `usePrepared(sql) { it.step() }`. SQL bind indexes are 1-based.
- Not tested: `internal` entities and DAOs, whether the single R8 rule is necessary, an API 26 run of the split.

## Junction tables
`@Entity(withoutRowId = true)` is opt-in and forgetting it is expensive. Measured on a 45,000-VN dataset: a tag filter was about 12 times slower on the JVM (2.5 s against about 0.2 s), 4 to 5 times slower on the emulator (500 to 650 ms against 117 to 183 ms), and the database was 60 % larger (83 MB against 52 MB). With the annotation Room generates `... PRIMARY KEY(a, b)) WITHOUT ROWID` and keeps the secondary index. The same guard applies to `ulist_label` of `:data:vnlist`.

## List query and reactivity
- One fixed `@Query`, joined on the entry and the VN tables, returns every entry with its label ids. There is no `@RawQuery`, no dynamic SQL and no derived key column. The sort and every filter run in memory on that list ([ADR 0024](../decisions/0024-local-sorting-and-filtering-and-the-details-cache.md)).
- Room invalidates a flow per table name. A table that the query reads and that a write changes must give a new emission. The reactivity test is mandatory: a write to each table that the query reads must re-emit.
- The 72 states (nine sort orders in both directions, four filter combinations) are a real test on golden orders, written down by an independent oracle.
- Read performance (JVM, indicative, 2026-12-21): reading 3,000 rows from SQL took a median of 5.544 ms (p95 6.729 ms); building 3,000 cards with their keys 1.379 ms (p95 2.130 ms); the 18 sort states pooled 0.565 ms (p95 0.932 ms). On an emulator (indicative) a page of 50 rows took 4 to 6 ms and reading all 3,000 rows about 20 to 30 ms. These are single-digit milliseconds, so conclusions rely on gaps of four times or more, not 1 to 2 ms.
- Replay of lot L7 for 3,000 cards (emulator, indicative, 2026-12-29; 100 measured runs after 30 of warm-up, two launches; median / p95 in ms). "Debug" is the debuggable build; "compiled" is the same code, not debuggable, compiled with `cmd package compile -m speed`, without R8. These figures are older than the rule of the release build (`TEST-8`): the next replay uses one.

  | | Threshold (p95) | API 37.2 debug | API 37.2 compiled | API 26 debug | API 26 compiled |
  |---|---|---|---|---|---|
  | M1, rows to cards with their keys | 20 | 66 to 68 / 71 to 75 | 30 to 31 / 39 to 40 | 76 to 79 / 86 to 104 | 32 to 34 / 36 to 41 |
  | M2, `applyCriteria`, 18 sort states pooled | 15 | 2.0 to 2.1 / 4.6 to 4.7 | 0.8 / 2.7 to 3.0 | 1.5 to 1.7 / 2.7 to 3.1 | 1.0 to 1.1 / 2.1 to 2.3 |
  | M3, `filterByText` | 5 | 0.7 to 0.8 / 1.0 to 1.3 | 0.2 / 0.3 to 0.5 | 0.3 / 0.5 | 0.2 / 0.3 to 0.4 |
  | M4, first emission of `observeCards()` | 100 | 84 to 87 / 94 to 101 | 41 to 46 / 50 to 66 | 140 to 141 / 152 to 157 | 48 / 56 to 64 |

  M1 is above its threshold in the four cases, and M4 in the debug build only. The keys of the titles and the dates take more than half of M1. The mapping runs on the IO dispatcher, once per change of the tables, never for a keystroke or a change of sort. The owner accepts M1 as it is (2026-12-29): the threshold does not change, and M4, which contains M1, stays below its own in compiled code.

## Migrations
- The schema JSON is exported. Before 5.0.0: destructive recreations on schema version 1 only. From 5.0.0: every schema change ships a `Migration` with a test; destructive recreation in debug only.
- Until 5.0.0 the version stays 1 and `1.json` is regenerated by the build. A debug database of version 1 whose layout differs from the entities makes Room throw at the open: clear the application data of the emulator with `adb -s emulator-5554 shell pm clear org.vndba.app`.
- A manual suspend `Migration(1, 2)` worked in the spike. Without it Room fails loudly (`A migration from 1 to 2 was required but not found`). New columns need `@ColumnInfo(defaultValue = ...)` to match what `ALTER TABLE` produces.
- `MigrationTestHelper` of `room3-testing` 3.0.3 validated an `AutoMigration` in a JVM test of a pure `:data` module and did not run in a JVM test of `:app` (both measured in lot L3, ADR 0024). The library is not in the catalog until the first migration after 5.0.0 ([dependencies](dependencies.md)). An `AutoMigration` that adds a `NOT NULL` column needs a default value on the column.

## What is persisted and by whom
| Module | Persists | Notes |
|---|---|---|
| `:data:vnlist` | labels, list entries in the card format, entry-to-label links | Tables `vn`, `ulist`, `label`, `ulist_label` and `list_sync` are in the same module |
| `:data:vndetails` | Table `vn_details_blob`: gzip blobs of the JSON text of database records, with `fetched_at`, a format version and a hash of the layout of the records. Three kinds: the details of a VN, the VNs of a character with its voices, the VNs of a release | 100 rows for each kind; the least recently accessed leaves first, never the row just written (`ARCH-DATA-19`) |
| `:data:character` | Table `character_blob`, of the same shape. Two kinds: the characters of a VN, a character | 100 rows for each kind; the least recently accessed leaves first, never the row just written (`ARCH-DATA-19`) |
| `:data:release` | Table `release_blob`, of the same shape. Two kinds: the releases of a VN, a release | 100 rows for each kind; the least recently accessed leaves first, never the row just written (`ARCH-DATA-19`) |
| `:data:vncards` | ranking pages (Search results are not persisted) | Replaces the indicative `:data:rankings`. In lot L2 it has no table: the remote DataSource and the Repository only |
| `:data:session` | The remote `/authinfo` call (lot L2), and the session in the encrypted DataStore file `session.preferences_pb`: the token, the account, the permissions, the `expired` flag and the list owner (lot L4) | Token encryption in [security](security-and-privacy.md); the six keys are in [ADR 0025](../decisions/0025-session-token-storage-and-logout.md) |
| `:data:stats` | The remote `/stats` call (lot L2). Its cache is a question of the lot that builds the Statistics screen | |
| `:data:preferences` | The eleven preferences, the consent included, in the DataStore file `preferences.preferences_pb`, not encrypted (lot L6, and lot L9 for the two of the releases) | [ADR 0031](../decisions/0031-preferences-image-levels-and-theme-at-startup.md). An absent key is read from `UserPreferences.Default` (PREF-6). An `IOException` of a read is not reported, because the report reads these files |
| `:data:vnlist` (sort and filters) | The sort and the filters of My VN list, in the DataStore file `vnlist.preferences_pb`, not encrypted (lot L7). The filters are erased at the first use of a process when "Reset filters at startup" is on | [ADR 0033](../decisions/0033-my-vn-list-selection-panel-and-covers.md). An `IOException` of a read is not reported, like those of the other files |
| `:data:config` | The remote configuration, in the DataStore file `config.preferences_pb`, not encrypted: one key per flag, whose name is the key of the flag (lot LT) | [LT](../specs/LT/behaviour.md#the-stored-configuration). An `IOException` of a read is not reported, because the report reads these files |
| `:data:telemetry` | The anonymous identifier, in the DataStore file `telemetry.preferences_pb`, not encrypted: the key `anonymous_id`, a random UUID (lot LT) | [LT](../specs/LT/behaviour.md#the-stored-identifier). An `IOException` of a read is not reported, because the report reads these files |
A Repository returns models, never a DTO: the DTOs and field sets of the remote part are `internal` in the `remote` package of their module ([ADR 0022](../decisions/0022-vndb-client-in-two-support-modules.md)).
Status: Decided ([ADR 0024](../decisions/0024-local-sorting-and-filtering-and-the-details-cache.md)).

## A DataStore file
Status: Decided (owner, 2026-12-28, review of the pull request 215). `:data:preferences` is the reference, and a new file is a copy of it, with the names changed. `:data:config` has the same shape. Two existing modules have the same factory, scope and definitions, with a difference that stays: `:data:telemetry` reads its one value with a `suspend` function, because nothing observes it; `:data:session` encrypts its file ([ADR 0025](../decisions/0025-session-token-storage-and-logout.md)), lets a failed read go to its caller, and its Repository receives the dispatchers, because it also calls the network. In the table, `X` is the name of the module in its class names, for example `VnList`.

| Piece | Where | Rule |
|---|---|---|
| `X_FILE_NAME` and `createXDataStore(directory, scope, onCorruption)` | `datastore/XDataStoreFactory.kt`, `internal` | `PreferenceDataStoreFactory.create` with the three parameters below. No disk access before the first read or write (`PROD-7`) |
| `XDataStoreDataSource(store)` | `datastore/`, `internal` | The only class that touches the file (`ARCH-MOD-12`). It exposes one `Flow` of the model and `suspend` functions that write, each in one `edit` |
| `XRepository` | the root of the module | Its constructor receives the DataSource, and other Repositories when a rule needs them. For the file it needs neither a scope nor a dispatcher: it launches nothing and keeps no copy of the values |
| `X_STORE_SCOPE` and the definitions | `XDataModule.kt` | The scope is a named definition, which a test replaces. The DataStore is not a definition |

```kotlin
internal fun createXDataStore(
    directory: File,
    scope: CoroutineScope,
    onCorruption: (CorruptionException) -> Unit,
): DataStore<Preferences> =
    PreferenceDataStoreFactory.create(
        corruptionHandler =
            ReplaceFileCorruptionHandler {
                onCorruption(it)
                emptyPreferences()
            },
        scope = scope,
        produceFile = {
            directory.mkdirs()
            File(directory, X_FILE_NAME)
        },
    )

internal class XDataStoreDataSource(
    private val store: DataStore<Preferences>,
) {
    val values: Flow<X> =
        store.data
            .catch { failure ->
                if (failure !is IOException) throw failure
                emit(emptyPreferences())
            }.map { it.toX() }
            .distinctUntilChanged()
}

val xDataModule: Module =
    module {
        single<CoroutineScope>(named(X_STORE_SCOPE)) {
            val dispatchers = get<AppDispatchers>()
            val handler =
                errorReportingExceptionHandler(get<ErrorReporter>(), CoroutineScope(SupervisorJob() + dispatchers.io))
            CoroutineScope(SupervisorJob() + dispatchers.io + handler)
        }
        single {
            val errorReporter = get<ErrorReporter>()
            val scope = get<CoroutineScope>(named(X_STORE_SCOPE))
            XDataStoreDataSource(
                createXDataStore(
                    directory = get<AppInfo>().dataStoreDirectory,
                    scope = scope,
                    onCorruption = { scope.launch { errorReporter.capture(it) } },
                ),
            )
        }
        singleOf(::XRepository)
    }
```
- The dispatcher: DataStore reads and writes in the scope that it is given, which is on `AppDispatchers.io`. The Repository changes no dispatcher.
- Source of truth: the file. DataStore already keeps the last value in memory, so a `MutableStateFlow` beside it would be a second source (`ARCH-STATE-1`).
- Reads: an `IOException` gives the default values and is not reported, because the report itself reads such files. A corrupted file is replaced by an empty one and reported once.
- Writes: an `IOException` goes to the caller. The value that is shown does not change, because it comes from the file.
- Writes from a ViewModel: `viewModelScope.launch(exceptionHandler)`, a `Mutex` asked on the main dispatcher, then `withContext(NonCancellable + dispatchers.io)`, as in `PreferencesViewModel.onChange`. Fast taps keep their order, and a write that has started ends ([ADR 0031](../decisions/0031-preferences-image-levels-and-theme-at-startup.md)).
- Tests: one life of the app per block on a temporary directory, as `preferencesLife` of `:data:preferences` does (`TEST-10`).

## Synchronisation
Status: Measured (sizes and timings, indicative: PC to API, 527-entry list), Decided (ADR 0027).

| Id | Algorithm |
|---|---|
| F1 first sync | `GET /authinfo`, `GET /ulist_labels?fields=count`, one page of `POST /ulist` sorted by `lastmod` descending, then the full read F3. It resumes after an interruption. 9 requests, 408 KB uncompressed (`API-SYNC-2`). |
| F2 incremental | `POST /ulist` sorted by `lastmod` descending. Stop at the first entry whose `lastmod` is strictly lower than the highest known one. No `lastmod` filter exists. The entries and the new highest `lastmod` are saved together, after the last page (`API-SYNC-3`). |
| F3 full read | The whole list by ascending `id`, in pages of 100, each page after the last id of the one before: 6 requests, 339 KB. A local entry inside the range of a page and not in the page is deleted. Run at every manual refresh, otherwise when the last one started 24 hours ago or more (`API-SYNC-4`, `API-SYNC-5`). |
| F4 triggers | Start of the app, login, return to the foreground, when the last success is 5 minutes old or more; and pull-to-refresh, always. No WorkManager and no background sync (`API-SYNC-7`). |
| F5 edits | Online only, no queue: a direct `PATCH` then the local update. Disabled offline and in read-only mode. |

- Label counters are computed from the local rows because the API over-counts by 1 or 2 (entries whose VN was deleted are not returned).
- The detailed request bodies and edge cases are in [API sync](../api/sync.md), [API client rules](../api/client-rules.md) and [API pitfalls](../api/pitfalls.md). The decisions are in [ADR 0011](../decisions/0011-offline-first-one-way-sync.md), [ADR 0027](../decisions/0027-list-synchronisation-by-a-full-read.md), [ADR 0003](../decisions/0003-room-split-across-data-modules.md) and [ADR 0004](../decisions/0004-room-3-with-the-bundled-sqlite-driver.md).

## Cache lifetimes
Status: Decided.

| Data | Lifetime |
|---|---|
| VN details | 24 hours, the default of the remote key `vndb_details_fresh_seconds`, revalidated when the page opens |
| Characters | 24 hours, with the same key |
| Releases | 72 hours, the default of the remote key `vndb_releases_fresh_seconds` |
| Page of a character, with its visual novels | 24 hours, with the key of the details |
| Page of a release, with its visual novels | 72 hours, with the key of the releases |
| Rankings | 72 hours |
| `/stats` | 72 hours |
| Labels | refreshed at every sync |

`VnDetailsRepository`, `CharacterRepository` and `ReleaseRepository` expose one flow per kind, `observe*`, and `refresh*(id, maxAgeSeconds)`, which returns nothing: it asks VNDB when the copy is missing or too old. A use case of `:domain:vndetails`, `:domain:character` or `:domain:release` gives the age ([ADR 0036](../decisions/0036-details-page-gallery-and-shared-components.md), [ADR 0041](../decisions/0041-tabs-entity-pages-and-the-sheet-of-a-pane.md)).

Every screen backed by a cache has a targeted pull-to-refresh that forces the refresh of its own data. Offline, the cached copy is shown, and the last ranking page stays available.

Replay of the measurement M5 of lot L3 by lot L8, for the section of the characters of a VN with 80 characters, through `VnDetailsDatabaseDataSource` (emulator, indicative, 2026-12-30; release build with R8, as installed; 100 measured runs after 30 of warm-up, three launches; median / p95 in ms):

| | Threshold (p95) | API 37.2 | API 26 |
|---|---|---|---|
| `writeCharacters` | 100 | 12.6 to 12.9 / 19.1 to 22.3 | 14.1 to 15.1 / 16.1 to 18.5 |
| First value of `observeCharacters` | 100 | 26.2 to 27.6 / 35.8 to 49.9 | 33.2 to 36.3 / 37.2 to 42.5 |

Both stay at half of the threshold or below.

## The cleanup of a cache
Status: Decided (`ARCH-DATA-19`).

The pitfall: a screen reads its data from the database only. When the clock of the device was ahead and is then corrected, the stored rows have an access time in the future, so a new row is the oldest one. If the cleanup of the same transaction evicts it, the request succeeds and the screen never receives its content, even online. This lasts until the clock catches up or the cache is cleared. Equal access times have the same effect when the tie is lost.

The pattern, in each DAO that has a ceiling:
```kotlin
@Query(
    "DELETE FROM character_blob WHERE kind = :kind AND owner_id NOT IN " +
        "(SELECT owner_id FROM character_blob WHERE kind = :kind " +
        "ORDER BY owner_id = :keptOwnerId DESC, last_accessed_at DESC, owner_id DESC LIMIT :ceiling)",
)
suspend fun trim(kind: Int, keptOwnerId: Int, ceiling: Int)
```
- `store` calls `upsert`, then `trim` with the key of the same row, in one `@Transaction`.
- The kept row counts in the ceiling.
- The test is `theRowJustWrittenIsNeverEvicted` of `CharacterDaoTest`: an access time older than all the others, then equal access times.
- Accepted limit: until the clock catches up, the new rows evict each other, so only the last one stays cached.

## Local sort and filter
Status: Decided. "My VN list" sorts and filters are 100 % local, in memory, on the list that Room reads with one fixed query. The server is used only for Search and the rankings.
Nine sort orders, ascending or descending: id, title (romanised), title (original), release date, length, popularity (`votecount`), rating, status, vote. Filters: status, wishlist, blacklist, vote, labels. The length order takes the band first (from `length_minutes` when known, otherwise from the category `length`), because `length_minutes` was missing for 61 % of the test list. The rules are in [filters and sorting](../api/filters-and-sorting.md).

## Images
- Coil 3.7.0 with `coil-network-okhttp`, a disk cache, and its own `OkHttpClient`, built by the factory of `:core:network` like those of Ktor and PostHog ([ADR 0016](../decisions/0016-one-okhttpclient-per-library.md)). An `OkHttpClient` given to Coil worked on API 26 and API 36.
- Measured: a second load comes from the disk (0 network calls). Coil does not honour `Cache-Control` by default (an entry 310 days old, past `max-age` of 300 days, was still served from disk). The image host answers `304 Not Modified` to conditional requests.
- Decided: keep the default behaviour. Image URLs contain the image id, so a changed cover has a new URL. Reuse of an image id was never checked; if it exists, the `coil-network-cache-control` artifact is the remedy.
- `:core:media` holds the loader and `NetworkImage`. A cover above the levels of the user is decoded on 10 x 15 pixels and enlarged, on every version of Android (ADR 0033).
- The gallery saves and shares the original file, taken from the disk cache, or downloaded into it on a miss (`DownloadImageUseCase` and `ShareImageUseCase` of `:core:media`, [ADR 0036](../decisions/0036-details-page-gallery-and-shared-components.md)). A shared copy lives in `cacheDir/shared`, and only Android or the user deletes it.
- Memory (emulator, indicative): a three-column grid of 60 thumbnails raised the app's total PSS from 22.3 MB to 29.7 MB on API 26 and from 22.9 MB to 75.6 MB on API 36.1 after scrolling the whole grid. The two figures are not comparable (different Android versions, screens and bitmap handling) and each is a single run.

## Open points
- Image id reuse: not verified.
- A migration test on the real `AppDatabase`, at the first schema change after 5.0.0: lot L16.
