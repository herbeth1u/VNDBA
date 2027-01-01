package org.vndba.data.release.remote

import kotlinx.coroutines.flow.Flow
import org.vndba.support.vndbclient.ReleaseIdFilter
import org.vndba.support.vndbclient.ReleaseSort
import org.vndba.support.vndbclient.VnOfFilter
import org.vndba.support.vndbclient.VndbApi
import org.vndba.support.vndbclient.VndbPage
import org.vndba.support.vndbclient.releaseQuery
import org.vndba.support.vndbmodel.ReleaseId
import org.vndba.support.vndbmodel.VnId

private const val PAGE_SIZE = 100

internal class ReleaseRemoteDataSource(
    private val api: VndbApi,
) {
    /** [RELEASE_DETAILS], filter `["vn","=",["id","=",id]]`, sort `released`, 100 results per page. */
    fun releasePages(id: VnId): Flow<VndbPage<ReleaseDto>> =
        api.pages<ReleaseDto>(
            releaseQuery(RELEASE_DETAILS, VnOfFilter(id), ReleaseSort.Released, false, PAGE_SIZE, 1),
        )

    /** [RELEASE_DETAILS], filter `["id","=",id]`, 1 result; null when `results` is empty. */
    suspend fun fetchRelease(id: ReleaseId): ReleaseDto? =
        api
            .query<ReleaseDto>(releaseQuery(RELEASE_DETAILS, ReleaseIdFilter(id), ReleaseSort.Id, false, 1, 1))
            .results
            .firstOrNull()
}
