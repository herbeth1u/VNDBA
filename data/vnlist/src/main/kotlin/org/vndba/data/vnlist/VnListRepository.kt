package org.vndba.data.vnlist

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.vndba.core.common.AppDispatchers
import org.vndba.data.vnlist.model.UlistEntry
import org.vndba.data.vnlist.model.UlistLabel
import org.vndba.data.vnlist.model.UlistSweepEntry
import org.vndba.data.vnlist.model.VnLabel
import org.vndba.data.vnlist.model.VnListCard
import org.vndba.data.vnlist.remote.VnListRemoteDataSource
import org.vndba.data.vnlist.remote.toModel
import org.vndba.support.vndbclient.toPage
import org.vndba.support.vndbmodel.Page
import org.vndba.support.vndbmodel.VnId
import java.time.Instant

/**
 * What a feature sees of the VNDB list: models and [Page] only, never a DTO or an entity (`L2-I16`, ARCH-MOD-4). The
 * page flows read every page until the API has no more and never stop early: stopping at a `lastmod` already known is
 * the work of lot L5. The Repository is the only orchestrator of the two sources (ARCH-DATA-16): it converts the DTOs
 * of the remote source to models, and hands the models to the database source.
 *
 * Two functions fetch and save in one call, because nothing happens between the two: [refreshLabels] and
 * [refreshAllEntries]. Every other fetch is followed by a decision (the stop on `lastmod`, the deletion sweep), so
 * [recentEntryPages] and [sweepPages] stay apart from [saveEntries] and [deleteEntries], which an edit uses too.
 * Lot L5 decides whether the visibility of these primitives can be narrowed and the surface simplified further.
 *
 * Every `suspend` function runs on the injected IO dispatcher, and so do the two flows (ARCH-STATE-18).
 */
@Suppress("TooManyFunctions") // The remote functions of lot L2 and the local ones of lot L3 are one contract.
class VnListRepository internal constructor(
    private val remote: VnListRemoteDataSource,
    private val local: VnListDatabaseDataSource,
    private val dispatchers: AppDispatchers,
) {
    /**
     * Reads the labels of the account and replaces the local ones with them (labels are read at every synchronisation,
     * `API-SYNC-2`). On an error nothing is saved and the error is rethrown unchanged.
     */
    suspend fun refreshLabels(token: String) = withContext(dispatchers.io) { local.saveLabels(fetchLabels(token)) }

    /**
     * Reads every entry, sorted by `id` ascending, and saves each page as it arrives, one transaction per page (first
     * synchronisation, `API-SYNC-2`). On an error the pages already saved stay: marking a partial mirror and resuming
     * are the work of lot L5.
     */
    suspend fun refreshAllEntries(token: String) =
        withContext(dispatchers.io) { entryPages(token).collect { page -> local.saveEntries(page.items) } }

    internal suspend fun fetchLabels(token: String): List<UlistLabel> =
        remote.fetchLabels(token).labels.map { it.toModel() }

    /** Every entry, sorted by `id` ascending. A cold flow. */
    internal fun entryPages(token: String): Flow<Page<UlistEntry>> =
        remote.entryPages(token).map { page -> page.toPage { it.toModel() } }

    /** Every entry, sorted by `lastmod` descending (incremental synchronisation). A cold flow. */
    fun recentEntryPages(token: String): Flow<Page<UlistEntry>> =
        remote.recentEntryPages(token).map { page -> page.toPage { it.toModel() } }

    /** The identifier and the last modification of every entry (deletion sweep). A cold flow. */
    fun sweepPages(token: String): Flow<Page<UlistSweepEntry>> =
        remote.sweepPages(token).map { page -> page.toPage { it.toModel() } }

    /** Every entry as a card, ordered by id ascending. A cold flow that emits again after every change. */
    fun observeCards(): Flow<List<VnListCard>> = local.observeCards().flowOn(dispatchers.io)

    /** Every label with its local count, ordered by id ascending. */
    fun observeLabels(): Flow<List<VnLabel>> = local.observeLabels().flowOn(dispatchers.io)

    /** Writes the entries and replaces the label links of each of them. One transaction per call. Edits use it too. */
    suspend fun saveEntries(entries: List<UlistEntry>) = withContext(dispatchers.io) { local.saveEntries(entries) }

    /** Replaces the whole set of labels. `UlistLabel.count` is ignored. */
    internal suspend fun saveLabels(labels: List<UlistLabel>) = withContext(dispatchers.io) { local.saveLabels(labels) }

    /** Removes the entries, their VN rows and their label links. An id that is not in the list is ignored. */
    suspend fun deleteEntries(ids: Set<VnId>) = withContext(dispatchers.io) { local.deleteEntries(ids) }

    suspend fun entryIds(): Set<VnId> = withContext(dispatchers.io) { local.entryIds() }

    /** The highest `lastmod` of the list, or null when the list is empty. */
    suspend fun highestLastmod(): Instant? = withContext(dispatchers.io) { local.highestLastmod() }

    suspend fun entryCount(): Int = withContext(dispatchers.io) { local.entryCount() }

    /** Erases the four tables: used at logout (`SEC-6`). */
    suspend fun clearList() = withContext(dispatchers.io) { local.clear() }
}
