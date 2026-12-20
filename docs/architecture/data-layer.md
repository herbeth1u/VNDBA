# Data layer

Purpose: define the offline-first model, the Room 3 setup and its module split, the synchronisation algorithms, the cache lifetimes and the image stack.
Status: draft for 5.0.0, last reviewed 2026-12-14

## Rules
| ID | Rule | Status |
|---|---|---|
| ARCH-DATA-1 | Offline-first, one-way sync from VNDB to the local database. No column and no table holds data that the VNDB account does not hold. | Decided |
| ARCH-DATA-2 | Room 3.0.3 with KSP 2.3.15 and the bundled SQLite driver (`androidx.sqlite` 2.7.1). The framework SQLite is not used. | Decided |
| ARCH-DATA-3 | `:data` modules that use Room are pure JVM modules with `api("androidx.room3:room3-runtime")` and no KSP and no Room plugin. KSP, the Room plugin and `schemaDirectory` are applied only in `:app`. | Decided; Measured |
| ARCH-DATA-4 | The `@Database` class, the builder and the driver are in `:app`. `*_Impl` classes are generated in `:app`. Koin provides the DAOs to the DataSources. | Decided; Measured |
| ARCH-DATA-5 | Every `:data` module that owns entities tests its DAOs on a small test database of its own, with `kspTest`, the JVM bundled driver and no Android dependency. | Decided; Measured |
| ARCH-DATA-6 | Every pure junction table is declared `@Entity(withoutRowId = true)`, and a test reads `sqlite_master` and asserts `WITHOUT ROWID`. | Measured |
| ARCH-DATA-7 | No SQL across modules; see `ARCH-DEP-6`. | Recommended |
| ARCH-DATA-8 | The list query uses one SQL builder, `@RawQuery(observedEntities = ...)`, a portable NULL ordering `(expr IS NULL), expr DIR, id`, and a mandatory reactivity test. | Measured |
| ARCH-DATA-9 | The R8 keep rule `-keep class * extends androidx.room3.RoomDatabase { <init>(); }` is the only Room rule. | Measured |
| ARCH-DATA-10 | Schema JSON is exported to `app/schemas`. Before 5.0.0, destructive recreation is acceptable in debug builds only. From 5.0.0, every schema change ships a tested `Migration`. | Recommended |
| ARCH-DATA-11 | FTS5 is strongly recommended for 5.0.0 (available thanks to the bundled driver). Where it is used and what its tables hold is to specify at lots L3 and L7. Out of scope for 5.0.0: tag and trait tables, tag closure, dumps, a collaborative recommender. | Recommended |
| ARCH-DATA-12 | Remote entries that disappear are physically deleted locally. There is no tombstone and no local-only column. Label counters are computed from local rows. | Decided |
| ARCH-DATA-13 | `released` is stored as the raw string plus a derived sort key (partial dates completed; `TBA` and null last). | Recommended |
| ARCH-DATA-14 | Images use Coil with its own OkHttp client (built by the factory of `:core:network`) and its default cache behaviour. | Decided; Measured |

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
    api(libs.room3.runtime)          // api, because a DAO with @RawQuery needs RoomRawQuery, which lives in the runtime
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

## List query builder and reactivity
- One SQL builder builds the page query from the filter and sort state. Room executes it as `@RawQuery(observedEntities = [...])` over `RoomRawQuery`; writes can use `useWriterConnection { immediateTransaction { usePrepared(sql) { ... } } }`.
- `observedEntities` is static. A joined table missing from the list gives a silently stale `Flow`. The reactivity test is mandatory: label change and sync must re-emit.
- The equivalence of 72 filter and sort states checked in the spike (nine sort orders in both directions with filter combinations, NULL ordering included) becomes a real test.
- Read performance (emulator, indicative): a page of 50 rows took 4 to 6 ms; reading all 3,000 rows took about 20 to 30 ms. These are single-digit milliseconds, so conclusions rely on gaps of four times or more, not 1 to 2 ms.

## Migrations
- The schema JSON is exported. Before 5.0.0: destructive recreation in debug only. From 5.0.0: every schema change ships a `Migration` with a test.
- A manual suspend `Migration(1, 2)` worked in the spike. Without it Room fails loudly (`A migration from 1 to 2 was required but not found`). New columns need `@ColumnInfo(defaultValue = ...)` to match what `ALTER TABLE` produces.
- `AutoMigration` and `MigrationTestHelper` were not exercised: to do at lot L3.

## What is persisted and by whom
| Module | Persists | Notes |
|---|---|---|
| `:data:vnlist` | labels, list entries in the card format, entry-to-label links | Tables `vn`, `ulist`, `label`, `ulist_label` are in the same module |
| `:data:vndetails` | serialised blobs per section with `fetchedAt` and a format version | Only VNs not in the list; evicted by LRU; the ceiling is to fix at lot L3 |
| `:data:vncards` | ranking pages (Search results are not persisted) | Replaces the indicative `:data:rankings`. In lot L2 it has no table: the remote DataSource and the Repository only |
| `:data:session` | The remote `/authinfo` call (lot L2), and the token in DataStore | Token encryption in [security](security-and-privacy.md) |
| `:data:stats` | The remote `/stats` call (lot L2). Its cache is a question of the lot that builds the Statistics screen | |
| `:data:preferences`, `:data:config`, `:data:consent`, `:data:telemetry` | preferences, remote configuration (cache of the fetched flags), consent, anonymous telemetry identifier in DataStore | |
A Repository returns models, never a DTO: the DTOs and field sets of the remote part are `internal` in the `remote` package of their module ([ADR 0022](../decisions/0022-vndb-client-in-two-support-modules.md)).
Status: Recommended. Open at lot L3: blobs against normalised tables for the details (size and read time on VN v4 and v97), and the cache ceiling.

## Synchronisation
Status: Measured (sizes and timings, indicative: PC to API, 527-entry list), Recommended (algorithms), Decided (F5).

| Id | Algorithm |
|---|---|
| F1 first sync | `GET /authinfo`, `GET /ulist_labels?fields=count`, then `POST /ulist` in pages of 100 sorted by `id`. 8 requests, 331 KB uncompressed (61 to 69 KB per page), about 0.8 s in total. |
| F2 incremental | `POST /ulist` sorted by `lastmod` descending. Stop at the first entry whose `lastmod` is strictly lower than the highest known one. No `lastmod` filter exists. |
| F3 deletions | A sweep with `fields=id,lastmod`: 6 requests, 19 KB. Run at every manual refresh, otherwise at most once per 24 hours. |
| F4 triggers | Return to foreground (after at least 5 minutes), pull-to-refresh, after login. No WorkManager and no background sync. |
| F5 edits | Online only, no queue: a direct `PATCH` then the local update. Disabled offline and in read-only mode. |

- Label counters are computed from the local rows because the API over-counts by 1 or 2 (entries whose VN was deleted are not returned).
- Prototype in lot L5: strict stop on `lastmod`, deletion sweep, resume after an interruption.
- The detailed request bodies and edge cases are in [API sync](../api/sync.md), [API client rules](../api/client-rules.md) and [API pitfalls](../api/pitfalls.md). The decisions are in [ADR 0011](../decisions/0011-offline-first-one-way-sync.md), [ADR 0003](../decisions/0003-room-split-across-data-modules.md) and [ADR 0004](../decisions/0004-room-3-with-the-bundled-sqlite-driver.md).

## Cache lifetimes
Status: Decided.

| Data | Lifetime |
|---|---|
| VN details | 24 hours, revalidated when the page opens |
| Characters | 24 hours |
| Releases | 24 to 72 hours, to fix at lot L9 |
| Rankings | 72 hours |
| `/stats` | 72 hours |
| Labels | refreshed at every sync |

Every screen backed by a cache has a targeted pull-to-refresh that forces the refresh of its own data. Offline, the cached copy is shown, and the last ranking page stays available.

## Local sort and filter
Status: Recommended. "My VN list" sorts and filters are 100 % local, in SQL. The server is used only for Search and the rankings.
Eight sorts, ascending or descending: id, title, release date, length, popularity (`votecount`), rating, status, vote. Filters: status, wishlist, blacklist, vote, labels. Length uses `length_minutes ?: length` because `length_minutes` was missing for 61 % of the test list.

## Images
- Coil 3.7.0 with `coil-network-okhttp`, a disk cache, and its own `OkHttpClient`, built by the factory of `:core:network` like those of Ktor and PostHog ([ADR 0016](../decisions/0016-one-okhttpclient-per-library.md)). An `OkHttpClient` given to Coil worked on API 26 and API 36.
- Measured: a second load comes from the disk (0 network calls). Coil does not honour `Cache-Control` by default (an entry 310 days old, past `max-age` of 300 days, was still served from disk). The image host answers `304 Not Modified` to conditional requests.
- Decided: keep the default behaviour. Image URLs contain the image id, so a changed cover has a new URL. Reuse of an image id was never checked; if it exists, the `coil-network-cache-control` artifact is the remedy.
- Memory (emulator, indicative): a three-column grid of 60 thumbnails raised the app's total PSS from 22.3 MB to 29.7 MB on API 26 and from 22.9 MB to 75.6 MB on API 36.1 after scrolling the whole grid. The two figures are not comparable (different Android versions, screens and bitmap handling) and each is a single run.

## Open points
- Blobs against normalised tables, cache ceiling, `MigrationTestHelper` and `AutoMigration`: lot L3.
- Releases lifetime: lot L9.
- Sync prototypes: lot L5.
- Image id reuse: not verified.
- Which values are kept per entry in the card format: lot L3 with L7.
- FTS5: which text is indexed (for example the list filter field), the table design and its synchronisation with the list: lots L3 and L7.
