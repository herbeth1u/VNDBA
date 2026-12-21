# Lot L3 - Contracts
Purpose: define exactly what lot L3 consumes and what it exposes, so that later lots depend on these names and on nothing else.
Status: draft, last reviewed 2026-12-21

## Consumes
| Source lot | Contract used | Where it is defined |
|---|---|---|
| L0 | The convention plugins `vndba.jvm.library` and `vndba.quality`, the version catalog, the task `checkModuleGraph`, the Konsist rules of `:app` (tests 3 to 5, 12 and 13 of the architecture tests) | [L0](../L0.md) |
| LA | `ErrorReporter` of `:core:logging`: `suspend fun capture(throwable: Throwable)`, never throws. `AppInfo.isDebug` of `:core:info`. `AppDispatchers` of `:core:common`: `io` and `default` | [LA](../LA.md) |
| L2 | `VnId`, `Released` (`Tba`, `YearOnly`, `YearAndMonth`, `FullDate`, `Unrecognised`, `Released.parse`), `VnImage`, `ImageSize`, `DisplayTitles`, `Page` and `nullIfBlank` of `:support:vndbmodel` | [L2 contracts](../L2/contracts.md#exposes) |
| L2 | `UlistEntry`, `UlistEntryLabel`, `UlistVn`, `UlistLabel`, `UlistSweepEntry` of `:data:vnlist`, and the remote functions of `VnListRepository` (`fetchLabels`, `entryPages`, `recentEntryPages`, `sweepPages`); L3 keeps `recentEntryPages` and `sweepPages` unchanged, and makes `fetchLabels` and `entryPages` internal behind `refreshLabels` and `refreshAllEntries` (errata E2) | [L2 contracts](../L2/contracts.md#exposes) |
| L2 | `VnDetailsRepository.fetchDetails`, `characterPages` and `releasePages`, which L3 calls and makes `internal` (errata E5); the models of `model/VnDetailsModels.kt` (`VnDetails` and its parts, `VnCharacter` and its parts, `VnRelease` and its parts); `VnImage`, `ImageSize`, `VnTitle` and `Page(items, hasMore)` of `:support:vndbmodel`. The internal `VnDetailsRemoteDataSource`, the DTOs and the field sets are not touched | [L2 contracts](../L2/contracts.md#exposes) |
| ADR 0003, ADR 0004 | Entities and DAOs in the `:data` modules, the one `@Database` in `:app`; Room 3 with the bundled SQLite driver | [ADR 0003](../../decisions/0003-room-split-across-data-modules.md), [ADR 0004](../../decisions/0004-room-3-with-the-bundled-sqlite-driver.md) |

## Exposes
Every block gives the module, the file path from the repository root, the exact code, then the guarantees. Visibility is public unless the code says `internal` or `private`. A property or a function that is not in the code does not exist. Column names are in snake case through `@ColumnInfo(name = ...)`; a Kotlin property keeps its camel case name.

### 1. The database in :app
Package `org.vndba.app`. File `app/src/main/kotlin/org/vndba/app/AppDatabase.kt`. The file `SampleEntities.kt` of `:data:vnlist` is deleted and the three `Sample*Entity` classes no longer exist.
```kotlin
/** The schema version. It stays 1 until the release 5.0.0 (ARCH-DATA-10, Q8). */
const val APP_DATABASE_VERSION: Int = 1

@Database(
    entities = [
        VnEntity::class,
        UlistEntity::class,
        LabelEntity::class,
        UlistLabelEntity::class,
        VnDetailsBlobEntity::class,
        VnDetailsAccessEntity::class,
    ],
    version = APP_DATABASE_VERSION,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun vnListDao(): VnListDao
    abstract fun vnDetailsDao(): VnDetailsDao
}

fun buildAppDatabase(
    context: Context,
    isDebug: Boolean,
    queryContext: CoroutineContext,
): AppDatabase
```
Guarantees:
1. `buildAppDatabase` calls `Room.databaseBuilder<AppDatabase>(context, "vndba.db")`, `setDriver(BundledSQLiteDriver())`, `setQueryCoroutineContext(queryContext)`, and `fallbackToDestructiveMigration(dropAllTables = true)` only when `isDebug` is true. A release build never recreates the database by itself (`ARCH-DATA-10`). The fallback acts only when the stored version differs from `APP_DATABASE_VERSION`, so it does nothing before 5.0.0.
2. `APP_DATABASE_VERSION` is 1 in every pull request of this lot, and in every change of the schema before 5.0.0 (Q8). The file `app/schemas/org.vndba.app.AppDatabase/1.json` is overwritten by the build each time an entity changes, and is never written by hand. No `2.json` and no `3.json` exist for `AppDatabase`. The migration mechanism of step 9 stays for the first schema change after 5.0.0.
3. Room 3.0.3 does not recreate a database file whose version is 1 and whose identity hash differs from the one of the code: opening it throws `IllegalStateException` ("Room cannot verify the data integrity"). Before 5.0.0 the developer clears the application data of the emulator after a schema change (`adb -s emulator-5554 shell pm clear org.vndba.app`; never on the physical phone). No code of the application deletes the file.
4. `databaseModule` provides `AppDatabase` with `buildAppDatabase(androidContext(), get<AppInfo>().isDebug, get<AppDispatchers>().io)`, then `VnListDao` and `VnDetailsDao` from it. `appStateModule` adds `single<Clock> { Clock.systemUTC() }` with `java.time.Clock`.
5. `:app` declares `implementation(projects.data.vndetails)`, because the entities of that module are listed in `@Database` (`ARCH-DEP-7`). This reverses, for this one module, the absence of a declared edge recorded in errata E14 of lot L2. `:app` still includes none of the data Koin modules: the feature lots do.

### 2. Entities, rows and DAO of :data:vnlist
Package `org.vndba.data.vnlist`. Directory `data/vnlist/src/main/kotlin/org/vndba/data/vnlist/`. Entities, rows and the DAO are public and never `internal` (architecture tests 3 to 5).

File `VnListEntities.kt`.
```kotlin
/** One visual novel of the list: every scalar value of the field set LIST_CARD. The `titles` list is not stored. */
@Entity(tableName = "vn")
data class VnEntity(
    @PrimaryKey val id: Int,
    val title: String,
    val alttitle: String?,
    val olang: String?,
    @ColumnInfo(name = "image_thumbnail") val imageThumbnail: String?,
    @ColumnInfo(name = "image_width") val imageWidth: Int?,
    @ColumnInfo(name = "image_height") val imageHeight: Int?,
    @ColumnInfo(name = "image_sexual") val imageSexual: Double?,
    @ColumnInfo(name = "image_violence") val imageViolence: Double?,
    val released: String?,
    val length: Int?,
    @ColumnInfo(name = "length_minutes") val lengthMinutes: Int?,
    @ColumnInfo(name = "length_votes") val lengthVotes: Int?,
    val rating: Double?,
    val votecount: Int?,
)

/** The state of the entry: what the user wrote. Instants are epoch seconds. */
@Entity(tableName = "ulist")
data class UlistEntity(
    @PrimaryKey @ColumnInfo(name = "vn_id") val vnId: Int,
    val added: Long,
    val lastmod: Long,
    val voted: Long?,
    val vote: Int?,
    val notes: String?,
)

@Entity(tableName = "label")
data class LabelEntity(
    @PrimaryKey val id: Int,
    @ColumnInfo(name = "is_private") val isPrivate: Boolean,
    val label: String,
)

/** A pure junction table (`ARCH-DATA-6`). It has no foreign key: the deletes of the DAO keep it consistent. */
@Entity(
    tableName = "ulist_label",
    primaryKeys = ["vn_id", "label_id"],
    indices = [Index("label_id")],
    withoutRowId = true,
)
data class UlistLabelEntity(
    @ColumnInfo(name = "vn_id") val vnId: Int,
    @ColumnInfo(name = "label_id") val labelId: Int,
)
```
File `VnListRows.kt`.
```kotlin
/** One line of the list: the join of `ulist` and `vn`, with the label ids of the entry joined by commas. */
data class VnListRow(
    val id: Int,
    val title: String,
    val alttitle: String?,
    val olang: String?,
    @ColumnInfo(name = "image_thumbnail") val imageThumbnail: String?,
    @ColumnInfo(name = "image_width") val imageWidth: Int?,
    @ColumnInfo(name = "image_height") val imageHeight: Int?,
    @ColumnInfo(name = "image_sexual") val imageSexual: Double?,
    @ColumnInfo(name = "image_violence") val imageViolence: Double?,
    val released: String?,
    val length: Int?,
    @ColumnInfo(name = "length_minutes") val lengthMinutes: Int?,
    @ColumnInfo(name = "length_votes") val lengthVotes: Int?,
    val rating: Double?,
    val votecount: Int?,
    val vote: Int?,
    val voted: Long?,
    val added: Long,
    val lastmod: Long,
    val notes: String?,
    @ColumnInfo(name = "label_ids") val labelIds: String?,
)

data class LabelRow(
    val id: Int,
    @ColumnInfo(name = "is_private") val isPrivate: Boolean,
    val label: String,
    @ColumnInfo(name = "entry_count") val entryCount: Int,
)
```
File `VnListDao.kt`.
```kotlin
/** The number of ids in one `IN (...)` list of a delete. */
internal const val DELETE_CHUNK_SIZE: Int = 500

@Dao
interface VnListDao {
    @Upsert suspend fun upsertVns(vns: List<VnEntity>)
    @Upsert suspend fun upsertUlist(entries: List<UlistEntity>)
    @Upsert suspend fun upsertLabels(labels: List<LabelEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertUlistLabels(links: List<UlistLabelEntity>)

    @Query("DELETE FROM ulist_label WHERE vn_id IN (:vnIds)") suspend fun deleteUlistLabelsOf(vnIds: List<Int>)
    @Query("DELETE FROM ulist WHERE vn_id IN (:vnIds)") suspend fun deleteUlistOf(vnIds: List<Int>)
    @Query("DELETE FROM vn WHERE id IN (:vnIds)") suspend fun deleteVnsOf(vnIds: List<Int>)
    @Query("DELETE FROM label WHERE id NOT IN (:ids)") suspend fun deleteLabelsNotIn(ids: List<Int>)
    @Query("DELETE FROM label") suspend fun deleteAllLabels()
    @Query("DELETE FROM ulist_label") suspend fun deleteAllUlistLabels()
    @Query("DELETE FROM ulist") suspend fun deleteAllUlist()
    @Query("DELETE FROM vn") suspend fun deleteAllVns()

    @Query("SELECT vn_id FROM ulist ORDER BY vn_id") suspend fun entryIds(): List<Int>
    @Query("SELECT MAX(lastmod) FROM ulist") suspend fun highestLastmod(): Long?
    @Query("SELECT COUNT(*) FROM ulist") suspend fun entryCount(): Int

    @Query(
        """
        SELECT v.id AS id, v.title AS title, v.alttitle AS alttitle, v.olang AS olang,
               v.image_thumbnail AS image_thumbnail, v.image_width AS image_width, v.image_height AS image_height,
               v.image_sexual AS image_sexual, v.image_violence AS image_violence, v.released AS released,
               v.length AS length, v.length_minutes AS length_minutes, v.length_votes AS length_votes,
               v.rating AS rating, v.votecount AS votecount,
               u.vote AS vote, u.voted AS voted, u.added AS added, u.lastmod AS lastmod, u.notes AS notes,
               (SELECT group_concat(ul.label_id) FROM ulist_label ul WHERE ul.vn_id = u.vn_id) AS label_ids
        FROM ulist u JOIN vn v ON v.id = u.vn_id
        ORDER BY u.vn_id
        """,
    )
    fun observeCards(): Flow<List<VnListRow>>

    @Query(
        """
        SELECT l.id AS id, l.is_private AS is_private, l.label AS label,
               (SELECT COUNT(*) FROM ulist_label ul WHERE ul.label_id = l.id) AS entry_count
        FROM label l
        ORDER BY l.id
        """,
    )
    fun observeLabels(): Flow<List<LabelRow>>

    /** Replaces the label links of every entry of [entries], then writes the rows. One transaction. */
    @Transaction
    suspend fun saveEntries(vns: List<VnEntity>, entries: List<UlistEntity>, links: List<UlistLabelEntity>) {
        upsertVns(vns)
        upsertUlist(entries)
        entries.map { it.vnId }.chunked(DELETE_CHUNK_SIZE).forEach { deleteUlistLabelsOf(it) }
        insertUlistLabels(links)
    }

    /** Removes the entries, their VN rows and their label links. One transaction. */
    @Transaction
    suspend fun deleteEntries(vnIds: List<Int>) {
        vnIds.chunked(DELETE_CHUNK_SIZE).forEach {
            deleteUlistLabelsOf(it)
            deleteUlistOf(it)
            deleteVnsOf(it)
        }
    }

    /** After the call, the table `label` holds exactly [labels]. One transaction. */
    @Transaction
    suspend fun replaceLabels(labels: List<LabelEntity>) {
        if (labels.isEmpty()) {
            deleteAllLabels()
        } else {
            upsertLabels(labels)
            deleteLabelsNotIn(labels.map { it.id })
        }
    }

    /** Empties the four tables. One transaction. */
    @Transaction
    suspend fun clearList() {
        deleteAllUlistLabels()
        deleteAllUlist()
        deleteAllVns()
        deleteAllLabels()
    }
}
```
Guarantees:
1. The DAO references only the four tables of its module (`ARCH-DEP-6`). Every read lists its columns: no query of this lot uses `SELECT *` (Q10, `L3-I22`). It has no `@RawQuery`: Room observes the tables that each `@Query` names, subqueries included, so `observeCards` re-emits after a write to `vn`, `ulist` or `ulist_label`, and `observeLabels` after a write to `label` or `ulist_label`.
2. `observeCards` returns one row per row of `ulist`, ordered by `vn_id` ascending. An entry whose `vn` row is missing is not returned (inner join). `saveEntries` always writes both rows, so this state does not occur through the DAO.
3. `observeCards` and `observeLabels` give a new list on every emission. They never emit while a transaction is open and uncommitted.
4. `ulist_label` is `WITHOUT ROWID` with the primary key `(vn_id, label_id)` and a secondary index on `label_id`.
5. `deleteLabelsNotIn` is never called with an empty list: `replaceLabels` handles the empty case.

### 3. Models and pure functions of :data:vnlist
Package `org.vndba.data.vnlist.model`. Directory `data/vnlist/src/main/kotlin/org/vndba/data/vnlist/model/`. A model has no Room or serialization annotation (`L2-I16`). The functions of this block are synchronous, have no side effect and use no Android class.

File `VnListModels.kt`.
```kotlin
/** One entry of the list as the list screen shows and sorts it. */
data class VnListCard(
    val id: VnId,
    val title: String,
    val alttitle: String?,
    val olang: String?,
    val image: VnImage?,
    val released: Released?,
    val length: Int?,
    val lengthMinutes: Int?,
    val lengthVotes: Int?,
    val rating: Double?,
    val votecount: Int?,
    val vote: Int?,
    val voted: Instant?,
    val added: Instant,
    val lastmod: Instant,
    val notes: String?,
    val labelIds: List<Int>,
) {
    val displayTitles: DisplayTitles get() = DisplayTitles.of(title, alttitle)

    internal val titleKey: String = normaliseKey(title)
    internal val alternateKey: String? = alttitle.nullIfBlank()?.let(::normaliseKey)
    internal val originalKey: String = alternateKey ?: titleKey
    internal val releasedKey: Long? = releasedSortKey(released)
    internal val lengthBand: Int? = lengthBand(length, lengthMinutes)
    internal val statusKey: Int? = labelIds.filter { it in 1..4 }.minOrNull()
}

/** A label with the number of entries that carry it, computed from the local rows (ARCH-DATA-12). */
data class VnLabel(
    val id: Int,
    val isPrivate: Boolean,
    val label: String,
    val count: Int,
)
```
File `VnListCriteria.kt`.
```kotlin
enum class VnListSort { Id, TitleRomanized, TitleOriginal, ReleaseDate, Length, Popularity, Rating, Status, Vote }

enum class SortDirection { Ascending, Descending }

/** The four status labels (`API-PIT-26`: ids below 10 are the same for every user). */
enum class VnListStatus(val labelId: Int) { Playing(1), Finished(2), Stalled(3), Dropped(4) }

enum class WishlistGroup(val labelId: Int) { Wishlist(5), Blacklist(6) }

sealed interface VoteSelection {
    /** The entry has a vote. */
    data object AnyVote : VoteSelection

    /** The entry has no vote. */
    data object NoVote : VoteSelection

    /** The raw vote, 10 to 100, is between [min] and [max], both included. */
    data class Range(val min: Int, val max: Int) : VoteSelection {
        init {
            require(min in 10..100 && max in min..100) { "A vote range is within 10..100 and min <= max, was $min..$max" }
        }
    }
}

data class VnListCriteria(
    val sort: VnListSort = VnListSort.Id,
    val direction: SortDirection = SortDirection.Ascending,
    val status: VnListStatus? = null,
    val wishlist: WishlistGroup? = null,
    val votes: Set<VoteSelection> = emptySet(),
    val customLabelIds: Set<Int> = emptySet(),
) {
    init {
        require(customLabelIds.all { it >= 10 }) { "A custom label id is 10 or more (API-PIT-27)" }
    }
}
```
File `VnListSelection.kt`.
```kotlin
/** Keeps the cards that match [criteria], then sorts them by `criteria.sort` and `criteria.direction`. A new list. */
fun List<VnListCard>.applyCriteria(criteria: VnListCriteria): List<VnListCard>

internal fun releasedSortKey(released: Released?): Long?

internal fun lengthBand(length: Int?, lengthMinutes: Int?): Int?
```
File `TextFilter.kt`.
```kotlin
/** The text typed in the filter field, trimmed and normalised. An empty filter keeps every card. */
class TextFilter private constructor(internal val query: String) {
    val isEmpty: Boolean get() = query.isEmpty()

    companion object {
        fun of(text: String): TextFilter = TextFilter(normaliseKey(text.trim()))
    }
}

/** Keeps the cards whose title key or alternate key contains the query, in the order of the receiver. */
fun List<VnListCard>.filterByText(filter: TextFilter): List<VnListCard>

internal fun normaliseKey(text: String): String
```
Guarantees:
1. `normaliseKey(text)` is: `Normalizer.normalize(text, NFD)`, then every character with a code in `0x0300..0x036F` removed, then `Normalizer.normalize(result, NFC)`, then `lowercase(Locale.ROOT)`. A kana with a dakuten keeps it (`ガ` stays `ガ`, never `カ`). It is the only normalisation of the lot.
2. `releasedSortKey` gives `year * 10000 + month * 100 + day` for `FullDate`, `year * 10000 + month * 100 + 99` for `YearAndMonth`, `year * 10000 + 9999` for `YearOnly`, `100000000` for `Tba`, and null for `Unrecognised` and for null. The largest dated key is `99999999`, so `Tba` is strictly larger than any date.
3. `lengthBand` is: the band of `lengthMinutes` when it is not null (below 120 gives 1; 120 to 599 gives 2; 600 to 1799 gives 3; 1800 to 2999 gives 4; 3000 and more gives 5), else `length` when it is not null, else null. A `length` outside 1 to 5 is kept as it is.
4. `applyCriteria` and `filterByText` keep the elements by reference and never change the receiver. `applyCriteria` follows the rules of [behaviour](behaviour.md#specification); the result has the same cards as the receiver filtered by the four groups, in the total order of the sort.
5. `VnListCriteria()` is "no filter, sorted by id ascending". The default sort of the screen is decided by lot L7.
6. A `VnListCard` built twice from the same values is equal (the derived keys are not constructor members).

### 4. DataSource, Repository and Koin module of :data:vnlist
Package `org.vndba.data.vnlist`. Files `VnListDatabaseDataSource.kt`, `VnListMappers.kt`, `VnListRepository.kt`, `VnListDataModule.kt`. The file `VnListDataSource.kt` of the skeleton is deleted (Q9).
```kotlin
/**
 * The database source of this module (ARCH-MOD-4, ARCH-MOD-12). It takes and returns models, converts them to and from
 * the Room rows, and never sees a DTO (ARCH-DATA-16).
 */
internal class VnListDatabaseDataSource(private val dao: VnListDao) {
    /** Every entry as a card, ordered by id ascending. A cold flow that emits again after every change. */
    fun observeCards(): Flow<List<VnListCard>>

    /** Every label with its local count, ordered by id ascending. */
    fun observeLabels(): Flow<List<VnLabel>>

    suspend fun saveEntries(entries: List<UlistEntry>)
    suspend fun saveLabels(labels: List<UlistLabel>)
    suspend fun deleteEntries(ids: Set<VnId>)
    suspend fun entryIds(): Set<VnId>
    suspend fun highestLastmod(): Instant?
    suspend fun entryCount(): Int
    suspend fun clear()
}

class VnListRepository internal constructor(
    private val remote: VnListRemoteDataSource,
    private val local: VnListDatabaseDataSource,
    private val dispatchers: AppDispatchers,
) {
    // recentEntryPages and sweepPages of lot L2 are unchanged. fetchLabels and entryPages are now internal (errata E2).

    /** Reads the labels of the account and replaces the local ones with them. On an error nothing is saved. */
    suspend fun refreshLabels(token: String)

    /** Reads every entry, sorted by `id` ascending, and saves each page as it arrives (one transaction per page). On an error the pages already saved stay. */
    suspend fun refreshAllEntries(token: String)

    /** Every entry as a card, ordered by id ascending. A cold flow that emits again after every change. */
    fun observeCards(): Flow<List<VnListCard>>

    /** Every label with its local count, ordered by id ascending. */
    fun observeLabels(): Flow<List<VnLabel>>

    /** Writes the entries and replaces the label links of each of them. One transaction per call. */
    suspend fun saveEntries(entries: List<UlistEntry>)

    /** Replaces the whole set of labels. `UlistLabel.count` is ignored. `internal` since errata E2. */
    internal suspend fun saveLabels(labels: List<UlistLabel>)

    /** Removes the entries, their VN rows and their label links. An id that is not in the list is ignored. */
    suspend fun deleteEntries(ids: Set<VnId>)

    suspend fun entryIds(): Set<VnId>

    /** The highest `lastmod` of the list, or null when the list is empty. */
    suspend fun highestLastmod(): Instant?

    suspend fun entryCount(): Int

    /** Erases the four tables: used at logout (`SEC-6`). */
    suspend fun clearList()
}
```
`VnListMappers.kt` holds, all `internal` and used by `VnListDatabaseDataSource` only: `fun UlistEntry.toEntities(): EntryRows` with `internal class EntryRows(val vn: VnEntity, val entry: UlistEntity, val links: List<UlistLabelEntity>)`, `fun UlistLabel.toEntity(): LabelEntity`, `fun VnListRow.toCard(): VnListCard`, `fun LabelRow.toModel(): VnLabel`.

Guarantees:
1. `VnListDatabaseDataSource` is `internal`, and so is its constructor (Q12). Each of its functions calls one DAO function, or the three DAO functions of a transaction, and converts with the mappers; it holds no other logic.
2. `VnListRepository` forwards each local function to the DataSource, calls no mapper and no DAO, and is the only caller of the DataSource (ARCH-DATA-16). Every `suspend` function of the Repository runs its body in `withContext(dispatchers.io)`. `observeCards` and `observeLabels` end with `flowOn(dispatchers.io)`. No call to `Dispatchers.IO` appears (architecture test 13).
3. `toEntities` writes the image as `image_thumbnail` = `thumbnail`, `image_width` and `image_height` = the two members of `size`, `image_sexual` = `sexual`, `image_violence` = `violence`, and the date as `released.toRaw()` of block 7. `toCard` reads the image back as `VnImage(id = null, url = null, thumbnail, size, thumbnailSize = null, sexual, violence, votecount = null)`, where `size` is null unless both stored dimensions are not null. When the five stored values are null, `image` is null.
4. `toCard` converts `added`, `lastmod` and `voted` with `Instant.ofEpochSecond`, builds `labelIds` from `label_ids` by splitting on commas, removing duplicates and sorting ascending (empty list for null), and builds `released` with `Released.parse`.
5. `saveEntries` stores `UlistEntryLabel.id` only. The label names come from `saveLabels`. An id of `ulist_label` that is not in `label` is stored and is not an error.
6. `saveEntries` with an empty list, `deleteEntries` with an empty set and `saveLabels` with an empty list are valid. The first two do nothing; `saveLabels(emptyList())` empties `label`.
7. `vnListDataModule` replaces `singleOf(::VnListDataSource)` by `singleOf(::VnListDatabaseDataSource)` and keeps `singleOf(::VnListRemoteDataSource)` and `singleOf(::VnListRepository)`. `AppDispatchers` and `VnListDao` come from `:app`. `Module.verify()` does not look at a class whose constructor is internal (errata E9 of lot L2), so the negative control of the Koin module resolves the DataSource with `get()` (step 4).

### 5. Entities and DAO of :data:vndetails
Package `org.vndba.data.vndetails`. Directory `data/vndetails/src/main/kotlin/org/vndba/data/vndetails/`.

File `VnDetailsEntities.kt`.
```kotlin
/**
 * One section of the details of one VN, stored as a gzip blob. The table keeps its rowid: the rows are large
 * and ARCH-DATA-6 concerns pure junction tables only.
 */
@Entity(tableName = "vn_details_blob", primaryKeys = ["vn_id", "section"])
class VnDetailsBlobEntity(
    @ColumnInfo(name = "vn_id") val vnId: Int,
    /** 0 details, 1 characters, 2 releases. */
    val section: Int,
    val format: Int,
    @ColumnInfo(name = "layout_hash") val layoutHash: String,
    /** Epoch seconds of the end of the fetch. */
    @ColumnInfo(name = "fetched_at") val fetchedAt: Long,
    val body: ByteArray,
)

/** The last access of a VN that has at least one blob. Epoch milliseconds. */
@Entity(tableName = "vn_details_access")
data class VnDetailsAccessEntity(
    @PrimaryKey @ColumnInfo(name = "vn_id") val vnId: Int,
    @ColumnInfo(name = "last_accessed_at") val lastAccessedAt: Long,
)
```
File `VnDetailsDao.kt`.
```kotlin
@Dao
interface VnDetailsDao {
    @Query(
        "SELECT vn_id, section, format, layout_hash, fetched_at, body FROM vn_details_blob " +
            "WHERE vn_id = :vnId AND section = :section",
    )
    suspend fun blob(vnId: Int, section: Int): VnDetailsBlobEntity?

    @Upsert suspend fun upsertBlob(blob: VnDetailsBlobEntity)
    @Upsert suspend fun upsertAccess(access: VnDetailsAccessEntity)

    @Query("UPDATE vn_details_access SET last_accessed_at = :now WHERE vn_id = :vnId")
    suspend fun touch(vnId: Int, now: Long)

    @Query("DELETE FROM vn_details_blob WHERE vn_id = :vnId AND section = :section")
    suspend fun deleteBlob(vnId: Int, section: Int)

    @Query("SELECT COUNT(*) FROM vn_details_blob WHERE vn_id = :vnId") suspend fun blobCount(vnId: Int): Int
    @Query("SELECT COUNT(*) FROM vn_details_access") suspend fun accessCount(): Int

    @Query(
        "SELECT vn_id FROM vn_details_access WHERE vn_id <> :keepVnId " +
            "ORDER BY last_accessed_at ASC, vn_id ASC LIMIT :limit",
    )
    suspend fun oldestAccessed(keepVnId: Int, limit: Int): List<Int>

    @Query("DELETE FROM vn_details_blob WHERE vn_id IN (:vnIds)") suspend fun deleteBlobsOf(vnIds: List<Int>)
    @Query("DELETE FROM vn_details_access WHERE vn_id IN (:vnIds)") suspend fun deleteAccessOf(vnIds: List<Int>)
    @Query("DELETE FROM vn_details_access WHERE vn_id = :vnId") suspend fun deleteAccess(vnId: Int)
    @Query("DELETE FROM vn_details_blob") suspend fun deleteAllBlobs()
    @Query("DELETE FROM vn_details_access") suspend fun deleteAllAccess()

    /** Writes the blob, marks the VN as accessed at [now], then evicts the least recently accessed VNs above [ceiling]. */
    @Transaction
    suspend fun store(blob: VnDetailsBlobEntity, now: Long, ceiling: Int) {
        upsertBlob(blob)
        upsertAccess(VnDetailsAccessEntity(blob.vnId, now))
        val excess = accessCount() - ceiling
        if (excess > 0) {
            val victims = oldestAccessed(blob.vnId, excess)
            deleteBlobsOf(victims)
            deleteAccessOf(victims)
        }
    }

    /** Deletes one blob, and the access row of the VN when no blob of that VN remains. */
    @Transaction
    suspend fun discard(vnId: Int, section: Int) {
        deleteBlob(vnId, section)
        if (blobCount(vnId) == 0) deleteAccess(vnId)
    }

    @Transaction
    suspend fun clearAll() {
        deleteAllBlobs()
        deleteAllAccess()
    }
}
```
Guarantees:
1. The DAO has no `@RawQuery` and references only its two tables. Every read lists its columns: no query uses `SELECT *` (Q10, `L3-I22`).
2. `store` never evicts the VN that it writes, even when its `last_accessed_at` ties with the others.
3. After `store`, `vn_details_access` holds at most `ceiling` rows when `ceiling` is at least 1, and every row of `vn_details_blob` has a row in `vn_details_access` with the same `vn_id`.
4. `touch` on a VN without an access row changes nothing and creates no row.

### 6. DataSource, codec, models and Repository of :data:vndetails
Packages: `org.vndba.data.vndetails.database` for the DataSource, the codec, the records and their mappers (all `internal`), `org.vndba.data.vndetails` for the Repository, `org.vndba.data.vndetails.model` for `Cached`. Files `database/VnDetailsDatabaseDataSource.kt`, `database/VnDetailsBlobCodec.kt`, `database/DetailsRecords.kt`, `database/DetailsRecordMappers.kt`, `database/CorruptDetailsCacheException.kt`, `VnDetailsRepository.kt`, `model/Cached.kt`; `VnDetailsDataModule.kt` changes. `VnDetailsRemoteDataSource` and the DTOs of the `remote` package do not change.

The conversions of a section follow ARCH-DATA-16 (Q11):
```
fetch:  VnDetailsRemoteDataSource -> DTO          (remote package, unchanged)
        VnDetailsRepository       -> model        (the `toModel` of the DTOs, unchanged)
write:  VnDetailsDatabaseDataSource: model -> record -> JSON text -> gzip bytes -> VnDetailsBlobEntity
read:   VnDetailsDatabaseDataSource: VnDetailsBlobEntity -> gzip bytes -> JSON text -> record -> model
```
The Repository is the only orchestrator: it calls the RemoteDataSource and the DatabaseDataSource, and neither of them calls the other or knows the format of the other. The enum and the three constants below are the first declarations of `database/VnDetailsDatabaseDataSource.kt`.
```kotlin
/** The three sections of the details of a VN. [code] is the value of the column `section`. */
internal enum class DetailsSection(val code: Int) { Details(0), Characters(1), Releases(2) }

/** The version of the stored container: a gzip of the compact UTF-8 JSON of the records. Raise it when this changes. */
internal const val DETAILS_BLOB_FORMAT: Int = 1

/** The number of VNs whose details are kept. */
internal const val DETAILS_CACHE_CEILING: Int = 100

/** The number of hexadecimal characters of a layout hash. */
internal const val LAYOUT_HASH_LENGTH: Int = 16

/** The database source of this module (ARCH-MOD-4, ARCH-MOD-12). It never sees a DTO or a JSON tree of the API. */
internal class VnDetailsDatabaseDataSource(private val dao: VnDetailsDao, private val clock: Clock) {
    /**
     * The stored section, or null when there is no row or when its `format` or `layout_hash` differs from the current
     * ones. Throws [CorruptDetailsCacheException] when a row that matches cannot be read.
     */
    suspend fun readDetails(id: VnId): Cached<VnDetails>?
    suspend fun readCharacters(id: VnId): Cached<List<VnCharacter>>?
    suspend fun readReleases(id: VnId): Cached<List<VnRelease>>?

    /** Stores the section and returns the time of the write, truncated to the second. */
    suspend fun writeDetails(id: VnId, details: VnDetails): Instant
    suspend fun writeCharacters(id: VnId, characters: List<VnCharacter>): Instant
    suspend fun writeReleases(id: VnId, releases: List<VnRelease>): Instant

    /** Sets the last access of the VN to `clock.millis()`; nothing happens for a VN without a row. */
    suspend fun touch(id: VnId)
    suspend fun discard(id: VnId, section: DetailsSection)
    suspend fun clearAll()
}

/**
 * What this module decides about the stored bytes: the container (a gzip of the JSON text) and the layout hash of each
 * section. The compression and the hash are generic and live in `:core:common` (block 8, errata E6).
 */
internal object VnDetailsBlobCodec {
    fun encode(json: String): ByteArray // gzipText(json)
    fun decode(body: ByteArray): String // gunzipText(body)
    fun layoutHash(section: DetailsSection): String
}

internal class CorruptDetailsCacheException(vnId: VnId, section: DetailsSection) :
    Exception("The cached details of $vnId, section $section, cannot be read")

/** A value read from, or just written to, the cache, with the time it was fetched. */
data class Cached<out T>(
    val value: T,
    val fetchedAt: Instant,
)

class VnDetailsRepository internal constructor(
    private val remote: VnDetailsRemoteDataSource,
    private val local: VnDetailsDatabaseDataSource,
    private val dispatchers: AppDispatchers,
    private val errorReporter: ErrorReporter,
) {
    // fetchDetails, characterPages and releasePages of lot L2 are `internal` (errata E5): nothing happens between a
    // fetch and its store, so a feature calls `cached*` and `refresh*` only, like `refreshLabels` and `refreshAllEntries`.
    internal suspend fun fetchDetails(id: VnId): VnDetails?
    internal fun characterPages(id: VnId): Flow<Page<VnCharacter>>
    internal fun releasePages(id: VnId): Flow<Page<VnRelease>>

    /** The cached details, or null on a miss: no row, a `format` or `layout_hash` that differs, or a corrupt row. */
    suspend fun cachedDetails(id: VnId): Cached<VnDetails>?
    suspend fun cachedCharacters(id: VnId): Cached<List<VnCharacter>>?
    suspend fun cachedReleases(id: VnId): Cached<List<VnRelease>>?

    /** Fetches, stores and returns the details; null, with nothing stored, when no VN has this id. */
    suspend fun refreshDetails(id: VnId): Cached<VnDetails>?
    suspend fun refreshCharacters(id: VnId): Cached<List<VnCharacter>>
    suspend fun refreshReleases(id: VnId): Cached<List<VnRelease>>

    /** Erases both tables of the cache. */
    suspend fun clearDetailsCache()
}
```
The database models, called records:
1. A record is an `internal @Serializable data class` named after its model with the suffix `Record`, in `DetailsRecords.kt`. It has the same properties as the model, with the same names and in the same order, and no default value. Derived members (`displayTitles`) are not stored.
2. Types: `VnId` becomes `Int` (its `number`); `Released?` becomes `String?` (the text of `toRaw()` of block 7); every other model class `X`, whether it comes from `model/VnDetailsModels.kt` or from `:support:vndbmodel`, becomes `XRecord`; `List<X>` becomes `List<XRecord>`; `String`, `Int`, `Double` and `Boolean` stay; nullability is kept.
3. The classes: `VnImage`, `ImageSize`, `VnTitle`, `ExtLink` (shared by details and releases); `VnDetails`, `VnSummary`, `Developer`, `VnTag`, `Screenshot`, `ScreenshotRelease`, `StaffEntry`, `VoiceActor`, `VoiceActorCharacter`, `VoiceActorStaff`, `Relation`, `Edition` (details); `VnCharacter`, `Birthday`, `CharacterTrait`, `CharacterVn`, `CharacterReleaseRef` (characters); `VnRelease`, `ReleaseLanguage`, `ReleaseMedium`, `ReleaseVn`, `ReleaseProducer`, `Resolution` (releases). That is 27 records.
4. `DetailsRecordMappers.kt` holds, for each of the 27 classes, `internal fun X.toRecord(): XRecord` and `internal fun XRecord.toModel(): X`, plus `Released` through `toRaw()` and `Released.parse`, and `VnId` through `number` and `VnId(number)`.
5. The JSON text is `Json.Default` (explicit nulls, no unknown key accepted) applied to `VnDetailsRecord` for the details, to `List<VnCharacterRecord>` for the characters and to `List<VnReleaseRecord>` for the releases.

Guarantees:
1. The body of a row is the UTF-8 encoding of the compact JSON text of the record (or of the list of records), compressed with `GZIPOutputStream` at its default level (`gzipText` and `gunzipText` of `:core:common`, block 8). `encode` and `decode` are inverse for any text.
2. `layoutHash(section)` is the first `LAYOUT_HASH_LENGTH` characters, in lower case hexadecimal, of the SHA-256 digest of `describeSerialLayout(descriptor)` encoded in UTF-8 (`serialLayoutHash(descriptor, LAYOUT_HASH_LENGTH)` of `:core:common`, block 8), where `descriptor` is the `SerialDescriptor` of `VnDetailsRecord` for `Details`, of `List<VnCharacterRecord>` for `Characters` and of `List<VnReleaseRecord>` for `Releases`, and `describeSerialLayout(d)` is the text `d.serialName + "(" + (0 until d.elementsCount).joinToString(",") { d.getElementName(it) + ":" + describeSerialLayout(d.getElementDescriptor(it)) } + ")"`. A change to a record class changes the hash of the sections that contain it, with nothing to raise by hand.
3. A row is a hit only when `format == DETAILS_BLOB_FORMAT` and `layout_hash` equals the current hash. A row that fails this test is a miss, is not deleted by the read, and is replaced by the next refresh.
4. A hit decodes the body into the record, then into the model. An `IOException` or an `IllegalArgumentException` (the `SerializationException` of the decode is one, and so is the check of `VnId`) raised by the gunzip, the decode or the conversion makes the row corrupt: the DataSource throws `CorruptDetailsCacheException(id, section)`. A `CancellationException` is never caught. The exception is not an `ExpectedFailure`, has no cause, and its message holds no byte of the body.
5. The Repository catches `CorruptDetailsCacheException` in each `cached*` function: it calls `errorReporter.capture(exception)` once, calls `local.discard(id, section)`, and returns null. A hit calls `local.touch(id)` once, after the read succeeded. A miss writes nothing.
6. `refreshDetails` calls `fetchDetails(id)` of lot L2 and returns null, with nothing stored, when it returns null; otherwise it calls `local.writeDetails` once and returns `Cached(model, fetchedAt)`. `refreshCharacters` collects every page of `characterPages(id)`, concatenates the `items` in the order received, then calls `local.writeCharacters` once; `refreshReleases` does the same with `releasePages(id)` and `local.writeReleases`. The write happens only after the last page was received. An exception or a cancellation during the fetch leaves the stored section unchanged, and `NetworkException.Malformed` is the one that the client of lot L2 raises and reports.
7. `write*` takes `now = clock.instant()`, stores `fetched_at = now.epochSecond` and `last_accessed_at = now.toEpochMilli()` through `dao.store(blob, now.toEpochMilli(), DETAILS_CACHE_CEILING)`, and returns `Instant.ofEpochSecond(now.epochSecond)`. A read returns `Cached.fetchedAt = Instant.ofEpochSecond(fetched_at)`, so a value read after a refresh has the same `fetchedAt` as the one the refresh returned.
8. Every `suspend` function of the Repository runs its body in `withContext(dispatchers.io)`.
9. The Time To Live of a section is not a decision of this module: the lots L8 and L9 compare `fetchedAt` with the clock.
10. `vnDetailsDataModule` adds `singleOf(::VnDetailsDatabaseDataSource)` to its two existing lines. `VnDetailsDao`, `Clock`, `AppDispatchers` and `ErrorReporter` come from `:app`. The class is `internal`, so the negative control resolves it with `get()`.

### 7. The canonical text of a release date in :support:vndbmodel
Package `org.vndba.support.vndbmodel`. File `support/vndbmodel/src/main/kotlin/org/vndba/support/vndbmodel/Released.kt` (changed).
```kotlin
/** The canonical text of a release date, the inverse of [Released.parse]. Null for null. */
fun Released?.toRaw(): String?
```
Guarantees:
1. `Tba` gives `TBA`; `YearOnly` gives the year padded with zeros to four digits; `YearAndMonth` gives `YYYY-MM`; `FullDate` gives `YYYY-MM-DD`, each number padded with zeros; `Unrecognised(raw)` gives `raw`; null gives null.
2. `Released.parse(x.toRaw())` equals `x` for every `x` that `Released.parse` can return, and for null.
3. Both `:data:vnlist` (the column `released`) and `:data:vndetails` (the records) use this function, so that the two modules write the same text without sharing a data format between data sources.

### 8. Generic compression and layout hash in :core:common
Package `org.vndba.core.common`. Files `core/common/src/main/kotlin/org/vndba/core/common/GzipText.kt` and `SerialLayout.kt`. Nothing here knows VNDB (`ARCH-DEP-3`). The module gains `api(libs.kotlinx.serialization.json)`, because `SerialDescriptor` is in a public signature, and the plugin `kotlin.serialization` for its tests (a library and a plugin of the catalog, `DEPS-3`).
```kotlin
/** The UTF-8 bytes of [text], compressed with `GZIPOutputStream` at its default level. */
fun gzipText(text: String): ByteArray

/** The inverse of [gzipText]. Throws an `IOException` when [bytes] is not a complete gzip stream. */
fun gunzipText(bytes: ByteArray): String

/** The text `serialName(name:type,...)` of a descriptor, nullability and nesting included. */
fun describeSerialLayout(descriptor: SerialDescriptor): String

/** The first [length] (1 to 64) lower case hexadecimal characters of the SHA-256 digest of [describeSerialLayout]. */
fun serialLayoutHash(descriptor: SerialDescriptor, length: Int): String
```
Guarantees:
1. `gunzipText(gzipText(x)) == x` for any text. `gunzipText` of bytes that are not a complete gzip stream throws an `IOException`.
2. `serialLayoutHash` changes when a property is added, removed, renamed, retyped or made nullable, in the class or in a class nested in it, and a `length` outside 1 to 64 is an `IllegalArgumentException`.
3. `VnDetailsBlobCodec` calls these functions and adds only what this module decides: the container is a gzip of the JSON text (`DETAILS_BLOB_FORMAT`), the hash has `LAYOUT_HASH_LENGTH` characters, and the three root descriptors are the ones of block 6.

## Invariants
| ID | Invariant (always true) | Tested by |
|---|---|---|
| L3-I1 | For every state of the 72 (nine sorts, two directions, the four filter combinations F0 to F3), `applyCriteria` returns the golden list of ids: the golden order of F0 restricted to the matching ids, with no duplicate | `VnListSelectionTest.everyOfTheSeventyTwoStatesGivesTheGoldenOrder` in [tests](tests.md#tests) |
| L3-I2 | Ties are broken by the id ascending in both directions, and an entry whose sort key is null comes last in both directions (release date, length, popularity, rating, status, vote) | `VnListSelectionTest.nullKeysAreLastInBothDirections`, `VnListSelectionTest.tiesAreBrokenByIdAscending` in [tests](tests.md#tests) |
| L3-I3 | The release date key orders `2022-12-31`, `2022-12`, `2022` in this order, puts `Tba` after every date and before null ascending, and puts `Tba` first and null last descending | `ReleasedSortKeyTest`, `VnListSelectionTest.releaseDateOrderWithTbaAndNull` in [tests](tests.md#tests) |
| L3-I4 | The length band comes from the minutes when they are known and from the category otherwise; the thresholds are 120, 600, 1800 and 3000 minutes, each belonging to the higher band; the sort is band, then known minutes before unknown, then id | `LengthBandTest`, `VnListSelectionTest.lengthOrderBandThenMinutes` in [tests](tests.md#tests) |
| L3-I5 | Filter groups combine with AND; the votes and the custom labels combine with OR inside their group; one status and one wishlist value at most | `VnListFilterTest` in [tests](tests.md#tests) |
| L3-I6 | The text filter normalises the query and the keys the same way: case and diacritics are ignored, a kana keeps its dakuten, a CJK query matches as a substring, an empty query keeps every card, and a query never matches across the boundary of the title and the alternate title | `TextFilterTest`, `NormaliseKeyTest` in [tests](tests.md#tests) |
| L3-I7 | Every pure junction table is `WITHOUT ROWID` and the details tables are not | `VnListDaoTest.ulistLabelIsWithoutRowId`, `VnDetailsDaoTest.detailsTablesKeepTheirRowid` in [tests](tests.md#tests) |
| L3-I8 | `observeCards` re-emits after a write to each of `vn`, `ulist` and `ulist_label`, and `observeLabels` after a write to each of `label` and `ulist_label` | `VnListDaoTest.observeCardsReEmitsAfterAWriteToEachTable`, `VnListDaoTest.observeLabelsReEmitsAfterAWriteToEachTable` in [tests](tests.md#tests) |
| L3-I9 | No row is orphaned: after any sequence of `saveEntries`, `deleteEntries` and `clearList`, every `vn.id` and every `ulist_label.vn_id` has a row in `ulist` | `VnListDaoTest.noRowIsOrphanedAfterDeleteAndClear` in [tests](tests.md#tests) |
| L3-I10 | An entry saved and read back gives the same values: the release date through its canonical text, the image through the five columns, the instants at the second, the label ids sorted without duplicate | `VnListMappersTest`, `ReleasedRawTest`, `VnListRepositoryLocalTest.anEntryRoundTrips` in [tests](tests.md#tests) |
| L3-I11 | The label counts are the number of `ulist_label` rows of each label, and `saveLabels` ignores `UlistLabel.count` | `VnListRepositoryLocalTest.labelCountsAreComputedLocally` in [tests](tests.md#tests) |
| L3-I12 | After `saveLabels(labels)`, the table `label` holds exactly the ids of `labels`; `clearList` empties the four tables | `VnListRepositoryLocalTest.saveLabelsReplacesTheSet`, `VnListRepositoryLocalTest.clearListEmptiesFourTables` in [tests](tests.md#tests) |
| L3-I13 | A stored section reads back as equal models (model, record, text and bytes lose nothing), the layout hash changes when the layout of a record changes, and a row with another `format` or another `layout_hash` is a miss | `VnDetailsRecordMappersTest`, `VnDetailsBlobCodecTest`, `VnDetailsRepositoryCacheTest.aDifferentFormatOrHashIsAMiss`, `VnDetailsRepositoryCacheTest.refreshThenCachedRoundTrips` in [tests](tests.md#tests) |
| L3-I14 | The cache never holds more than 100 VNs, evicts the least recently accessed first (the lower id on a tie), and never evicts the VN it just wrote | `VnDetailsDaoTest.theCeilingEvictsTheLeastRecentlyAccessed`, `VnDetailsDaoTest.theVnJustWrittenIsNeverEvicted` in [tests](tests.md#tests) |
| L3-I15 | A hit refreshes the access time of the VN; a miss writes nothing | `VnDetailsRepositoryCacheTest.aHitRefreshesTheAccessTime`, `VnDetailsRepositoryCacheTest.aMissWritesNothing` in [tests](tests.md#tests) |
| L3-I16 | A corrupt row is a miss, is deleted, and is reported once through `ErrorReporter` | `VnDetailsRepositoryCacheTest.aCorruptRowIsAMissDeletedAndReportedOnce` in [tests](tests.md#tests) |
| L3-I17 | A section is stored only when every page was received; a failure leaves the stored section unchanged | `VnDetailsRepositoryCacheTest.aFailureMidwayLeavesTheStoredSectionUnchanged` in [tests](tests.md#tests) |
| L3-I18 | Every function of the two Repositories runs on the injected `io` dispatcher | `VnListRepositoryLocalTest.everyFunctionRunsOnTheIoDispatcher`, `VnDetailsRepositoryCacheTest.everyFunctionRunsOnTheIoDispatcher` in [tests](tests.md#tests) |
| L3-I19 | The schema is exported and consistent: `AppDatabase` lists its six entities, its version is `APP_DATABASE_VERSION`, which is 1, and `1.json` is the schema of the code | `AppDatabaseSchemaTest` in [tests](tests.md#tests) |
| L3-I20 | A migration is tested with `MigrationTestHelper`: an `AutoMigration` and a manual `Migration` both validate on a test database | `MigrationMechanismTest.autoMigrationOneToTwoValidates`, `MigrationMechanismTest.manualMigrationTwoToThreeValidates` in [tests](tests.md#tests) |
| L3-I21 | Every DTO property has the nullability and the element nullability of the official API documentation, including the types inside a generic | `DtoNullabilityTest` of each data module, and the table of the document `docs/api/dto-nullability.md` (created by step 10 of [steps](steps.md#steps)) in [tests](tests.md#tests) |
| L3-I22 | No `@Query` of a `:data` module reads with `SELECT *`: every read lists its columns | `ArchitectureTest.noReadQueryUsesSelectStar`, `ArchitectureRulesViolationsTest.aSelectStarQueryFails` in [tests](tests.md#tests) |
| L3-I23 | Every DataSource class is `internal` and is named `<Module><Source>DataSource`, where `<Source>` is `Remote`, `Database` or `DataStore` | `ArchitectureTest.dataSourcesAreInternalAndNamedAfterTheirSource`, `ArchitectureRulesViolationsTest.aPublicOrMisnamedDataSourceFails` in [tests](tests.md#tests) |
| L3-I24 | A `*DatabaseDataSource` imports no DTO and a `*RemoteDataSource` imports no entity, row or record: the Repository converts between the two | `ArchitectureTest.dataSourcesDoNotShareFormats`, `ArchitectureRulesViolationsTest.aDataSourceThatImportsTheOtherFormatFails` in [tests](tests.md#tests) |
