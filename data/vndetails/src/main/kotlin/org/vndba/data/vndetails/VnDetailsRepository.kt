package org.vndba.data.vndetails

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import org.vndba.core.common.AppDispatchers
import org.vndba.core.common.epochSecond
import org.vndba.core.logging.ErrorReporter
import org.vndba.data.vndetails.database.CorruptDetailsCacheException
import org.vndba.data.vndetails.database.DetailsKind
import org.vndba.data.vndetails.database.VnDetailsDatabaseDataSource
import org.vndba.data.vndetails.model.VnDetails
import org.vndba.data.vndetails.model.VnNotFoundException
import org.vndba.data.vndetails.remote.VnDetailsRemoteDataSource
import org.vndba.data.vndetails.remote.toModel
import org.vndba.support.vndbmodel.VnId
import java.time.Clock

/**
 * The details of a VN: a local copy to observe, and one function that brings it up to date (ADR 0036). Models only,
 * never a DTO, an entity or a record (`L2-I16`). The Repository is the only orchestrator of the two sources
 * (ARCH-DATA-16): it converts the DTOs of the remote source to models and hands the models to the database source.
 *
 * The maximal age of a copy is not decided here: the caller of `refresh*` gives it. Every function and flow runs on
 * the injected IO dispatcher (ARCH-STATE-18).
 */
class VnDetailsRepository internal constructor(
    private val remote: VnDetailsRemoteDataSource,
    private val local: VnDetailsDatabaseDataSource,
    private val dispatchers: AppDispatchers,
    private val clock: Clock,
    private val errorReporter: ErrorReporter,
) {
    /** The stored details of the VN [id], or null without a copy that can be read. It emits after every change. */
    fun observeDetails(id: VnId): Flow<VnDetails?> = local.observeDetails(id).flowOn(dispatchers.io)

    /**
     * Brings the stored details up to date: nothing when the copy is younger than [maxAgeSeconds], otherwise one
     * request, whose answer is stored. 0 always asks VNDB. A failure is thrown and leaves the copy unchanged.
     * Throws [VnNotFoundException] when VNDB has no VN with this id; the copy stays.
     */
    suspend fun refreshDetails(
        id: VnId,
        maxAgeSeconds: Long,
    ) = refresh(DetailsKind.Details, id.number, maxAgeSeconds) {
        val details = fetchDetails(id) ?: throw VnNotFoundException(id)
        local.writeDetails(id, details)
    }

    /** Erases the cache. */
    suspend fun clearDetailsCache() = withContext(dispatchers.io) { local.clearAll() }

    /** The six parts of the VN as one model, or null when no VN has this identifier. */
    internal suspend fun fetchDetails(id: VnId): VnDetails? = remote.fetchDetails(id)?.toModel()

    private suspend fun refresh(
        kind: DetailsKind,
        ownerId: Int,
        maxAgeSeconds: Long,
        fetchAndStore: suspend () -> Unit,
    ) {
        withContext(dispatchers.io) {
            if (!isFresh(kind, ownerId, maxAgeSeconds)) fetchAndStore()
        }
    }

    /**
     * A copy that can be read counts as an access, also when it is too old: a page opened offline stays among the
     * recent ones. A corrupt row is reported once, deleted, and read as a miss. A negative age, after the clock of the
     * device was moved back, is too old.
     */
    private suspend fun isFresh(
        kind: DetailsKind,
        ownerId: Int,
        maxAgeSeconds: Long,
    ): Boolean {
        val fetchedAt =
            try {
                local.fetchedAt(kind, ownerId)
            } catch (corrupt: CorruptDetailsCacheException) {
                errorReporter.capture(corrupt)
                local.discard(kind, ownerId)
                null
            } ?: return false
        local.touch(kind, ownerId)
        return clock.epochSecond() - fetchedAt.epochSecond in 0 until maxAgeSeconds
    }
}
