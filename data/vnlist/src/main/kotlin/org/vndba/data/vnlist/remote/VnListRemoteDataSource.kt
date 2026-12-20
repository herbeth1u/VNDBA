package org.vndba.data.vnlist.remote

import kotlinx.coroutines.flow.Flow
import org.vndba.support.vndbclient.UlistSort
import org.vndba.support.vndbclient.VndbApi
import org.vndba.support.vndbclient.VndbAuth
import org.vndba.support.vndbclient.VndbPage
import org.vndba.support.vndbclient.ulistQuery

private const val PAGE_SIZE = 100

/**
 * The reads of the VNDB list. Every function builds its `VndbAuth.Token` when it is called, so a blank token throws
 * before any request and before a flow is collected. L2 sends no write request: `PATCH` and `DELETE` are lot L10.
 */
internal class VnListRemoteDataSource(
    private val api: VndbApi,
) {
    /** `GET /ulist_labels?fields=count`. */
    suspend fun fetchLabels(token: String): UlistLabelsDto =
        api.get<UlistLabelsDto>("/ulist_labels", mapOf("fields" to "count"), VndbAuth.Token(token))

    /** [LIST_CARD], sort `id` ascending, 100 results per page (first synchronisation). */
    fun entryPages(token: String): Flow<VndbPage<UlistEntryDto>> =
        api.pages<UlistEntryDto>(ulistQuery(LIST_CARD, null, UlistSort.Id, false, PAGE_SIZE, 1), VndbAuth.Token(token))

    /** [LIST_CARD], sort `lastmod` descending, 100 results per page (incremental synchronisation). */
    fun recentEntryPages(token: String): Flow<VndbPage<UlistEntryDto>> =
        api.pages<UlistEntryDto>(
            ulistQuery(LIST_CARD, null, UlistSort.LastMod, true, PAGE_SIZE, 1),
            VndbAuth.Token(token),
        )

    /** [LIST_SWEEP], sort `id` ascending, 100 results per page (deletion sweep). */
    fun sweepPages(token: String): Flow<VndbPage<UlistSweepDto>> =
        api.pages<UlistSweepDto>(ulistQuery(LIST_SWEEP, null, UlistSort.Id, false, PAGE_SIZE, 1), VndbAuth.Token(token))
}
