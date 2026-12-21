# Lot L3 - Tests and acceptance
Purpose: list the tests, the edge cases, the acceptance criteria, the measurements and the gates of the lot.
Status: draft, last reviewed 2026-12-21

## Tests
All tests are JUnit 4 (`org.junit.Test`), run on the JVM with the bundled SQLite driver, and use `runTest` for suspend code. A test of a DAO builds a small database of its own module with `Room.inMemoryDatabaseBuilder<T>().setDriver(BundledSQLiteDriver())` (`ARCH-DATA-5`). Paths are relative to the module, under `src/test/kotlin/org/vndba/<module path>/`.

| Test | File | Verifies | Cites |
|---|---|---|---|
| `VnListDaoTest.ulistLabelIsWithoutRowId` | `data/vnlist/.../VnListDaoTest.kt` | `sqlite_master` holds `WITHOUT ROWID` in the SQL of `ulist_label` | `L3-I7`, `ARCH-DATA-6` |
| `VnListDaoTest.observeCardsReEmitsAfterAWriteToEachTable` | same | with a collector on `observeCards()`, one write to `vn` (a title changes), one to `ulist` (a vote changes) and one to `ulist_label` (a link is added) each give a new emission with the new value | `L3-I8`, `ARCH-DATA-8` |
| `VnListDaoTest.observeLabelsReEmitsAfterAWriteToEachTable` | same | with a collector on `observeLabels()`, a write to `label` and a write to `ulist_label` each give a new emission, with the new count | `L3-I8`, `ARCH-DATA-8` |
| `VnListDaoTest.noRowIsOrphanedAfterDeleteAndClear` | same | after `saveEntries` of the fixture, `deleteEntries` of ids 2 and 5, then `clearList`, every `vn.id` and every `ulist_label.vn_id` has a row in `ulist`, and the four tables are empty at the end | `L3-I9`, `L3-I12` |
| `VnListDaoTest.observeCardsJoinsLabelIdsAndOrdersById` | same | one row per `ulist` row, ordered by `vn_id`, with `label_ids` as comma-separated ids and null for an entry without label | `L3-I10` |
| `VnListDaoTest.deleteEntriesWorksAboveOneChunk` | same | `deleteEntries` with 1,201 ids (three chunks of 500, 500 and 201) removes all of them in one call | `L3-I9` |
| `VnListDaoTest.replaceLabelsKeepsExactlyTheGivenIds` | same | `replaceLabels` with ids 1, 2 then with ids 2, 3 leaves ids 2, 3; with an empty list leaves none | `L3-I12` |
| `VnListDaoTest.highestLastmodAndEntryCount` | same | `highestLastmod()` is the maximum, null on an empty table; `entryCount()` and `entryIds()` follow the rows | `L3-I10` |
| `ReleasedSortKeyTest` | `data/vnlist/.../model/ReleasedSortKeyTest.kt` | the table of the release date key: `FullDate`, `YearAndMonth`, `YearOnly`, `Tba`, `Unrecognised`, null | `L3-I3` |
| `LengthBandTest` | `data/vnlist/.../model/LengthBandTest.kt` | the thresholds 119, 120, 599, 600, 1799, 1800, 2999, 3000 minutes, the category fallback, and null | `L3-I4` |
| `NormaliseKeyTest` | `data/vnlist/.../model/NormaliseKeyTest.kt` | upper case, diacritics (`É`, `é`, `ü`), a kana with a dakuten, a decomposed input (`e` followed by `U+0301`), an empty string | `L3-I6` |
| `TextFilterTest` | `data/vnlist/.../model/TextFilterTest.kt` | the queries of the table "Text filter on the fixture" below | `L3-I6` |
| `VnListFilterTest` | `data/vnlist/.../model/VnListFilterTest.kt` | the filter combinations of the table "Filters on the fixture" below, and the two `init` checks of `VnListCriteria` and `VoteSelection.Range` | `L3-I5` |
| `VnListSelectionTest.everyOfTheSeventyTwoStatesGivesTheGoldenOrder` | `data/vnlist/.../model/VnListSelectionTest.kt` | for the 9 sorts, the 2 directions and F0 to F3: the ids equal the golden list of F0 restricted to the matching ids | `L3-I1` |
| `VnListSelectionTest.nullKeysAreLastInBothDirections` | same | ids 5 and 10 last for the release date, id 4 last for the length, id 7 last for the popularity, id 3 last for the rating, ids 7, 9, 10 last for the status, ids 2 and 7 last for the vote, in both directions | `L3-I2` |
| `VnListSelectionTest.tiesAreBrokenByIdAscending` | same | ids 2, 6, 9 (same `votecount`), ids 2, 9, 10 (same rating), ids 3, 9 (same vote) stay in id order in both directions | `L3-I2` |
| `VnListSelectionTest.releaseDateOrderWithTbaAndNull` | same | ascending: 6, 7, 8, 1, 9, 2, 3, then `TBA` 4, then null 5, 10; descending: 4, 3, 2, 1, 9, 8, 7, 6, 5, 10 | `L3-I3` |
| `VnListSelectionTest.lengthOrderBandThenMinutes` | same | ids 8 (120 minutes) and 3 (150) in band 2; ids 9 (600) and 1 (700) before ids 2 and 10 (no minutes) in band 3, in both directions | `L3-I4` |
| `VnListSelectionTest.derivedKeysOfTheFixture` | same | the table "Derived keys" below: `titleKey`, `originalKey`, `releasedKey`, `lengthBand` and `statusKey` of the ten cards | `L3-I3`, `L3-I4` |
| `VnListSelectionTest.applyCriteriaDoesNotChangeTheReceiver` | same | the receiver list is equal before and after, and the result is a new list; `applyCriteria` and `filterByText` of an empty list return an empty list | `L3-I1` |
| `ReleasedRawTest` | `support/vndbmodel/.../ReleasedRawTest.kt` | `toRaw` gives `TBA`, `0999`, `2022`, `2022-12`, `2022-12-31` for `Tba`, `YearOnly(999)`, `YearOnly(2022)`, `YearAndMonth(2022, 12)`, `FullDate(2022, 12, 31)`, the raw text for `Unrecognised`, and null for null; `Released.parse(x.toRaw())` equals `x` for the five states and null | `L3-I10` |
| `VnListMappersTest` | `data/vnlist/.../VnListMappersTest.kt` | the image mapping with a full image, an image without dimensions, an image with only `sexual`, and no image; the label id parsing (`"11,1,10,1"` gives 1, 10, 11; null gives empty); `toEntities` of an entry with a repeated label id gives one link per distinct id | `L3-I10` |
| `VnListRepositoryLocalTest.anEntryRoundTrips` | `data/vnlist/.../VnListRepositoryLocalTest.kt` | `saveEntries` of a `UlistEntry` then `observeCards().first()` gives the card with the same values; saving it again with other labels replaces the links; an entry whose label id is not in `label` stores its link and `observeLabels()` does not list that id; a call that holds the same id twice keeps the later entry | `L3-I10` |
| `VnListRepositoryLocalTest.labelCountsAreComputedLocally` | same | `saveLabels` with `count = 99` then entries with that label: `observeLabels()` gives the number of links, not 99 | `L3-I11`, `ARCH-DATA-12` |
| `VnListRepositoryLocalTest.saveLabelsReplacesTheSet` | same | the table `label` holds exactly the ids of the last call | `L3-I12` |
| `VnListRepositoryTest.refreshLabelsSavesTheLabelsOfTheAccount`, `refreshLabelsSavesNothingOnAnError` | `data/vnlist/.../VnListRepositoryTest.kt` | `refreshLabels` stores the labels of the fixture, and an HTTP 503 stores nothing and rethrows `NetworkException.Server` | errata E2 |
| `VnListRepositoryTest.refreshAllEntriesSavesEveryPage`, `refreshAllEntriesKeepsThePagesSavedBeforeAnError` | same | `refreshAllEntries` stores the five entries of page 1 and reads page 2; a 503 on page 2 rethrows and keeps the five entries | errata E2 |
| `VnListRepositoryLocalTest.clearListEmptiesFourTables` | same | after `clearList()`, `entryCount()` is 0, `observeCards()` and `observeLabels()` emit empty lists | `L3-I12`, `SEC-6` |
| `VnListRepositoryLocalTest.everyFunctionRunsOnTheIoDispatcher` | same | with a dispatcher that counts its `dispatch` calls given as `io`, each function of the Repository leaves a count of 1 or more | `L3-I18`, `ARCH-STATE-18` |
| `VnListKoinControlTest` | `data/vnlist/.../VnListKoinControlTest.kt` | changed: both controls use `get()`, because `verify()` ignores a class whose constructor is `internal`; a module with `singleOf(::VnListDatabaseDataSource)` and no DAO fails `get<VnListDatabaseDataSource>()`; a module with `singleOf(::VnListRepository)` and no includes fails `get<VnListRepository>()` | `QUAL-2`, `L3-I23` |
| `MigrationMechanismTest.autoMigrationOneToTwoValidates` | `data/vnlist/.../MigrationMechanismTest.kt` | on the test database `MigrationTestDatabase`, a row written at version 1 is still there at version 2 with the default of the new column | `L3-I20` |
| `MigrationMechanismTest.manualMigrationTwoToThreeValidates` | same | a `Migration(2, 3)` that adds one column validates against `3.json` and keeps the rows | `L3-I20` |
| `VnDetailsDaoTest.detailsTablesKeepTheirRowid` | `data/vndetails/.../VnDetailsDaoTest.kt` | the SQL of `vn_details_blob` and of `vn_details_access` does not contain `WITHOUT ROWID` | `L3-I7`, `ARCH-DATA-6` |
| `VnDetailsDaoTest.theCeilingEvictsTheLeastRecentlyAccessed` | same | after 101 `store` calls with increasing times and a ceiling of 100, VN 1 is gone with its blobs and 100 VNs remain | `L3-I14` |
| `VnDetailsDaoTest.theVnJustWrittenIsNeverEvicted` | same | with equal times for all VNs and a ceiling of 2, writing VN 1 after VNs 2 and 3 keeps VN 1, and evicts VN 2 | `L3-I14` |
| `VnDetailsDaoTest.discardKeepsTheAccessRowWhileABlobRemains` | same | `discard` of one of two sections keeps the access row; `discard` of the last one deletes it | `L3-I14` |
| `VnDetailsDaoTest.touchOnAMissingVnCreatesNoRow` | same | `touch` of an unknown VN leaves `vn_details_access` empty | `L3-I15` |
| `VnDetailsDaoTest.aLargeBlobRoundTrips` | same | a body of 5,000,000 bytes is written and read back equal | `L3-I13` |
| `VnDetailsRecordMappersTest` | `data/vndetails/.../database/VnDetailsRecordMappersTest.kt` | for each of the 27 records, `toRecord` then `toModel` gives a model equal to the original, with a fully filled model, a model whose nullable properties are all null, a model whose lists are all empty, and the five states of `Released` and null; the records are encoded and decoded as JSON text between the two conversions | `L3-I13` |
| `VnDetailsBlobCodecTest` | `data/vndetails/.../database/VnDetailsBlobCodecTest.kt` | `decode(encode(text)) == text`; `decode` rejects bytes that are not gzip with an `IOException`; `layoutHash` has 16 lower case hexadecimal characters, is stable, and differs between the three sections | `L3-I13` |
| `GzipTextTest` | `core/common/.../GzipTextTest.kt` | `gunzipText(gzipText(x)) == x` for an empty string, ASCII, CJK and emoji; repetitive text compresses; bytes that are not gzip and a truncated stream throw an `IOException` (errata E6) | `L3-I13` |
| `SerialLayoutTest` | `core/common/.../SerialLayoutTest.kt` | the hash has the requested length in lower case hexadecimal, is stable, and a shorter hash is the prefix of a longer one; a length outside 1 to 64 is rejected; the hash changes when a property is added, renamed, retyped or made nullable, and when a nested class changes; the layout text of a test class (errata E6) | `L3-I13` |
| `VnDetailsRepositoryCacheTest.aDifferentFormatOrHashIsAMiss` | `data/vndetails/.../VnDetailsRepositoryCacheTest.kt` | a row with `format` 0, then a row with another `layout_hash`, gives null and is not deleted | `L3-I13` |
| `VnDetailsRepositoryCacheTest.aHitRefreshesTheAccessTime` | same | with a fixed clock, a hit moves `last_accessed_at` to the new `clock.millis()` and returns `Cached` with `fetchedAt` of the row | `L3-I15` |
| `VnDetailsRepositoryCacheTest.aMissWritesNothing` | same | a read of an absent section leaves both tables unchanged | `L3-I15` |
| `VnDetailsRepositoryCacheTest.aCorruptRowIsAMissDeletedAndReportedOnce` | same | a body that is not gzip, a truncated gzip, a gzip of text that is not JSON, a gzip of a JSON object where an array is expected, and a gzip of a JSON record that lacks a property of the record: each gives null, one `capture` of `CorruptDetailsCacheException`, a deleted row, and no second report on the next read | `L3-I16` |
| `VnDetailsRepositoryCacheTest.aFailureMidwayLeavesTheStoredSectionUnchanged` | same | with a stored section, a `refreshCharacters` whose second page fails with `Malformed`, then one whose second page is a transport error, leave the stored section as it was; a cancellation of the collecting coroutine during page 2 propagates the `CancellationException`, reports nothing and stores nothing | `L3-I17` |
| `VnDetailsRepositoryCacheTest.refreshThenCachedRoundTrips` | same | for the three sections, `refresh*` on the public fixtures of lot L2 (`real-*`), then `cached*`, give equal values and equal `fetchedAt` | `L3-I13`, `L3-I17` |
| `VnDetailsRepositoryCacheTest.anUnknownVnStoresNothing` | same | `refreshDetails` on an empty `results` returns null and writes nothing | `L3-I17` |
| `VnDetailsRepositoryCacheTest.anEmptySectionIsAHit` | same | a VN with no characters stores `[]` and `cachedCharacters` returns an empty list, not null | `L3-I13` |
| `VnDetailsRepositoryCacheTest.everyFunctionRunsOnTheIoDispatcher` | same | the same counting dispatcher as for the list | `L3-I18`, `ARCH-STATE-18` |
| `VnDetailsRepositoryCacheTest.clearDetailsCacheEmptiesBothTables` | same | after `clearDetailsCache()`, both tables are empty | `L3-I14` |
| `VnDetailsKoinControlTest` | `data/vndetails/.../VnDetailsKoinControlTest.kt` | a module with `singleOf(::VnDetailsDatabaseDataSource)` and no DAO fails `get<VnDetailsDatabaseDataSource>()`; a module with `singleOf(::VnDetailsRepository)` and no includes fails `get<VnDetailsRepository>()` | `QUAL-2`, `L3-I23` |
| `VnDetailsRepositoryTest` | `data/vndetails/.../VnDetailsRepositoryTest.kt` | changed: the Repository is built with the new constructor (a `VnDetailsDatabaseDataSource` over an in-memory database, a fixed clock, the counting dispatcher and a recording `ErrorReporter`); the three L2 functions behave as before | `L2-I16` |
| `AppDatabaseSchemaTest` | `app/.../AppDatabaseSchemaTest.kt` | `APP_DATABASE_VERSION` is 1, `app/schemas/org.vndba.app.AppDatabase/1.json` exists and is the only file of that folder, its `version` is 1, its tables are exactly `vn`, `ulist`, `label`, `ulist_label`, `vn_details_blob`, `vn_details_access`, and the SQL of `ulist_label` has `WITHOUT ROWID` | `L3-I19`, `ARCH-DATA-10` |
| `AppModuleTest` | `app/.../AppModuleTest.kt` | changed: the two fake DAOs, `everythingThatTheAppModuleDeclaresResolves` and `theAppModuleVerifies` still pass, and `Clock` resolves | `ARCH-DATA-4` |
| `ArchitectureTest` | `app/.../architecture/ArchitectureTest.kt` | the existing tests keep passing: the entities and DAOs are public and in `:data` (tests 3 and 5), listed in the `@Database` (test 4), each `:data` module has a Repository and a DataSource (test 12), `Dispatchers.IO` appears only in `AppDispatchers.kt` (test 13). Three tests are added, numbered 18 to 20 by the comments `// Test N` of `ArchitectureTest.kt` and listed under these numbers in [dependency rules](../../architecture/dependency-rules.md): `noReadQueryUsesSelectStar` (test 18) fails on any `@Query` string of a `:data` module that matches the regular expression `(?i)(?:\bselect\s+(?:distinct\s+)?\|,\s*)(?:\w+\.)?\*` (errata E1); `dataSourcesAreInternalAndNamedAfterTheirSource` (test 19) fails on a class whose name ends with `DataSource` when it is not `internal`, or when its name does not end with `RemoteDataSource`, `DatabaseDataSource` or `DataStoreDataSource` after a prefix of at least one character; `dataSourcesDoNotShareFormats` (test 20) fails on a file of a class named `*DatabaseDataSource` that imports a name whose package contains `.remote` or whose simple name ends with `Dto`, and on a file of a class named `*RemoteDataSource` that imports a name whose simple name ends with `Entity`, `Row` or `Record` | `L3-I22`, `L3-I23`, `L3-I24`, `ARCH-DEP-7`, `ARCH-MOD-4`, ARCH-MOD-12, ARCH-DATA-15, ARCH-DATA-16, `ARCH-STATE-18` |
| `ArchitectureRulesViolationsTest` | `app/.../architecture/ArchitectureRulesViolationsTest.kt` | three samples are added to the existing ones (gate G5, helper `sample`): `aSelectStarQueryFails` (a DAO with `@Query("SELECT * FROM vn")`), `aPublicOrMisnamedDataSourceFails` (a public `VnListDataSource`, and an `internal` `VnListLocalDataSource`), `aDataSourceThatImportsTheOtherFormatFails` (a `*DatabaseDataSource` that imports a DTO, and a `*RemoteDataSource` that imports an entity); each sample makes its rule report one violation, and the correct sample of each rule reports none | `L3-I22`, `L3-I23`, `L3-I24` |
| `DtoNullabilityTest` | one per module that owns a DTO: `:data:session`, `:data:stats`, `:data:vncards`, `:data:vndetails`, `:data:vnlist`, `:support:vndbmodel`, `:support:vndbclient` | each DTO decodes a fixture in which every property that the official documentation allows to be null is `null`, and in which every array element that the documentation allows to be null is `null` | `L3-I21`, `API-PIT-2` |
| `DtoNullabilityDocumentTest` | `app/.../architecture/DtoNullabilityDocumentTest.kt` | with Konsist, every property of every `@Serializable` class of a `remote` package and of the two shared DTO files appears in the table of `docs/api/dto-nullability.md`, and no row has the verdict `mismatch` | `L3-I21` |

### The fixture of the 72 states
Ten cards, built in the tests with `added = lastmod = Instant.ofEpochSecond(id)`, `olang = null`, `lengthVotes = null`, `voted = null`, `notes = null`, `image = null`, and the values below. `labelIds` are sorted. `É` is `U+00C9` and `é` is `U+00E9`.

| id | title | alttitle | released | length | lengthMinutes | rating | votecount | vote | labelIds |
|---|---|---|---|---|---|---|---|---|---|
| 1 | `Éclat` | null | `2022-12-31` | 3 | 700 | 82.0 | 100 | 90 | 2, 10 |
| 2 | `eclair` | `エクレア` | `2022-12` | 3 | null | 75.0 | 300 | null | 1, 11 |
| 3 | `Alpha` | `アルファ` | `2022` | 2 | 150 | null | 0 | 80 | 4, 11 |
| 4 | `beta` | `" "` (one space) | `TBA` | null | null | 60.0 | 50 | 85 | 2, 5 |
| 5 | `Gamma` | `ガンマ` | null | 5 | 3600 | 90.0 | 900 | 100 | 2, 10, 11 |
| 6 | `ZETA` | `ゼータ` | `2019-05-17` | 1 | 60 | 70.0 | 300 | 70 | 3 |
| 7 | `Delta` | `デルタ` | `2019-05` | 4 | 2000 | 88.0 | null | null | 6 |
| 8 | `épsilon` | `イプシロン` | `2019` | 2 | 120 | 66.5 | 5 | 89 | 1, 5, 10 |
| 9 | `Eta` | `エタ` | `2022-12-31` | 3 | 600 | 75.0 | 300 | 80 | none |
| 10 | `Theta` | `テータ` | `unknown-date` | 3 | null | 75.0 | 20 | 10 | 11 |

Derived keys, asserted by `VnListSelectionTest.derivedKeysOfTheFixture`:
| id | `titleKey` | `originalKey` | `releasedKey` | `lengthBand` | `statusKey` |
|---|---|---|---|---|---|
| 1 | `eclat` | `eclat` | 20221231 | 3 | 2 |
| 2 | `eclair` | `エクレア` | 20221299 | 3 | 1 |
| 3 | `alpha` | `アルファ` | 20229999 | 2 | 4 |
| 4 | `beta` | `beta` | 100000000 | null | 2 |
| 5 | `gamma` | `ガンマ` | null | 5 | 2 |
| 6 | `zeta` | `ゼータ` | 20190517 | 1 | 3 |
| 7 | `delta` | `デルタ` | 20190599 | 4 | null |
| 8 | `epsilon` | `イプシロン` | 20199999 | 2 | 1 |
| 9 | `eta` | `エタ` | 20221231 | 3 | null |
| 10 | `theta` | `テータ` | null | 3 | null |

The four filter combinations and the ids that they keep:
| Filter | Criteria (besides sort and direction) | Ids kept |
|---|---|---|
| F0 | none | 1 to 10 |
| F1 | `status = Finished` | 1, 4, 5 |
| F2 | `wishlist = Wishlist`, `votes = {AnyVote}` | 4, 8 |
| F3 | `customLabelIds = {10, 11}`, `votes = {Range(80, 89), NoVote}` | 2, 3, 8 |

The golden order of F0, computed by an independent script (rules of [behaviour](behaviour.md#specification), written separately from the Kotlin code, see [references](references.md#prototypes-and-measurements)). The expected ids for F1 to F3 are the golden list with the ids that are not kept removed, in the same order.
| Sort | Ascending | Descending |
|---|---|---|
| `Id` | 1, 2, 3, 4, 5, 6, 7, 8, 9, 10 | 10, 9, 8, 7, 6, 5, 4, 3, 2, 1 |
| `TitleRomanized` | 3, 4, 7, 2, 1, 8, 9, 5, 10, 6 | 6, 10, 5, 9, 8, 1, 2, 7, 4, 3 |
| `TitleOriginal` | 4, 1, 3, 8, 2, 9, 5, 6, 10, 7 | 7, 10, 6, 5, 9, 2, 8, 3, 1, 4 |
| `ReleaseDate` | 6, 7, 8, 1, 9, 2, 3, 4, 5, 10 | 4, 3, 2, 1, 9, 8, 7, 6, 5, 10 |
| `Length` | 6, 8, 3, 9, 1, 2, 10, 7, 5, 4 | 5, 7, 1, 9, 2, 10, 3, 8, 6, 4 |
| `Popularity` | 3, 8, 10, 4, 1, 2, 6, 9, 5, 7 | 5, 2, 6, 9, 1, 4, 10, 8, 3, 7 |
| `Rating` | 4, 8, 6, 2, 9, 10, 1, 7, 5, 3 | 5, 7, 1, 2, 9, 10, 6, 8, 4, 3 |
| `Status` | 2, 8, 1, 4, 5, 6, 3, 7, 9, 10 | 3, 6, 1, 4, 5, 2, 8, 7, 9, 10 |
| `Vote` | 10, 6, 3, 9, 4, 8, 1, 5, 2, 7 | 5, 1, 8, 4, 3, 9, 6, 10, 2, 7 |

For example, `Rating` descending with F3 gives 2, 8, 3: the golden list 5, 7, 1, 2, 9, 10, 6, 8, 4, 3 reduced to the ids 2, 3, 8, in that order.

### Filters on the fixture
| Criteria | Ids kept |
|---|---|
| `status = Playing` | 2, 8 |
| `status = Finished` | 1, 4, 5 |
| `status = Stalled` | 6 |
| `status = Dropped` | 3 |
| `wishlist = Wishlist` | 4, 8 |
| `wishlist = Blacklist` | 7 |
| `votes = {NoVote}` | 2, 7 |
| `votes = {AnyVote, NoVote}` | 1 to 10 |
| `votes = {Range(80, 89)}` | 3, 4, 8, 9 |
| `votes = {Range(90, 100)}` | 1, 5 |
| `votes = {Range(10, 10)}` | 10 |
| `customLabelIds = {10}` | 1, 5, 8 |
| `customLabelIds = {11}` | 2, 3, 5, 10 |
| `customLabelIds = {10, 11}` | 1, 2, 3, 5, 8, 10 |
| `status = Finished`, `customLabelIds = {10}` | 1, 5 |
| `status = Playing`, `wishlist = Wishlist` | 8 |
| empty criteria | 1 to 10 |

### Text filter on the fixture
The receiver is the ten cards in id order.
| Text | Ids kept | Why |
|---|---|---|
| `ECLA` | 1, 2 | case is ignored (`eclat`, `eclair`) |
| `É` | 1, 2, 4, 6, 7, 8, 9, 10 | the query becomes `e`; the keys without an `e` (3, 5) are out |
| `エ` | 2, 9 | a CJK substring of the alternate title |
| `ルタ` | 7 | a substring in the middle of `デルタ` |
| `ガ` | 5 | the dakuten is kept |
| `カ` | none | `カ` is not `ガ` |
| `etaエ` | none | no match across the title and the alternate title |
| `  Alpha  ` | 3 | the query is trimmed |
| `   ` | 1 to 10, the receiver itself | an empty filter returns the same list |
| `zzz` | none | no match |

## Edge cases
| Case | Expected behaviour | Test |
|---|---|---|
| Empty list | `applyCriteria` and `filterByText` return an empty list; `highestLastmod()` is null | `VnListSelectionTest.applyCriteriaDoesNotChangeTheReceiver`, `VnListDaoTest.highestLastmodAndEntryCount` |
| One entry, no label | `labelIds` is empty, `label_ids` is null | `VnListDaoTest.observeCardsJoinsLabelIdsAndOrdersById` |
| 1,201 ids to delete | three chunks, all removed | `VnListDaoTest.deleteEntriesWorksAboveOneChunk` |
| Label id in an entry, absent from `label` | the link is stored, `observeLabels()` does not list it | `VnListRepositoryLocalTest.anEntryRoundTrips` |
| Same id twice in one `saveEntries` | the later entry wins | `VnListRepositoryLocalTest.anEntryRoundTrips` |
| `saveLabels(emptyList())` | `label` is emptied | `VnListDaoTest.replaceLabelsKeepsExactlyTheGivenIds` |
| `lengthMinutes` 119, 120 | band 1, band 2 | `LengthBandTest` |
| `lengthMinutes` 599, 600 | band 2, band 3 | `LengthBandTest` |
| `lengthMinutes` 1799, 1800 | band 3, band 4 | `LengthBandTest` |
| `lengthMinutes` 2999, 3000 | band 4, band 5 | `LengthBandTest` |
| No minutes, `length` 3 | band 3 | `LengthBandTest` |
| No minutes, no `length` | band null, last in both directions | `VnListSelectionTest.nullKeysAreLastInBothDirections` |
| `released` `2022-13` or `unknown-date` | `Unrecognised`, key null, last | `ReleasedSortKeyTest` |
| `released` null or blank | `Released.parse` gives null, key null | `ReleasedSortKeyTest` |
| `VoteSelection.Range(9, 20)`, `Range(10, 101)`, `Range(50, 40)` | `IllegalArgumentException` | `VnListFilterTest` |
| `Range(10, 10)`, `Range(100, 100)` | valid | `VnListFilterTest` |
| `customLabelIds` holding 9 | `IllegalArgumentException`; 10 is valid | `VnListFilterTest` |
| Query with only spaces | empty filter, the receiver itself | `TextFilterTest` |
| Alternate title blank | `alternateKey` null, `originalKey` equals `titleKey` | `VnListSelectionTest.derivedKeysOfTheFixture` |
| Decomposed input `e` + `U+0301` | equals `e` after `normaliseKey` | `NormaliseKeyTest` |
| 100 VNs in the cache, a 101st written | the least recently accessed is evicted, 100 remain | `VnDetailsDaoTest.theCeilingEvictsTheLeastRecentlyAccessed` |
| Equal access times | the lower `vn_id` goes first, and the VN just written never goes | `VnDetailsDaoTest.theVnJustWrittenIsNeverEvicted` |
| Blob of 5,000,000 bytes | round-trips | `VnDetailsDaoTest.aLargeBlobRoundTrips` |
| `format` 0 or another `layout_hash` | miss, row kept | `VnDetailsRepositoryCacheTest.aDifferentFormatOrHashIsAMiss` |
| Not gzip, truncated gzip, text that is not JSON, wrong JSON shape, a record that lacks a property | miss, row deleted, one report | `VnDetailsRepositoryCacheTest.aCorruptRowIsAMissDeletedAndReportedOnce` |
| Empty section `[]` | hit with an empty list | `VnDetailsRepositoryCacheTest.anEmptySectionIsAHit` |
| `refreshDetails` for an unknown VN | null, nothing stored, an existing row kept | `VnDetailsRepositoryCacheTest.anUnknownVnStoresNothing` |
| Page 2 of the characters fails | the stored section is unchanged | `VnDetailsRepositoryCacheTest.aFailureMidwayLeavesTheStoredSectionUnchanged` |
| Cancellation during a refresh | the `CancellationException` propagates, nothing is reported, nothing is stored | `VnDetailsRepositoryCacheTest.aFailureMidwayLeavesTheStoredSectionUnchanged` |
| `sex` is `["m", null]` or `[null, "b"]` | the character decodes, the positions are kept | `DtoNullabilityTest` of `:data:vndetails` |

## Acceptance criteria
1. The gates pass in three separate invocations, in this order: `./gradlew spotlessCheck detekt checkModuleGraph`, then `./gradlew clean`, then `./gradlew --no-build-cache checkComposeStability --strict test assembleDebug`. `clean` never shares an invocation with `spotlessCheck`.
2. `VnListSelectionTest.everyOfTheSeventyTwoStatesGivesTheGoldenOrder` runs 72 assertions and passes.
3. The reactivity tests of `observeCards()` and `observeLabels()` pass, one assertion per observed table.
4. `AppDatabaseSchemaTest` passes with `APP_DATABASE_VERSION` equal to 1, and `app/schemas/org.vndba.app.AppDatabase/` holds `1.json` only, regenerated by the build.
5. `MigrationMechanismTest` passes both tests, and `data/vnlist/schemas/org.vndba.data.vnlist.MigrationTestDatabase/` holds `1.json`, `2.json` and `3.json`.
6. No test asserts on elapsed time (`TEST-11`, errata E3). The measurements M1 to M5 below are replayed by hand on the emulator when the code that they measure changes: lot L7 replays M1 to M4 and lot L8 replays M5.
7. `docs/api/dto-nullability.md` has one row per DTO property, every row has the verdict `ok`, and `DtoNullabilityDocumentTest` passes.
8. A search for the word `Sample` in `data/` and `app/src/main` finds no class of the skeleton: `SampleVnEntity`, `SampleLabelEntity`, `SampleVnLabelEntity` and `SampleTestDatabase` are gone.
9. The ADR `docs/decisions/0024-local-sorting-and-filtering-and-the-details-cache.md` exists and its row is in `docs/decisions/README.md`.
10. After `adb -s emulator-5554 shell pm clear org.vndba.app` (pinned to the emulator, never run on the physical phone), a debug build starts on that emulator and shows no crash at launch.

## Measurements
Method for M1 to M5: on the emulator, pinned with `-s emulator-5554` (or on a device), 30 warm-up runs then 100 measured runs, median and p95 in milliseconds, written "emulator, indicative"; the data is synthetic, 3,000 cards of 13 values (M1 to M4) or the shapes of the public VN `v487` (M5). They are replayed by hand each time the code that they measure changes, and the code that runs them is not committed (as for the prototypes). No unit test asserts on elapsed time, because a time on a shared machine is not deterministic (`TEST-11`, errata E3). The alert level is the former JVM threshold, at least five times the p95 measured by the prototypes ([references](references.md#prototypes-and-measurements)): a replay above it is reported to the owner. The figures of the prototypes were taken on a JVM, not on an emulator.
| Measurement | Method | Alert level (the former JVM threshold) | Replayed by |
|---|---|---|---|
| M1 Map 3,000 `VnListRow` to `VnListCard` (keys included) | rows built in memory | p95 above 20 ms (prototype: median 1.4, p95 2.1) | lot L7 |
| M2 `applyCriteria` on 3,000 cards, the 18 sort states of F0 pooled | the cards built in memory | p95 above 15 ms (prototype: median 0.57, p95 0.93) | lot L7 |
| M3 `filterByText` with the three-letter query `ka` on 3,000 cards | the cards built in memory | p95 above 5 ms (prototype: median 0.09, p95 0.33) | lot L7 |
| M4 First emission of `observeCards()` for 3,000 entries on an in-memory database | through `VnListRepository` | p95 above 100 ms (prototype: read 5.5 median, 6.7 p95, plus M1) | lot L7 |
| M5 `writeCharacters` and `readCharacters` of a VN with 80 characters, through `VnDetailsDatabaseDataSource` (model to record to JSON text to gzip to row, and back) | the models decoded from the public fixture of lot L2 enlarged to 80 elements | p95 above 100 ms for each of the two operations (prototype, on the raw JSON of 312 KB without the conversions to and from records: write p95 14.4, read p95 8.1) | lot L8 |

## Gates
| Gate | Check | Fallback |
|---|---|---|
| Not applicable: lot L3 has no gate of its own ([lots](../../process/lots.md)) | The repository gates of the acceptance criterion 1 run before every pull request | none |
