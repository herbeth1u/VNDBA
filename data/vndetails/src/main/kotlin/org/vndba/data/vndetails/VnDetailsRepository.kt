package org.vndba.data.vndetails

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.vndba.data.vndetails.model.VnCharacter
import org.vndba.data.vndetails.model.VnDetails
import org.vndba.data.vndetails.model.VnRelease
import org.vndba.data.vndetails.remote.VnDetailsRemoteDataSource
import org.vndba.data.vndetails.remote.toModel
import org.vndba.support.vndbclient.toPage
import org.vndba.support.vndbmodel.Page
import org.vndba.support.vndbmodel.VnId

/** The details, the characters and the releases of a VN: models and [Page] only, never a DTO (`L2-I16`). */
class VnDetailsRepository internal constructor(
    private val remote: VnDetailsRemoteDataSource,
) {
    /** The six parts of the VN as one model, or null when no VN has this identifier. */
    suspend fun fetchDetails(id: VnId): VnDetails? = remote.fetchDetails(id)?.toModel()

    /** Every page of characters, read until the API has no more; a cold flow. */
    fun characterPages(id: VnId): Flow<Page<VnCharacter>> =
        remote.characterPages(id).map { page -> page.toPage { it.toModel() } }

    /** Every page of releases, read until the API has no more; a cold flow. */
    fun releasePages(id: VnId): Flow<Page<VnRelease>> =
        remote.releasePages(id).map { page -> page.toPage { it.toModel() } }
}
