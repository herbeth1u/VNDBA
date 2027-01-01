package org.vndba.data.vnlist

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.flow.transformWhile
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.vndba.core.common.AppDispatchers
import org.vndba.core.common.epochSecond
import org.vndba.core.logging.ExpectedFailure
import org.vndba.core.network.NetworkException
import org.vndba.data.vnlist.model.ListSyncRecord
import org.vndba.data.vnlist.model.UlistEntry
import org.vndba.data.vnlist.model.VnLabel
import org.vndba.data.vnlist.model.VnListCard
import org.vndba.data.vnlist.model.VnListEntry
import org.vndba.data.vnlist.model.VnListSyncAges
import org.vndba.data.vnlist.model.VnListSyncFailure
import org.vndba.data.vnlist.model.VnListSyncState
import org.vndba.data.vnlist.model.VnListSyncTrigger
import org.vndba.data.vnlist.remote.VnListRemoteDataSource
import org.vndba.data.vnlist.remote.toModel
import org.vndba.support.vndbclient.toPage
import org.vndba.support.vndbmodel.Page
import org.vndba.support.vndbmodel.VnId
import java.time.Clock
import java.time.Instant

/**
 * What the other modules see of the VNDB list: a local mirror to observe, and one function that brings it up to date
 * (ADR 0027). The Repository is the only orchestrator of the two sources (ARCH-DATA-16): it converts the DTOs of the
 * remote source to models, and hands the models to the database source.
 *
 * Every function and flow runs on the injected IO dispatcher (ARCH-STATE-18). Nothing here writes to VNDB
 * (`API-SYNC-1`).
 */
@Suppress("TooManyFunctions") // One function per read or update of the list: they are the contracts of the lots.
class VnListRepository internal constructor(
    private val remote: VnListRemoteDataSource,
    private val local: VnListDatabaseDataSource,
    private val dispatchers: AppDispatchers,
    private val clock: Clock,
    private val criteriaRepository: VnListCriteriaRepository,
) {
    /** Guards [running]. A run never takes it, so a wait for a run inside the lock cannot block that run. */
    private val mutex = Mutex()
    private var running: Run? = null
    private val status = MutableStateFlow(RunStatus())

    /** The state of the synchronisation. A cold flow that emits the current state, then every change. */
    val syncState: Flow<VnListSyncState>
        get() =
            combine(status, local.observeSyncRecord()) { status, record ->
                VnListSyncState(
                    isSyncing = status.isSyncing,
                    lastSyncedAt = record?.syncedAt?.let(Instant::ofEpochSecond),
                    failure = status.failure,
                )
            }.distinctUntilChanged().flowOn(dispatchers.io)

    /**
     * Mirrors the list of the account [ownerId] into the local database, and returns when the run has ended. One run
     * exists at a time: a second call for the same account waits for it and returns normally, whatever its result. A
     * call for another account cancels it.
     *
     * [canReadPrivate] is the stored permission `listread`. [refreshCanReadPrivate] reads it from VNDB: it is called
     * once, before the first request of the list, and never when the list is fresh. A run that is joined keeps the
     * [ages] of the call that started it.
     *
     * The call that started the run rethrows its failure, after [syncState] shows it.
     */
    @Suppress("LongParameterList") // The signature is fixed by the contracts of the lots L5 and LT.
    suspend fun sync(
        token: String,
        ownerId: String,
        canReadPrivate: Boolean,
        trigger: VnListSyncTrigger,
        ages: VnListSyncAges,
        refreshCanReadPrivate: suspend () -> Boolean,
    ) {
        val manual = trigger == VnListSyncTrigger.Manual
        withContext(dispatchers.io) {
            coroutineScope {
                do {
                    val joined =
                        joinOrStart(ownerId, manual) { run ->
                            execute(run, token, canReadPrivate, ages, refreshCanReadPrivate)
                        }
                    // Outside the lock. A failure of the joined run is thrown to the call that started it, not here.
                    joined?.job?.join()
                    // The joined run had already decided to do no full read: a pull always gets one.
                } while (manual && joined?.skippedFullRead == true)
            }
        }
    }

    /** The number of local entries, then every change of it. */
    fun observeEntryCount(): Flow<Int> = local.observeEntryCount().flowOn(dispatchers.io)

    /** Every entry as a card, ordered by id ascending. A cold flow that emits again after every change. */
    fun observeCards(): Flow<List<VnListCard>> = local.observeCards().flowOn(dispatchers.io)

    /** The entry of the VN [id], or null when it is not in the list. A cold flow that emits after every change. */
    fun observeEntry(id: VnId): Flow<VnListEntry?> =
        local.observeEntry(id).distinctUntilChanged().flowOn(dispatchers.io)

    /**
     * The entries of the visual novels [ids] that are in the list. An id that is absent from the map is not in it. A
     * cold flow that emits after every change of one of them. An empty set makes no query.
     */
    fun observeEntries(ids: Set<VnId>): Flow<Map<VnId, VnListEntry>> =
        if (ids.isEmpty()) {
            flowOf(emptyMap())
        } else {
            local.observeEntries(ids).distinctUntilChanged().flowOn(dispatchers.io)
        }

    /** Every label with its local count, ordered by id ascending. The label 0 counts as VNDB does (`API-PIT-23`). */
    fun observeLabels(): Flow<List<VnLabel>> = local.observeLabels().flowOn(dispatchers.io)

    /**
     * Cancels the run in progress, waits for its end, then erases the five tables, forgets the last failure and removes
     * the filters: used at logout (`SEC-6`).
     */
    suspend fun clearList() =
        withContext(dispatchers.io) {
            mutex.withLock {
                running?.job?.cancelAndJoin()
                running = null
                local.clear()
                status.value = RunStatus()
                criteriaRepository.clearFilters()
            }
        }

    /** Returns the run of [ownerId] in progress, or starts [body] as a child of this scope and returns null. */
    private suspend fun CoroutineScope.joinOrStart(
        ownerId: String,
        manual: Boolean,
        body: suspend (Run) -> Unit,
    ): Run? =
        mutex.withLock {
            val current = running?.takeUnless { it.job.isCompleted }
            if (current != null && current.ownerId == ownerId) {
                if (manual) current.fullReadRequested = true
                current
            } else {
                current?.job?.cancelAndJoin()
                val run = Run(ownerId, fullReadRequested = manual)
                run.job = launch { body(run) }
                running = run
                null
            }
        }

    @Suppress("TooGenericExceptionCaught") // Every failure is shown by `syncState`, then rethrown unchanged.
    private suspend fun execute(
        run: Run,
        token: String,
        canReadPrivate: Boolean,
        ages: VnListSyncAges,
        refreshCanReadPrivate: suspend () -> Boolean,
    ) {
        val stored = local.syncRecord()?.takeIf { it.ownerId == run.ownerId }
        // No record, or the one of another account: whose rows are on the device is then unknown.
        if (stored == null) local.clear()
        val isFresh =
            stored != null &&
                isFresh(stored, canReadPrivate, status.value.failure, clock.epochSecond(), ages.fresh)
        if (isFresh && !run.fullReadRequested) {
            run.skippedFullRead = true
            return
        }
        status.update { it.copy(isSyncing = true) }
        try {
            val readPrivate = refreshCanReadPrivate()
            local.saveLabels(remote.fetchLabels(token).labels.map { it.toModel() })
            val recent = incrementalRead(stored ?: ListSyncRecord(run.ownerId, listRead = readPrivate), token)
            val complete = fullRead(run, recent, readPrivate, token, ages.fullRead)
            local.saveSyncRecord(complete.copy(syncedAt = clock.epochSecond()))
            status.value = RunStatus()
        } catch (e: CancellationException) {
            status.update { it.copy(isSyncing = false) }
            throw e
        } catch (e: Exception) {
            status.value = RunStatus(failure = failureOf(e))
            throw e
        }
    }

    /**
     * Saves the entries changed since the watermark. Nothing is saved before the last page: the pages go from the
     * newest to the oldest, so an interruption after a save would hide the older changes for ever (`L5-I3`).
     */
    private suspend fun incrementalRead(
        record: ListSyncRecord,
        token: String,
    ): ListSyncRecord {
        val watermark = record.watermark
        val changed =
            remote
                .recentEntryPages(token)
                .transformWhile { page ->
                    // An entry that is equal to the watermark is read again: another one can share its second.
                    val recent = page.results.takeWhile { watermark == null || it.lastmod >= watermark }
                    emit(recent)
                    // Without a watermark one page is enough: the full read that follows brings the rest.
                    watermark != null && recent.size == page.results.size
                }.toList()
                .flatten()
        val saved = record.copy(watermark = changed.firstOrNull()?.lastmod ?: watermark ?: 0)
        local.saveRecentEntries(changed.map { it.toModel() }, saved)
        return saved
    }

    /** Reads the whole list by id when it is due, and removes the entries that VNDB does not return any more. */
    private suspend fun fullRead(
        run: Run,
        record: ListSyncRecord,
        readPrivate: Boolean,
        token: String,
        fullReadSeconds: Long,
    ): ListSyncRecord {
        var current =
            when (planFullRead(record, readPrivate, run.fullReadRequested, clock.epochSecond(), fullReadSeconds)) {
                FullReadPlan.Skip -> {
                    run.skippedFullRead = true
                    return record
                }

                FullReadPlan.Restart -> {
                    record
                        .copy(listRead = readPrivate, fullReadStartedAt = clock.epochSecond(), fullReadCursor = null)
                        .also { local.saveSyncRecord(it) }
                }

                is FullReadPlan.Resume -> {
                    record
                }
            }
        do {
            val after = current.fullReadCursor
            val page = remote.entriesAfter(token, after).toPage { it.toModel() }
            checkOrder(page, after)
            val through = if (page.hasMore) page.items.last().id else null
            current =
                if (page.hasMore) {
                    current.copy(fullReadCursor = through)
                } else {
                    current.copy(
                        fullReadAt = current.fullReadStartedAt,
                        fullReadStartedAt = null,
                        fullReadCursor = null,
                    )
                }
            local.saveFullReadPage(page.items, after, through, current)
        } while (page.hasMore)
        return current
    }
}

/** One run of the synchronisation. The two flags are read and written by the run and by the calls that join it. */
private class Run(
    val ownerId: String,
    @Volatile var fullReadRequested: Boolean,
) {
    lateinit var job: Job

    /** Set when the run decides that no full read is due. */
    @Volatile
    var skippedFullRead = false
}

private data class RunStatus(
    val isSyncing: Boolean = false,
    val failure: VnListSyncFailure? = null,
)

/** A page that breaks the order of the ids must remove nothing (`L5-I13`). No message holds an id or a title. */
private fun checkOrder(
    page: Page<UlistEntry>,
    after: VnId?,
) {
    check(page.items.isNotEmpty() || !page.hasMore) { "An empty page of /ulist says that more follow" }
    val ids = listOfNotNull(after?.number) + page.items.map { it.id.number }
    check(ids.zipWithNext().all { (previous, next) -> previous < next }) { "The ids of /ulist are not increasing" }
}

/** Null for a failure that belongs to the session, such as a rejected token (`L5-I12`). */
private fun failureOf(failure: Exception): VnListSyncFailure? =
    when (failure) {
        is NetworkException.Offline -> VnListSyncFailure.Offline
        is NetworkException.RateLimited -> VnListSyncFailure.RateLimited
        is NetworkException.Server -> VnListSyncFailure.Server
        is ExpectedFailure -> null
        else -> VnListSyncFailure.Unexpected
    }
