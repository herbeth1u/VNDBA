package org.vndba.data.release

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.withContext
import org.vndba.core.common.AppDispatchers
import org.vndba.core.common.epochSecond
import org.vndba.core.logging.ErrorReporter
import org.vndba.data.release.database.CorruptReleaseCacheException
import org.vndba.data.release.database.ReleaseDatabaseDataSource
import org.vndba.data.release.database.ReleaseKind
import org.vndba.data.release.model.ReleaseNotFoundException
import org.vndba.data.release.model.VnRelease
import org.vndba.data.release.remote.ReleaseRemoteDataSource
import org.vndba.data.release.remote.toModel
import org.vndba.support.vndbclient.toPage
import org.vndba.support.vndbmodel.Page
import org.vndba.support.vndbmodel.ReleaseId
import org.vndba.support.vndbmodel.VnId
import java.time.Clock

/**
 * The releases of a VN, and one release: for each, a local copy to observe and one function that brings it up to date
 * (ADR 0036, ADR 0041).
 * Models and [Page] only, never a DTO, an entity or a record (`L2-I16`). The Repository is the only orchestrator of the
 * two sources (ARCH-DATA-16): it converts the DTOs of the remote source to models and hands the models to the database
 * source.
 *
 * The maximal age of a copy is not decided here: the caller of `refresh*` gives it. Every function and flow runs on
 * the injected IO dispatcher (ARCH-STATE-18).
 */
class ReleaseRepository internal constructor(
    private val remote: ReleaseRemoteDataSource,
    private val local: ReleaseDatabaseDataSource,
    private val dispatchers: AppDispatchers,
    private val clock: Clock,
    private val errorReporter: ErrorReporter,
) {
    /** The stored releases of the VN [id], or null without a copy that can be read. It emits after every change. */
    fun observeReleases(id: VnId): Flow<List<VnRelease>?> = local.observeReleases(id).flowOn(dispatchers.io)

    /**
     * Brings the stored releases up to date: nothing when the copy is younger than [maxAgeSeconds], otherwise every
     * page of the answer, stored once, after the last page. 0 always asks VNDB. A failure is thrown and leaves the copy
     * unchanged. VNDB gives an empty list for an unknown VN.
     */
    suspend fun refreshReleases(
        id: VnId,
        maxAgeSeconds: Long,
    ) = refresh(ReleaseKind.ReleasesOfVn, id.number, maxAgeSeconds) {
        val releases = releasePages(id).toList().flatMap { it.items }
        local.writeReleases(id, releases)
    }

    /** The stored copy of the release [id], or null without a copy that can be read. It emits after every change. */
    fun observeRelease(id: ReleaseId): Flow<VnRelease?> = local.observeRelease(id).flowOn(dispatchers.io)

    /**
     * Brings the stored release up to date, by the rules of [refreshReleases], with one request. Throws
     * [ReleaseNotFoundException] when VNDB has no release with this id; the copy stays.
     */
    suspend fun refreshRelease(
        id: ReleaseId,
        maxAgeSeconds: Long,
    ) = refresh(ReleaseKind.Release, id.number, maxAgeSeconds) {
        val release = remote.fetchRelease(id) ?: throw ReleaseNotFoundException(id)
        local.writeRelease(id, release.toModel())
    }

    /** Erases the cache. */
    suspend fun clearReleaseCache() = withContext(dispatchers.io) { local.clearAll() }

    /** Every page of releases, read until the API has no more; a cold flow. */
    internal fun releasePages(id: VnId): Flow<Page<VnRelease>> =
        remote.releasePages(id).map { page -> page.toPage { it.toModel() } }

    private suspend fun refresh(
        kind: ReleaseKind,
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
        kind: ReleaseKind,
        ownerId: Int,
        maxAgeSeconds: Long,
    ): Boolean {
        val fetchedAt =
            try {
                local.fetchedAt(kind, ownerId)
            } catch (corrupt: CorruptReleaseCacheException) {
                errorReporter.capture(corrupt)
                local.discard(kind, ownerId)
                null
            } ?: return false
        local.touch(kind, ownerId)
        return clock.epochSecond() - fetchedAt.epochSecond in 0 until maxAgeSeconds
    }
}
