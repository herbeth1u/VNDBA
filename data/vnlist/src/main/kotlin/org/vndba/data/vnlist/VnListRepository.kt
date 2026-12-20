package org.vndba.data.vnlist

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.vndba.data.vnlist.model.UlistEntry
import org.vndba.data.vnlist.model.UlistLabel
import org.vndba.data.vnlist.model.UlistSweepEntry
import org.vndba.data.vnlist.remote.VnListRemoteDataSource
import org.vndba.data.vnlist.remote.toModel
import org.vndba.support.vndbclient.toPage
import org.vndba.support.vndbmodel.Page

/**
 * What a feature sees of the VNDB list: models and [Page] only, never a DTO or an entity (`L2-I16`, ARCH-MOD-4). The
 * three page flows read every page until the API has no more and never stop early: stopping at a `lastmod` already
 * known is the work of lot L5. Lot L3 gives this class its local source.
 */
class VnListRepository internal constructor(
    private val remote: VnListRemoteDataSource,
) {
    suspend fun fetchLabels(token: String): List<UlistLabel> = remote.fetchLabels(token).labels.map { it.toModel() }

    /** Every entry, sorted by `id` ascending (first synchronisation). A cold flow. */
    fun entryPages(token: String): Flow<Page<UlistEntry>> =
        remote.entryPages(token).map { page -> page.toPage { it.toModel() } }

    /** Every entry, sorted by `lastmod` descending (incremental synchronisation). A cold flow. */
    fun recentEntryPages(token: String): Flow<Page<UlistEntry>> =
        remote.recentEntryPages(token).map { page -> page.toPage { it.toModel() } }

    /** The identifier and the last modification of every entry (deletion sweep). A cold flow. */
    fun sweepPages(token: String): Flow<Page<UlistSweepEntry>> =
        remote.sweepPages(token).map { page -> page.toPage { it.toModel() } }
}
