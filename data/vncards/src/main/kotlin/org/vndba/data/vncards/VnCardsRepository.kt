package org.vndba.data.vncards

import org.vndba.data.vncards.model.VnCard
import org.vndba.data.vncards.remote.VnCardsRemoteDataSource
import org.vndba.data.vncards.remote.toModel
import org.vndba.support.vndbclient.toPage
import org.vndba.support.vndbmodel.Page
import org.vndba.support.vndbmodel.ReleasedFilterValue

/** The cards of Search and of the four rankings: models and [Page] only, never a DTO (`L2-I16`). */
class VnCardsRepository internal constructor(
    private val remote: VnCardsRemoteDataSource,
) {
    suspend fun search(
        text: String,
        page: Int = 1,
    ): Page<VnCard> = remote.search(text, page).toPage { it.toModel() }

    suspend fun top(page: Int = 1): Page<VnCard> = remote.top(page).toPage { it.toModel() }

    suspend fun mostVoted(page: Int = 1): Page<VnCard> = remote.mostVoted(page).toPage { it.toModel() }

    suspend fun newlyAdded(page: Int = 1): Page<VnCard> = remote.newlyAdded(page).toPage { it.toModel() }

    suspend fun newlyReleased(
        until: ReleasedFilterValue,
        page: Int = 1,
    ): Page<VnCard> = remote.newlyReleased(until, page).toPage { it.toModel() }
}
