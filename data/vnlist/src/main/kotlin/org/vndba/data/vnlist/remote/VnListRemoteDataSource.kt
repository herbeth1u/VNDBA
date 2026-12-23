package org.vndba.data.vnlist.remote

import kotlinx.coroutines.flow.Flow
import org.vndba.support.vndbclient.IdAfterFilter
import org.vndba.support.vndbclient.UlistSort
import org.vndba.support.vndbclient.VndbApi
import org.vndba.support.vndbclient.VndbAuth
import org.vndba.support.vndbclient.VndbPage
import org.vndba.support.vndbclient.ulistQuery
import org.vndba.support.vndbmodel.VnId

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

    /**
     * [LIST_CARD], sort `id` ascending, at most 100 entries: those whose id is strictly greater than [after], or the
     * first ones when [after] is null (`v0` is refused, `API-PIT-39`). `more` says whether an entry with a greater id
     * remains.
     */
    suspend fun entriesAfter(
        token: String,
        after: VnId?,
    ): VndbPage<UlistEntryDto> =
        api.query<UlistEntryDto>(
            ulistQuery(LIST_CARD, after?.let(::IdAfterFilter), UlistSort.Id, false, PAGE_SIZE, 1),
            VndbAuth.Token(token),
        )

    /** [LIST_CARD], sort `lastmod` descending, 100 results per page (incremental synchronisation). */
    fun recentEntryPages(token: String): Flow<VndbPage<UlistEntryDto>> =
        api.pages<UlistEntryDto>(
            ulistQuery(LIST_CARD, null, UlistSort.LastMod, true, PAGE_SIZE, 1),
            VndbAuth.Token(token),
        )
}
