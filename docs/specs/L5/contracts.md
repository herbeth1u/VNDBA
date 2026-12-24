# Lot L5 - Contracts
Purpose: define exactly what lot L5 consumes and what it exposes, so that later lots depend on these names and on nothing else.
Status: draft, last reviewed 2026-12-23

## Consumes
| Source lot | Contract used | Where it is defined |
|---|---|---|
| LA | `AppViewModel`, `AppUiState`, `onEachReporting`, `errorReportingExceptionHandler`, `ErrorReporter`, `ExpectedFailure`, `AppDispatchers` | [LA](../LA.md) |
| L1 | `EmptyState`, `ErrorState`, `OfflineState`, `StateAction`, `LoadingBar`, `AppTopBar`, `AppIcon`, `UiText` and `asString()`, `PreviewSurface`, `VndbaTheme`. Real names and paths are read in the code, under `domain/designsystem/src/main/kotlin/org/vndba/domain/designsystem/` | [L1](../L1.md) |
| L2 | `VndbApi.get`, `VndbApi.query`, `VndbApi.pages`, `ulistQuery`, `UlistSort`, `VndbAuth.Token`, `VndbPage`, `toPage`, `Page`, `VnId`, `VndbFilter`; the types of `NetworkException`; `LIST_CARD`, `UlistEntryDto`, `VnListRemoteDataSource`; the client-side rate limit and the retries | [L2 contracts](../L2/contracts.md#exposes) |
| L3 | the tables `vn`, `ulist`, `label`, `ulist_label`, `VnListDao`, `VnListDatabaseDataSource`, `VnListRepository`, `AppDatabase`, `inMemoryListDatabase()` | [L3 contracts](../L3/contracts.md#exposes) |
| L4 | `SessionRepository.session`, `SessionRepository.withToken`, `SessionRepository.fetchAuthInfo`, `Session`, `Account`, `Permissions`, `SessionException`; `LogInUseCase` and `LogOutUseCase`, which call `VnListRepository.clearList()`; `VnListRoute(onOpenLogin)` and the states of My VN list; `FakeVndb`, `SessionTestRule` | [L4 contracts](../L4/contracts.md#exposes) |

## Exposes
Every block gives the module, the file path from the repository root, the exact code, then the guarantees. Visibility is public unless the code says `internal` or `private`. Imports are not written. Names that a block does not list (private helpers) are the implementer's, and no other file may depend on them. A code block that ends a signature without a body leaves the body to [behaviour](behaviour.md#specification).

### 1. The id filter of `:support:vndbclient`
Module `:support:vndbclient`, file `support/vndbclient/src/main/kotlin/org/vndba/support/vndbclient/VndbFilter.kt`. One class is added after `IdFilter`.
```kotlin
/** The entries of the list whose VN id is strictly greater than [id]: the next page of a read by id. */
class IdAfterFilter(
    val id: VnId,
) : VndbFilter() {
    override val endpoints: Set<VndbEndpoint> = ULIST_ONLY
    override val predicateCount: Int = 1

    override fun toJson(): JsonElement = predicate("id", ">", JsonPrimitive(id.toString()))
}
```
Guarantees:
1. `IdAfterFilter(VnId(123))` gives `["id",">","v123"]`.
2. It is refused on every endpoint other than `/ulist`, by the check that already exists in the queries.

### 2. The remote source of `:data:vnlist`
Module `:data:vnlist`, file `data/vnlist/src/main/kotlin/org/vndba/data/vnlist/remote/VnListRemoteDataSource.kt`. `fetchLabels` and `recentEntryPages` are unchanged. `entryPages` and `sweepPages` are deleted. One function is added:
```kotlin
/**
 * [LIST_CARD], sort `id` ascending, at most 100 entries: those whose id is strictly greater than [after], or the first
 * ones when [after] is null. `more` says whether an entry with a greater id remains.
 */
suspend fun entriesAfter(
    token: String,
    after: VnId?,
): VndbPage<UlistEntryDto> =
    api.query<UlistEntryDto>(
        ulistQuery(LIST_CARD, after?.let(::IdAfterFilter), UlistSort.Id, false, PAGE_SIZE, 1),
        VndbAuth.Token(token),
    )
```
Deleted with the sweep, because nothing uses them after this lot: `LIST_SWEEP` (`UlistFieldSets.kt`), `UlistSweepDto` (`UlistDtos.kt`), `UlistSweepDto.toModel` (`UlistMappers.kt`), `UlistSweepEntry` (`model/UlistModels.kt`).

Guarantee: with `after == null` the request has no filter. VNDB answers 400 to `["id",">","v0"]` ([references](references.md#prototypes-and-measurements), P1).

### 3. The synchronisation record and the DAO of `:data:vnlist`
Module `:data:vnlist`, directory `data/vnlist/src/main/kotlin/org/vndba/data/vnlist/`.

File `VnListEntities.kt`, one entity is added:
```kotlin
/** The id of the only row of `list_sync`. */
internal const val LIST_SYNC_ROW_ID: Int = 0

/** The bookkeeping of the mirror (`ARCH-DATA-1`): one row, or none. Instants are epoch seconds. */
@Entity(tableName = "list_sync")
data class ListSyncEntity(
    @PrimaryKey val id: Int,
    @ColumnInfo(name = "owner_id") val ownerId: String,
    @ColumnInfo(name = "list_read") val listRead: Boolean,
    val watermark: Long?,
    @ColumnInfo(name = "full_read_started_at") val fullReadStartedAt: Long?,
    @ColumnInfo(name = "full_read_cursor") val fullReadCursor: Int?,
    @ColumnInfo(name = "full_read_at") val fullReadAt: Long?,
    @ColumnInfo(name = "synced_at") val syncedAt: Long?,
)
```

File `model/ListSyncRecord.kt` (created):
```kotlin
/** The model of `list_sync`. Every instant is in epoch seconds. */
internal data class ListSyncRecord(
    /** The `id` of the account that the mirror belongs to, for example `u2`. */
    val ownerId: String,
    /** Whether the full read in progress, or else the last one that ended, was allowed to read the private entries. */
    val listRead: Boolean,
    /** The highest `lastmod` up to which every change is saved, or null before the first incremental read. */
    val watermark: Long? = null,
    /** When the full read in progress started, or null when none is in progress. */
    val fullReadStartedAt: Long? = null,
    /** The last id that the full read in progress saved, or null when it saved no page. */
    val fullReadCursor: VnId? = null,
    /** When the last full read that ended had started, or null when none ended. */
    val fullReadAt: Long? = null,
    /** When the last synchronisation that succeeded ended. Null means that the mirror is incomplete. */
    val syncedAt: Long? = null,
)
```
`VnListMappers.kt` gains `internal fun ListSyncEntity.toModel(): ListSyncRecord` and `internal fun ListSyncRecord.toEntity(): ListSyncEntity`, member by member, with `id = LIST_SYNC_ROW_ID`.

File `VnListDao.kt`. Deleted: `highestLastmod()`. Added:
```kotlin
@Upsert
suspend fun upsertSyncRecord(record: ListSyncEntity)

@Query("DELETE FROM list_sync")
suspend fun deleteSyncRecord()

@Query(
    """
    SELECT id, owner_id, list_read, watermark, full_read_started_at, full_read_cursor, full_read_at, synced_at
    FROM list_sync WHERE id = 0
    """,
)
suspend fun syncRecord(): ListSyncEntity?

@Query(
    """
    SELECT id, owner_id, list_read, watermark, full_read_started_at, full_read_cursor, full_read_at, synced_at
    FROM list_sync WHERE id = 0
    """,
)
fun observeSyncRecord(): Flow<ListSyncEntity?>

@Query("SELECT COUNT(*) FROM ulist")
fun observeEntryCount(): Flow<Int>

@Query("SELECT vn_id FROM ulist WHERE vn_id > :afterId AND vn_id <= :throughId ORDER BY vn_id")
suspend fun entryIdsBetween(
    afterId: Int,
    throughId: Int,
): List<Int>

/** Writes the rows of the entries and replaces their label links. It opens no transaction: its callers do. */
suspend fun writeRows(
    vns: List<VnEntity>,
    entries: List<UlistEntity>,
    links: List<UlistLabelEntity>,
) {
    upsertVns(vns)
    upsertUlist(entries)
    entries.map { it.vnId }.chunked(DELETE_CHUNK_SIZE).forEach { deleteUlistLabelsOf(it) }
    insertUlistLabels(links)
}

/** Removes the entries, their VN rows and their label links. It opens no transaction: its callers do. */
suspend fun removeRows(vnIds: List<Int>) {
    vnIds.chunked(DELETE_CHUNK_SIZE).forEach {
        deleteUlistLabelsOf(it)
        deleteUlistOf(it)
        deleteVnsOf(it)
    }
}

/** The result of an incremental read and the record that goes with it. One transaction. */
@Transaction
suspend fun saveRecentEntries(
    vns: List<VnEntity>,
    entries: List<UlistEntity>,
    links: List<UlistLabelEntity>,
    record: ListSyncEntity,
) {
    writeRows(vns, entries, links)
    upsertSyncRecord(record)
}

/** One page of a full read: its rows, the removal of the ids of the range that it does not hold, the record. */
@Transaction
suspend fun saveFullReadPage(
    vns: List<VnEntity>,
    entries: List<UlistEntity>,
    links: List<UlistLabelEntity>,
    afterId: Int,
    throughId: Int,
    record: ListSyncEntity,
) {
    writeRows(vns, entries, links)
    removeRows(entryIdsBetween(afterId, throughId) - entries.map { it.vnId }.toSet())
    upsertSyncRecord(record)
}
```
The bodies of `saveEntries` and `deleteEntries` become one call of `writeRows` and of `removeRows`. `clearList` also calls `deleteSyncRecord()`. The query of `observeLabels` becomes:
```sql
SELECT l.id AS id, l.is_private AS is_private, l.label AS label,
       CASE WHEN l.id = 0
            THEN (SELECT COUNT(*) FROM ulist u WHERE NOT EXISTS
                     (SELECT 1 FROM ulist_label ul WHERE ul.vn_id = u.vn_id AND ul.label_id <> 7))
            ELSE (SELECT COUNT(*) FROM ulist_label ul WHERE ul.label_id = l.id)
       END AS entry_count
FROM label l
ORDER BY l.id
```

File `VnListDatabaseDataSource.kt`. Deleted: `highestLastmod()`. Unchanged: `observeCards`, `observeLabels`, `saveEntries`, `deleteEntries`, `saveLabels`, `entryIds`, `entryCount`, `clear`. Added:
```kotlin
fun observeEntryCount(): Flow<Int>

fun observeSyncRecord(): Flow<ListSyncRecord?>

suspend fun syncRecord(): ListSyncRecord?

suspend fun saveSyncRecord(record: ListSyncRecord)

/** Writes [entries] (they can be empty) and [record] in one transaction. A repeated id: the later entry wins. */
suspend fun saveRecentEntries(
    entries: List<UlistEntry>,
    record: ListSyncRecord,
)

/**
 * Writes [entries], removes the local entries whose id is greater than [after] (null: every id) and at most [through]
 * (null: every id) and that are not in [entries], and writes [record]. One transaction.
 */
suspend fun saveFullReadPage(
    entries: List<UlistEntry>,
    after: VnId?,
    through: VnId?,
    record: ListSyncRecord,
)
```
`after == null` is passed to the DAO as `0`, and `through == null` as `Int.MAX_VALUE`.

Module `:app`, file `app/src/main/kotlin/org/vndba/app/AppDatabase.kt`: `ListSyncEntity::class` is added after `UlistLabelEntity::class`. `APP_DATABASE_VERSION` stays 1 (`ARCH-DATA-10`), and the build writes `app/schemas/org.vndba.app.AppDatabase/1.json` again. The test database `ListTestDatabase` gains the same entity.

Guarantees:
1. The table `list_sync` holds no data of the VNDB account that VNDB does not have: it is bookkeeping (`ARCH-DATA-1`, amended by step 1).
2. `clearList()` empties five tables.

### 4. The Repository of `:data:vnlist`
File `data/vnlist/src/main/kotlin/org/vndba/data/vnlist/model/VnListSyncModels.kt` (created):
```kotlin
/** Why a synchronisation is asked for. */
enum class VnListSyncTrigger {
    /** The app decides: a start, a login, a return to the foreground. Skipped while the list is fresh. */
    Automatic,

    /** The user asks: always runs, and reads the whole list. */
    Manual,
}

/** Why the last synchronisation failed. */
enum class VnListSyncFailure { Offline, RateLimited, Server, Unexpected }

/** What a screen knows of the synchronisation. */
data class VnListSyncState(
    val isSyncing: Boolean,
    /** When the last synchronisation that succeeded ended. Null means that the local list is incomplete. */
    val lastSyncedAt: Instant?,
    /** The failure of the last synchronisation of this process, or null after a success. */
    val failure: VnListSyncFailure?,
)
```
File `data/vnlist/src/main/kotlin/org/vndba/data/vnlist/VnListSyncPlan.kt` (created). Pure functions, no I/O:
```kotlin
// To migrate to the remote configuration in telemetry lot T5, with these values as the defaults.
internal const val FRESH_SECONDS: Long = 300L
internal const val FULL_READ_SECONDS: Long = 86_400L

internal sealed interface FullReadPlan {
    data object Skip : FullReadPlan

    data object Restart : FullReadPlan

    /** Goes on after the last saved id, or from the start when no page was saved. */
    data class Resume(
        val after: VnId?,
    ) : FullReadPlan
}

internal fun isFresh(
    record: ListSyncRecord,
    canReadPrivate: Boolean,
    lastFailure: VnListSyncFailure?,
    now: Long,
): Boolean

internal fun planFullRead(
    record: ListSyncRecord,
    canReadPrivate: Boolean,
    manual: Boolean,
    now: Long,
): FullReadPlan
```
File `data/vnlist/src/main/kotlin/org/vndba/data/vnlist/VnListRepository.kt`. The public surface after the lot is this and nothing else:
```kotlin
class VnListRepository internal constructor(
    private val remote: VnListRemoteDataSource,
    private val local: VnListDatabaseDataSource,
    private val dispatchers: AppDispatchers,
    private val clock: Clock,
) {
    /** The state of the synchronisation. A cold flow that emits the current state, then every change. */
    val syncState: Flow<VnListSyncState>

    /**
     * Mirrors the list of the account [ownerId] into the local database, and returns when the run has ended. One run
     * exists at a time: a second call for the same account waits for it and returns normally, whatever its result. A
     * call for another account cancels it.
     *
     * [canReadPrivate] is the stored permission `listread`. [refreshCanReadPrivate] reads it from VNDB: it is called
     * once, before the first request of the list, and never when the list is fresh.
     *
     * The call that started the run rethrows its failure, after [syncState] shows it.
     */
    suspend fun sync(
        token: String,
        ownerId: String,
        canReadPrivate: Boolean,
        trigger: VnListSyncTrigger,
        refreshCanReadPrivate: suspend () -> Boolean,
    )

    /** The number of local entries, then every change of it. */
    fun observeEntryCount(): Flow<Int>

    /** Every entry as a card, ordered by id ascending. Unchanged since lot L3. */
    fun observeCards(): Flow<List<VnListCard>>

    /** Every label with its local count, ordered by id ascending. The label 0 counts as VNDB does (`API-PIT-23`). */
    fun observeLabels(): Flow<List<VnLabel>>

    /** Cancels the run in progress, waits for its end, then erases the five tables and forgets the last failure. */
    suspend fun clearList()
}
```
Removed from the Repository: `refreshLabels`, `refreshAllEntries`, `fetchLabels`, `entryPages`, `recentEntryPages`, `sweepPages`, `saveEntries`, `saveLabels`, `deleteEntries`, `entryIds`, `highestLastmod`, `entryCount`. The functions `saveEntries` and `deleteEntries` stay in `VnListDatabaseDataSource`, for lot L10. `vnListDataModule` is unchanged in code: `singleOf(::VnListRepository)` also resolves the `Clock` that `:app` provides; its KDoc names the `Clock`.

Guarantees:
1. Every function and flow runs on `dispatchers.io` (`ARCH-STATE-18`).
2. A run sends `GET` requests and `POST /ulist` only. It never writes to VNDB (`API-SYNC-1`).
3. `lastSyncedAt == null` is the one mark of an incomplete local list.

### 5. The account refresh and the guard of `:data:session`
The model `AuthInfo` of lot L2 is deleted, because `Account` holds the same information. The names of the permissions are converted in one file, `model/SessionModels.kt`. `SessionRepository.fetchAuthInfo(token): AuthInfo` becomes `fetchAccount(token): Account`, and `saveSession` takes an `Account` in place of the `AuthInfo`. `SessionRemoteDataSource.fetchAuthInfo`, which gives the DTO, does not change.

File `data/session/src/main/kotlin/org/vndba/data/session/SessionRepository.kt`, two functions are added, and the body of `withToken` changes as [behaviour](behaviour.md#the-guard-of-the-logout) says:
```kotlin
/**
 * `GET /authinfo` with [token], then stores the username and the permissions if [token] is still the stored one.
 * Returns the account that VNDB described. It never changes the token, the user id, `expired` or the list owner.
 */
suspend fun refreshAccount(token: String): Account

/**
 * Runs [block] while no block of [withToken] runs: cancels the ones in progress, waits for their end, then calls
 * [block]. A [withToken] called meanwhile waits for the end of [block], then reads the stored session. One guard runs at
 * a time. A failure of [block] is rethrown, and the guard ends. Never call it from a block of [withToken], nor
 * [withToken] from [block]: each would wait for the other for ever.
 */
suspend fun <T> withoutOperations(block: suspend () -> T): T

/** Its signature does not change. Its KDoc gains: stopped by [withoutOperations], it throws `SessionException.NotConnected`. */
suspend fun <T> withToken(block: suspend (token: String) -> T): T
```
File `data/session/src/main/kotlin/org/vndba/data/session/datastore/SessionDataStoreDataSource.kt`, one function is added:
```kotlin
/** Writes the two values when the stored `TOKEN` equals [ifToken]; does nothing otherwise. One `edit`. */
suspend fun updateAccount(
    ifToken: String,
    username: String,
    permissions: Set<String>,
)
```
Module `:domain:session`, directory `domain/session/src/main/kotlin/org/vndba/domain/session/`. The signatures of the two use cases do not change. The bodies become:
```kotlin
// LogOutUseCase.kt
suspend operator fun invoke() {
    withContext(NonCancellable) {
        sessionRepository.withoutOperations {
            vnListRepository.clearList()
            vnDetailsRepository.clearDetailsCache()
            // The token goes last: if the process dies before this line, the user can still repeat the logout.
            sessionRepository.clearSession()
        }
    }
}

// LogInUseCase.kt, the block that follows `fetchAccount`
withContext(NonCancellable) {
    // No stored owner differs too: whose data is on the device is then unknown.
    if (sessionRepository.listOwnerId() != account.userId) {
        sessionRepository.withoutOperations {
            vnListRepository.clearList()
            vnDetailsRepository.clearDetailsCache()
            sessionRepository.saveSession(token, account)
        }
    } else {
        sessionRepository.saveSession(token, account)
    }
}
```
Guarantees:
1. Only `listread` and `listwrite` are kept: `Permissions` holds no other.
2. Equal values write no byte and give no new value of `session`.
3. Inside a block of `withToken`, the stored account does not change: a logout and a login to another account wait for the end of the block, which they cancel.
4. Without a guard, the blocks of `withToken` run in parallel, as before.

### 6. The use case: `:domain:vnlist` (new module)
`settings.gradle.kts` gains `include(":domain:vnlist")` after `include(":domain:web")`. File `domain/vnlist/build.gradle.kts` (created):
```kotlin
plugins {
    id("vndba.jvm.library")
}

dependencies {
    // `api`: `VnListSyncTrigger` and `VnListRepository` are in the public signatures.
    api(projects.data.vnlist)
    // `api`: `SessionRepository` is in the public constructor.
    api(projects.data.session)
    implementation(projects.core.logging)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.koin.core)

    testImplementation(projects.core.network)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.koin.test)
    testImplementation(libs.koin.test.junit4)
    testImplementation(libs.mockk)
}
```
Directory `domain/vnlist/src/main/kotlin/org/vndba/domain/vnlist/`. File `SyncVnListUseCase.kt` (created):
```kotlin
/**
 * Synchronises the list of the connected account. It does nothing without a connected session. The account is read
 * inside `withToken`, where it cannot change. An expected failure, a logout included, is swallowed, because `VnListRepository.syncState` and the session already show it; anything else is rethrown.
 */
class SyncVnListUseCase(
    private val sessionRepository: SessionRepository,
    private val vnListRepository: VnListRepository,
) {
    @Suppress("TooGenericExceptionCaught") // `ExpectedFailure` is an interface: it cannot be named in a catch.
    suspend operator fun invoke(trigger: VnListSyncTrigger) {
        try {
            sessionRepository.withToken { token ->
                val account =
                    (sessionRepository.session.first() as? Session.Connected)?.account ?: return@withToken
                vnListRepository.sync(token, account.userId, account.permissions.listRead, trigger) {
                    sessionRepository.refreshAccount(token).permissions.listRead
                }
            }
        } catch (e: Exception) {
            if (e !is ExpectedFailure) throw e
        }
    }
}
```
File `VnListDomainModule.kt` (created):
```kotlin
val vnListDomainModule: Module =
    module {
        includes(sessionDataModule, vnListDataModule)
        factoryOf(::SyncVnListUseCase)
    }
```

### 7. The startup reaction in `:app`
File `app/src/main/kotlin/org/vndba/app/AppViewModel.kt`. The constructor and `uiState` become:
```kotlin
class AppViewModel(
    sessionRepository: SessionRepository,
    private val syncVnList: SyncVnListUseCase,
    errorReporter: ErrorReporter,
    private val dispatchers: AppDispatchers,
) : ViewModel() {
    // `exceptionHandler` and `screen` are unchanged.

    /** The effect only starts the synchronisation, so the gate never waits for the network (`ARCH-STATE-17`). */
    private val sessionReaction: Flow<Session> =
        sessionRepository.session.onEachReporting(errorReporter) { session ->
            if (session is Session.Connected) {
                viewModelScope.launch(exceptionHandler + dispatchers.io) { syncVnList(VnListSyncTrigger.Automatic) }
            }
        }

    val uiState: StateFlow<AppUiState> =
        combine(screen, sessionReaction) { screen, _ -> AppUiState(screen = screen) }
            .flowOn(dispatchers.io)
            .stateIn(
                scope = viewModelScope + exceptionHandler,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = AppUiState(screen = AppScreen.Loading),
            )
}
```
`appModule` gains `vnListDomainModule` at the end of its `includes`. `app/build.gradle.kts` gains `implementation(projects.data.session)` and `implementation(projects.domain.vnlist)`, and loses `androidTestImplementation(projects.data.session)`, which the first one covers.

### 8. The banner of `:domain:designsystem`
File `domain/designsystem/src/main/kotlin/org/vndba/domain/designsystem/components/StatusBanner.kt` (created):
```kotlin
enum class StatusBannerTone { Info, Error }

/**
 * A persistent message above the content of a screen. The texts are prepared by the caller (`ARCH-STATE-11`). The
 * layout is in the behaviour of lot L5.
 */
@Composable
fun StatusBanner(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    tone: StatusBannerTone = StatusBannerTone.Info,
    icon: AppIcon? = null,
    action: StateAction? = null,
)
```

File `domain/designsystem/src/main/kotlin/org/vndba/domain/designsystem/icons/AppIcon.kt`: the entry `Info(R.drawable.ds_ic_info)` is added after `Offline(R.drawable.ds_ic_cloud_off)`. The drawable `ds_ic_info.xml` is a copy of `ds_ic_error.xml` with the path data `M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10 10,-4.48 10,-10S17.52,2 12,2zM13,17h-2v-6h2v6zM13,9h-2L11,7h2v2z`.

Module `:domain:web`, file `domain/web/src/main/kotlin/org/vndba/domain/web/VndbLinks.kt` (created). The constant leaves `LoginRoute.kt`, whose call does not change:
```kotlin
/**
 * The page of VNDB that lists and creates the tokens of the user. To migrate to the remote configuration in telemetry
 * lot T5, with this value as the default (docs/telemetry/lot-5.md, "Open points").
 */
const val TOKEN_PAGE_URL: String = "https://vndb.org/u/tokens"
```

### 9. My VN list: `:feature:vnlist`
Directory `feature/vnlist/src/main/kotlin/org/vndba/feature/vnlist/`. File `VnListUiState.kt` (replaced):
```kotlin
/** What the body of the screen shows. */
enum class VnListScreenStatus { Loading, NotConnected, TokenRejected, FirstSync, FirstSyncFailed, Empty, Content }

/** The failure of the last synchronisation, ready to be shown. */
data class VnListFailureUi(
    val isOffline: Boolean,
    val title: UiText,
    val message: UiText,
)

data class VnListUiState(
    val status: VnListScreenStatus,
    val isRefreshing: Boolean = false,
    val showLimitedAccess: Boolean = false,
    val failure: VnListFailureUi? = null,
    /** The number of entries. Not null for [VnListScreenStatus.Content] only. */
    val count: UiText? = null,
    /** The age of the list, or why it is incomplete. Not null for `Content` only. */
    val detail: UiText? = null,
)
```
Module `:core:common`, file `core/common/src/main/kotlin/org/vndba/core/common/InstantFormat.kt` (created): `fun Instant.formatTimeOrDateTime(now: Instant, zone: ZoneId): String`.

File `VnListViewModel.kt`:
```kotlin
class VnListViewModel(
    sessionRepository: SessionRepository,
    vnListRepository: VnListRepository,
    private val syncVnList: SyncVnListUseCase,
    private val clock: Clock,
    errorReporter: ErrorReporter,
    private val dispatchers: AppDispatchers,
) : ViewModel() {
    val uiState: StateFlow<VnListUiState>

    /** Pull-to-refresh and the "Retry" buttons. Ignored while a refresh asked by this function runs. */
    fun onRefresh()
}
```
File `VnListScreen.kt`: `fun VnListScreen(uiState: VnListUiState, onOpenLogin: () -> Unit, onOpenTokens: () -> Unit, onRefresh: () -> Unit, modifier: Modifier = Modifier)`. `VnListRoute(onOpenLogin, modifier)` keeps its signature, reads `val context = LocalContext.current`, and passes `onOpenTokens = { context.openCustomTab(TOKEN_PAGE_URL) }` and `viewModel::onRefresh`. `vnListFeatureModule` includes `sessionDataModule`, `vnListDataModule` and `vnListDomainModule`. The build file gains `implementation(projects.data.vnlist)`, `implementation(projects.domain.vnlist)`, `implementation(projects.domain.web)`.

Guarantee: lot L7 replaces the two texts of `Content` by the list, and keeps the statuses, the banners, `onRefresh` and `formatTimeOrDateTime`.

### 10. The shared test code (step 6)
Two new pure JVM modules hold test code only. They are two because `:app`, `:feature` and `:domain` may not depend on a `:support` module (`ARCH-DEP-10`), and because `:core` holds nothing specific to VNDB (`ARCH-DEP-3`).

Module `:core:testing`, package `org.vndba.core.testing`, directory `core/testing/src/main/kotlin/org/vndba/core/testing/`. `core/testing/build.gradle.kts` applies `vndba.jvm.library` and declares `api` on `projects.core.common`, `projects.core.info`, `projects.core.logging`, `libs.kotlinx.coroutines.test`, `libs.kotlinx.serialization.json`, `libs.ktor.client.mock` and `libs.junit`, and nothing else.

File `TestDoubles.kt`:
```kotlin
/** Keeps what was reported. */
class RecordingErrorReporter : ErrorReporter {
    val captured = mutableListOf<Throwable>()

    override suspend fun capture(throwable: Throwable) {
        captured += throwable
    }
}

/**
 * Both dispatchers are [dispatcher]. The default value shares the scheduler of `Dispatchers.Main`: a ViewModel test
 * creates this class after [MainDispatcherRule] has started (TEST-3), never in a field of the test class.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TestAppDispatchers(
    dispatcher: CoroutineDispatcher = UnconfinedTestDispatcher(),
) : AppDispatchers {
    override val io: CoroutineDispatcher = dispatcher
    override val default: CoroutineDispatcher = dispatcher
}

/** A release build unless a test asks for a debug build. */
class FakeAppInfo(
    override val isDebug: Boolean = false,
    override val versionName: String = "5.0.0",
    override val dataStoreDirectory: File = File(System.getProperty("java.io.tmpdir"), "fake-datastore"),
) : AppInfo

/** Counts how many times a block was dispatched on it, and runs the block at once. */
class CountingDispatcher : CoroutineDispatcher() {
    var count = 0
        private set

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        count++
        block.run()
    }
}

/** A clock that the test moves. Its zone is UTC. */
class MutableClock(
    var instant: Instant,
) : Clock() {
    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this

    override fun instant(): Instant = instant
}
```
File `MainDispatcherRule.kt`:
```kotlin
/**
 * Replaces `Dispatchers.Main` by an unconfined test dispatcher during each test (TEST-3). Every test that creates a
 * ViewModel declares it. The rules run before the `@Before` functions.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(UnconfinedTestDispatcher())

    override fun finished(description: Description) = Dispatchers.resetMain()
}
```
File `HttpFixtures.kt`:
```kotlin
fun MockRequestHandleScope.jsonResponse(
    body: String,
    status: HttpStatusCode = HttpStatusCode.OK,
): HttpResponseData = respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))

fun HttpRequestData.bodyJson(): JsonElement = Json.parseToJsonElement((body as TextContent).text)

/** The text of a file of `src/test/resources/fixtures/` of the module that runs the test. */
fun fixture(name: String): String =
    requireNotNull(RecordingErrorReporter::class.java.classLoader.getResource("fixtures/$name")) { "Missing fixture $name" }.readText()
```

Module `:support:vndbtesting`, package `org.vndba.support.vndbtesting`, directory `support/vndbtesting/src/main/kotlin/org/vndba/support/vndbtesting/`. `support/vndbtesting/build.gradle.kts` applies `vndba.jvm.library` and declares `api` on `projects.core.testing`, `projects.support.vndbclient` and `libs.koin.core`, and `implementation` on `libs.junit`, `libs.ktor.client.content.negotiation` and `libs.ktor.serialization.kotlinx.json`, and nothing else.

File `FakeVndbServer.kt`:
```kotlin
/**
 * VNDB for a unit test. [module] is loaded after the real Koin module, whose network it replaces by a [MockEngine]: Koin
 * then builds the `VndbApi`, and every class above it, from the real definitions (TEST-13).
 */
class FakeVndbServer(
    settings: VndbClientSettings = VndbClientSettings(),
    timeSource: TimeSource.WithComparableMarks = TimeSource.Monotonic,
    /** What Koin gives as `ErrorReporter`. Null: [reporter]. */
    errorReporter: ErrorReporter? = null,
    /** The answer to the next requests. A test can replace it at any time. */
    @Volatile var answer: MockRequestHandler = { error("This test must not send a request") },
) {
    val reporter: RecordingErrorReporter = RecordingErrorReporter()
    val engine: MockEngine = MockEngine { request -> answer(request) }
    val requests: List<HttpRequestData> get() = engine.requestHistory

    val module: Module =
        module {
            single { settings }
            single<ErrorReporter> { errorReporter ?: reporter }
            single {
                // The same `ContentNegotiation` as `createHttpClient`.
                val client =
                    HttpClient(engine) {
                        expectSuccess = false
                        followRedirects = false
                        install(ContentNegotiation) { json(NetworkJson) }
                    }
                HttpCaller(
                    client = client,
                    bucket = TokenBucket(settings.bucketCapacity, settings.bucketRefillInterval, timeSource),
                    retryPolicy = RetryPolicy(settings.maxRetries, settings.backoff, settings.maxRetryAfter),
                    maxErrorBodyChars = settings.maxErrorBodyChars,
                )
            }
            // Not `singleOf`: it would ask Koin for the `Json`, which has a default value.
            single { VndbApi(get(), get(), get(), get()) }
        }
}
```
File `LiveVndb.kt`:
```kotlin
/**
 * The real VNDB of a contract test (`API-TEST-3`), loaded after the real Koin module. It gives only what `:app`
 * provides, and an HTTP client with a test `User-Agent`: Koin builds the `VndbApi` with the code of the app (TEST-13).
 */
fun liveVndbModule(): Module =
    module {
        single<AppInfo> { FakeAppInfo() }
        single<ErrorReporter> { RecordingErrorReporter() }
        single(named(VNDB_OKHTTP_CLIENT)) {
            createOkHttpClient(userAgent = "VNDBA-contract-test", callTimeout = Duration.ZERO)
        }
    }

/** The token of the environment, or a skipped test (`API-TEST-4`). It is never printed or put in a message. */
fun requireToken(): String {
    val token = System.getenv("VNDB_TOKEN")
    assumeTrue("VNDB_TOKEN is not set", !token.isNullOrBlank())
    return token
}
```

The one change of production code. Module `:data:session`, file `SessionDataModule.kt`: the scope of the store becomes a definition, so that a test replaces it and ends it as the death of the process does. The scope is the same as before.
```kotlin
/** The qualifier of the scope in which the DataStore of the session lives. A test replaces it. */
internal const val SESSION_STORE_SCOPE: String = "session-store"

val sessionDataModule: Module =
    module {
        includes(vndbClientModule)
        singleOf(::SessionRemoteDataSource)
        single<CoroutineScope>(named(SESSION_STORE_SCOPE)) {
            val dispatchers = get<AppDispatchers>()
            val handler =
                errorReportingExceptionHandler(get<ErrorReporter>(), CoroutineScope(SupervisorJob() + dispatchers.io))
            CoroutineScope(SupervisorJob() + dispatchers.io + handler)
        }
        // The DataStore is not a definition of its own: only the DataSource may touch the file (ARCH-MOD-12).
        single {
            val errorReporter = get<ErrorReporter>()
            val scope = get<CoroutineScope>(named(SESSION_STORE_SCOPE))
            SessionDataStoreDataSource(
                createSessionDataStore(
                    directory = get<AppInfo>().dataStoreDirectory,
                    scope = scope,
                    aead = get(),
                    onCorruption = { scope.launch { errorReporter.capture(it) } },
                ),
            )
        }
        singleOf(::SessionRepository)
    }
```

The guard of the module graph. File `build-logic/convention/src/main/kotlin/ModuleGraphRules.kt`: `checkEdges` returns `(matrixViolations(unique) + testModuleViolations(unique) + cycleViolations(unique)).sorted()`, with:
```kotlin
/** The modules that hold test code only (ARCH-DEP-11). */
val TEST_MODULES: Set<String> = setOf(":core:testing", ":support:vndbtesting")

private fun testModuleViolations(edges: List<ModuleEdge>): List<String> =
    edges
        .filter { it.to in TEST_MODULES && it.from !in TEST_MODULES }
        .map { "${it.from} -> ${it.to} is forbidden: a module of test code is reached by test classpaths only (ARCH-DEP-11)${how(it)}" }
```
`checkModuleGraph` reads the production classpaths only, so a `testImplementation` is never an edge.

The architecture test 21. File `app/src/test/kotlin/org/vndba/app/architecture/ArchitectureRules.kt`:
```kotlin
// Test 21 (TEST-13): a unit test or a contract test takes a class of Koin from Koin
private val unitTestPattern = Regex(""".*?/(app|(?:feature|domain|data|support|core)/[^/]+)/src/test/.*\.kt""")

fun unitTestFiles(scope: KoScope): List<KoFileDeclaration> =
    scope.files.filter { file ->
        val path = file.path.replace('\\', '/')
        unitTestPattern.matches(path) && "/build/" !in path && "/app/architecture/" !in path
    }

private val constructorDefinition = Regex("""\b(?:single|factory|scoped|viewModel)Of\(\s*::(\w+)""")
private val injectedSuffix = Regex(""".+(Repository|DataSource|UseCase|ViewModel)""")

/** The classes of the production code that Koin creates: by a constructor definition, by their suffix, and `VndbApi`. */
fun classesDefinedInKoin(scope: KoScope): Set<String> =
    productionFiles(scope).flatMap { file ->
        constructorDefinition.findAll(file.code()).map { it.groupValues[1] }.toList() +
            file.allClasses().map { it.name }.filter { injectedSuffix.matches(it) }
    }.toSet() + "VndbApi"

fun classesOfKoinBuiltByHandInUnitTests(scope: KoScope): List<String> {
    val call = Regex("(?<![\\w:])(" + classesDefinedInKoin(scope).joinToString("|") + ")\\s*\\(")
    return unitTestFiles(scope).flatMap { file ->
        call.findAll(file.code()).map { "${file.path}: ${it.groupValues[1]} is built by hand, get it from Koin (TEST-13)" }.toList()
    }
}
```
The lookbehind lets `singleOf(::VnListRepository)` pass: a test module can define a class, Koin still creates it.

Guarantee: every later lot uses `FakeVndbServer` and the doubles of `:core:testing`. A double that a second module needs moves to one of the two modules in the pull request that needs it.

The guide for the later lots. Step 6 adds this text to `docs/process/testing.md`, at the end of the section "Koin tests":
````markdown
### Shared test code
Two modules hold the test code that more than one module needs (`ARCH-DEP-11`, [ADR 0028](../decisions/0028-shared-test-modules.md)). Use them, and do not write a private copy of what they hold.

| Module under test | Declares | Gets |
|---|---|---|
| A `:data` or `:support` module that sends requests to VNDB | `testImplementation(projects.support.vndbtesting)` | `FakeVndbServer`, `liveVndbModule`, `requireToken`, and all of `:core:testing` |
| Any other module | `testImplementation(projects.core.testing)` | `MainDispatcherRule`, `RecordingErrorReporter`, `TestAppDispatchers`, `FakeAppInfo`, `CountingDispatcher`, `MutableClock`, `jsonResponse`, `bodyJson`, `fixture` |

- A module whose tests use Koin also declares `testImplementation(libs.koin.test)` and `testImplementation(libs.koin.test.junit4)`. A production configuration that reaches one of the two modules makes `checkModuleGraph` fail.
- The standard test of a class that calls VNDB. `server.module` is loaded after the real module, because the last definition wins:
  ```kotlin
  class StatsRemoteDataSourceTest : KoinTest {
      private val server = FakeVndbServer()

      @get:Rule val koinRule =
          KoinTestRule.create {
              modules(statsDataModule)
              modules(server.module)
          }

      private val dataSource: StatsRemoteDataSource by inject()

      @Test
      fun getsStatsWithoutAToken() =
          runTest {
              server.answer = { jsonResponse(fixture("real-stats.json")) }

              dataSource.fetchStats()

              assertNull(server.requests.single().headers[HttpHeaders.Authorization])
          }
  }
  ```
- A request that the test did not prepare fails: `server.answer` throws until the test sets it. `server.reporter.captured` holds what was reported.
- A ViewModel test declares `@get:Rule val mainDispatcherRule = MainDispatcherRule()`, which sets and resets `Dispatchers.Main`, and never calls `Dispatchers.setMain` itself. It loads the Koin module of the feature, mocks the Repositories and use cases (`TEST-12`), and calls `get()` in the test method. `TestAppDispatchers()` is created after the rule has started: a Koin definition does it, a field of the test class does not.
- A test that needs more than one instance, or the dispatcher of its `testScheduler`, opens a `koinApplication` in a harness that closes it (`TEST-10`). `SyncHarness` of `:data:vnlist` is the example.
- A contract test follows the same pattern, with `modules(liveVndbModule())` in place of `modules(server.module)`: Koin builds the `VndbApi` of the app over the real network. It takes its token from `requireToken()`.
- A new double stays in `TestSupport.kt` of its module while one module uses it. The pull request in which a second module needs it moves it: to `:core:testing` if it is generic, to `:support:vndbtesting` if it knows VNDB (`ARCH-DEP-3`).
- `FakeVndb` of `:app` is not one of these doubles: it is the server of the instrumented tests, over the real HTTP stack.
````

## Invariants
| ID | Invariant (always true) | Tested by |
|---|---|---|
| L5-I1 | When a run that did a full read succeeds, the local entries are exactly the entries that VNDB returned | `VnListSyncTest.aFirstSyncMirrorsTheWholeList`, `VnListSyncTest.aManualSyncRemovesWhatVndbNoLongerReturns` in [tests](tests.md#tests) |
| L5-I2 | `lastSyncedAt` is null until a run has succeeded, and never changes when a run fails | `VnListSyncTest.aFirstSyncThatFailsLeavesAnIncompleteList` in [tests](tests.md#tests) |
| L5-I3 | The entries of an incremental read and the new watermark are written together or not at all | `VnListSyncTest.anInterruptedIncrementalReadSavesNothing` in [tests](tests.md#tests) |
| L5-I4 | The incremental read stops at the first entry whose `lastmod` is strictly lower than the watermark, and saves every entry before it, the equal ones included | `VnListSyncTest.theIncrementalReadStopsAtAStrictlyLowerLastmod` in [tests](tests.md#tests) |
| L5-I5 | A page of a full read removes local entries only inside its own range of ids | `VnListDaoTest.aFullReadPageRemovesOnlyInsideItsRange` in [tests](tests.md#tests) |
| L5-I6 | An interrupted first synchronisation goes on after the last saved id | `VnListSyncTest.anInterruptedFirstSyncResumesAfterTheLastSavedPage` in [tests](tests.md#tests) |
| L5-I7 | The full read is skipped, resumed or restarted as the table of [behaviour](behaviour.md#the-full-read-plan) says | `VnListSyncPlanTest.everyCaseOfTheFullReadPlan` in [tests](tests.md#tests) |
| L5-I8 | An automatic synchronisation of a fresh list sends no request | `VnListSyncPlanTest.theBoundsOfFreshness`, `VnListSyncTest.anAutomaticSyncOfAFreshListSendsNoRequest` in [tests](tests.md#tests) |
| L5-I9 | One run exists at a time | `VnListSyncConcurrencyTest.twoCallsShareOneRun` in [tests](tests.md#tests) |
| L5-I10 | The local list never mixes two accounts | `VnListSyncConcurrencyTest.anotherOwnerCancelsTheRunAndClearsTheList` in [tests](tests.md#tests) |
| L5-I11 | After `clearList()` the five tables are empty and no run writes again | `VnListSyncConcurrencyTest.clearListStopsTheRun` in [tests](tests.md#tests) |
| L5-I12 | Every failure has one state, and a rejected token or a cancellation is not a failure of the synchronisation | `VnListSyncTest.everyFailureMapsToOneState`, `VnListSyncConcurrencyTest.aCancelledRunIsNotAFailure` in [tests](tests.md#tests) |
| L5-I13 | A page that breaks the order of the ids, or that is empty while `more` is true, removes nothing | `VnListSyncTest.anInvalidPageRemovesNothing` in [tests](tests.md#tests) |
| L5-I14 | A change of the permission `listread` causes a full read from the start | `VnListSyncTest.theMirrorFollowsThePermission` in [tests](tests.md#tests) |
| L5-I15 | A synchronisation sends no request other than `GET` and `POST /ulist` | `VnListSyncTest.aFirstSyncMirrorsTheWholeList` in [tests](tests.md#tests) |
| L5-I16 | The label 0 counts the entries whose only label, if any, is 7 | `VnListDaoTest.labelZeroCountsTheEntriesWithoutALabelOtherThanVoted` in [tests](tests.md#tests) |
| L5-I17 | `refreshAccount` changes the username and the permissions of the stored token only | `SessionRepositoryTest.refreshAccountUpdatesTheStoredAccount`, `SessionRepositoryTest.refreshAccountOfAReplacedTokenWritesNothing` in [tests](tests.md#tests) |
| L5-I18 | Nothing is synchronised without a connected session | `SyncVnListUseCaseTest.nothingRunsWithoutAConnectedSession` in [tests](tests.md#tests) |
| L5-I19 | The start of the app never waits for a synchronisation | `AppViewModelTest.theGateDoesNotWaitForTheSync` in [tests](tests.md#tests) |
| L5-I20 | A local list that is incomplete is never shown as complete | `VnListViewModelTest.everyStatusOfAConnectedSession` in [tests](tests.md#tests) |
| L5-I21 | One refresh of the user runs at a time, and the pull indicator is shown for at least 500 ms | `VnListViewModelTest.oneRefreshRunsAtATime` in [tests](tests.md#tests) |
| L5-I22 | The failure banner stays until a synchronisation succeeds, and the limited-access banner until the permission is back | `VnListViewModelTest.theBannersFollowTheFailureAndThePermission` in [tests](tests.md#tests) |
| L5-I23 | During a logout, and during a login to another account, no block of `withToken` runs, from the first erase to the last write | `SessionRepositoryTest.theGuardStopsTheRunningOperations`, `SessionRepositoryTest.anOperationWaitsForTheEndOfTheGuard`, `LogOutUseCaseTest.theStepsRunInsideTheGuard`, `LogInUseCaseTest.anotherAccountIsStoredInsideTheGuard` in [tests](tests.md#tests) |
