package org.vndba.data.vncards.remote

import org.vndba.support.vndbclient.OrderingOperator
import org.vndba.support.vndbclient.ReleasedFilter
import org.vndba.support.vndbclient.SearchFilter
import org.vndba.support.vndbclient.VnSort
import org.vndba.support.vndbclient.VndbApi
import org.vndba.support.vndbclient.VndbFilter
import org.vndba.support.vndbclient.VndbPage
import org.vndba.support.vndbclient.vnQuery
import org.vndba.support.vndbmodel.ReleasedFilterValue

private const val SEARCH_RESULTS = 20
private const val RANKING_RESULTS = 25

internal class VnCardsRemoteDataSource(
    private val api: VndbApi,
) {
    /** `["search","=",text]`, sort `searchrank`, 20 results per page. */
    suspend fun search(
        text: String,
        page: Int = 1,
    ): VndbPage<VnCardDto> = cards(SearchFilter(text), VnSort.SearchRank, false, SEARCH_RESULTS, page)

    /** No filter, sort `rating` descending, 25 results per page. */
    suspend fun top(page: Int = 1): VndbPage<VnCardDto> = cards(null, VnSort.Rating, true, RANKING_RESULTS, page)

    /** No filter, sort `votecount` descending, 25 results per page. */
    suspend fun mostVoted(page: Int = 1): VndbPage<VnCardDto> =
        cards(null, VnSort.VoteCount, true, RANKING_RESULTS, page)

    /** No filter, sort `id` descending, 25 results per page. */
    suspend fun newlyAdded(page: Int = 1): VndbPage<VnCardDto> = cards(null, VnSort.Id, true, RANKING_RESULTS, page)

    /** `["released","<=",until]`, sort `released` descending, 25 results per page. */
    suspend fun newlyReleased(
        until: ReleasedFilterValue,
        page: Int = 1,
    ): VndbPage<VnCardDto> =
        cards(ReleasedFilter(OrderingOperator.LessOrEqual, until), VnSort.Released, true, RANKING_RESULTS, page)

    private suspend fun cards(
        filter: VndbFilter?,
        sort: VnSort,
        reverse: Boolean,
        results: Int,
        page: Int,
    ): VndbPage<VnCardDto> = api.query<VnCardDto>(vnQuery(RANK_CARD, filter, sort, reverse, results, page))
}
