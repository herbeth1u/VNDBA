package org.vndba.data.vndetails.remote

import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.JsonObject
import org.vndba.support.vndbclient.CharacterSort
import org.vndba.support.vndbclient.IdFilter
import org.vndba.support.vndbclient.ReleaseSort
import org.vndba.support.vndbclient.VnOfFilter
import org.vndba.support.vndbclient.VnSort
import org.vndba.support.vndbclient.VndbApi
import org.vndba.support.vndbclient.VndbEndpoint
import org.vndba.support.vndbclient.VndbPage
import org.vndba.support.vndbclient.characterQuery
import org.vndba.support.vndbclient.releaseQuery
import org.vndba.support.vndbclient.vnQuery
import org.vndba.support.vndbmodel.VnId

private const val PAGE_SIZE = 100

internal class VnDetailsRemoteDataSource(
    private val api: VndbApi,
) {
    /**
     * One `POST /vn` with [VN_DETAILS], filter `["id","=",id]`, 1 result; null when `results` is empty. The six parts
     * are decoded from the one element, and a failure of any of them is a `Malformed` error: never a partial result.
     */
    suspend fun fetchDetails(id: VnId): VnDetailsDto? {
        val page = api.query<JsonObject>(vnQuery(VN_DETAILS, IdFilter(id), VnSort.Id, false, 1, 1))
        val element = page.results.firstOrNull() ?: return null
        return VnDetailsDto(
            summary = api.decode<VnSummaryDto>(element, VndbEndpoint.Vn),
            tags = api.decode<VnTagsDto>(element, VndbEndpoint.Vn),
            screenshots = api.decode<VnScreenshotsDto>(element, VndbEndpoint.Vn),
            staff = api.decode<VnStaffDto>(element, VndbEndpoint.Vn),
            relations = api.decode<VnRelationsDto>(element, VndbEndpoint.Vn),
            links = api.decode<VnLinksDto>(element, VndbEndpoint.Vn),
        )
    }

    /** [CHARACTER_DETAILS], filter `["vn","=",["id","=",id]]`, sort `id`, 100 results per page. */
    fun characterPages(id: VnId): Flow<VndbPage<CharacterDto>> =
        api.pages<CharacterDto>(
            characterQuery(CHARACTER_DETAILS, VnOfFilter(id), CharacterSort.Id, false, PAGE_SIZE, 1),
        )

    /** [RELEASE_DETAILS], filter `["vn","=",["id","=",id]]`, sort `released`, 100 results per page. */
    fun releasePages(id: VnId): Flow<VndbPage<ReleaseDto>> =
        api.pages<ReleaseDto>(
            releaseQuery(RELEASE_DETAILS, VnOfFilter(id), ReleaseSort.Released, false, PAGE_SIZE, 1),
        )
}
