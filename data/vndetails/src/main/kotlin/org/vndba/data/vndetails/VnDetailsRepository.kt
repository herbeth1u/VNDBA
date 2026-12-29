package org.vndba.data.vndetails

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.withContext
import org.vndba.core.common.AppDispatchers
import org.vndba.core.common.epochSecond
import org.vndba.core.logging.ErrorReporter
import org.vndba.data.vndetails.database.CorruptDetailsCacheException
import org.vndba.data.vndetails.database.DetailsSection
import org.vndba.data.vndetails.database.VnDetailsDatabaseDataSource
import org.vndba.data.vndetails.model.VnCharacter
import org.vndba.data.vndetails.model.VnDetails
import org.vndba.data.vndetails.model.VnNotFoundException
import org.vndba.data.vndetails.model.VnRelease
import org.vndba.data.vndetails.remote.VnDetailsRemoteDataSource
import org.vndba.data.vndetails.remote.toModel
import org.vndba.support.vndbclient.toPage
import org.vndba.support.vndbmodel.Page
import org.vndba.support.vndbmodel.VnId
import java.time.Clock

/**
 * The details, the characters and the releases of a VN: for each section, a local copy to observe, and one function
 * that brings it up to date (ADR 0036). Models and [Page] only, never a DTO, an entity or a record (`L2-I16`). The
 * Repository is the only orchestrator of the two sources (ARCH-DATA-16): it converts the DTOs of the remote source to
 * models and hands the models to the database source.
 *
 * The maximal age of a copy is not decided here: the caller of `refresh*` gives it. Every function and flow runs on
 * the injected IO dispatcher (ARCH-STATE-18).
 */
@Suppress("TooManyFunctions") // Three sections, each observed and refreshed, and the three fetches behind them.
class VnDetailsRepository internal constructor(
    private val remote: VnDetailsRemoteDataSource,
    private val local: VnDetailsDatabaseDataSource,
    private val dispatchers: AppDispatchers,
    private val clock: Clock,
    private val errorReporter: ErrorReporter,
) {
    /** The stored details of the VN [id], or null without a copy that can be read. It emits after every change. */
    fun observeDetails(id: VnId): Flow<VnDetails?> = local.observeDetails(id).flowOn(dispatchers.io)

    fun observeCharacters(id: VnId): Flow<List<VnCharacter>?> = local.observeCharacters(id).flowOn(dispatchers.io)

    fun observeReleases(id: VnId): Flow<List<VnRelease>?> = local.observeReleases(id).flowOn(dispatchers.io)

    /**
     * Brings the stored details up to date: nothing when the copy is younger than [maxAgeSeconds], otherwise one
     * request, whose answer is stored. 0 always asks VNDB. A failure is thrown and leaves the copy unchanged.
     * Throws [VnNotFoundException] when VNDB has no VN with this id; the copy stays.
     */
    suspend fun refreshDetails(
        id: VnId,
        maxAgeSeconds: Long,
    ) = refresh(id, DetailsSection.Details, maxAgeSeconds) {
        val details = fetchDetails(id) ?: throw VnNotFoundException(id)
        local.writeDetails(id, details)
    }

    /**
     * The same for the characters, with every page of the answer: the section is stored once, after the last page. VNDB
     * gives an empty list for an unknown VN.
     */
    suspend fun refreshCharacters(
        id: VnId,
        maxAgeSeconds: Long,
    ) = refresh(id, DetailsSection.Characters, maxAgeSeconds) {
        val characters = characterPages(id).toList().flatMap { it.items }
        local.writeCharacters(id, characters)
    }

    /** The same for the releases, stored as the characters are. */
    suspend fun refreshReleases(
        id: VnId,
        maxAgeSeconds: Long,
    ) = refresh(id, DetailsSection.Releases, maxAgeSeconds) {
        val releases = releasePages(id).toList().flatMap { it.items }
        local.writeReleases(id, releases)
    }

    /** Erases both tables of the cache. */
    suspend fun clearDetailsCache() = withContext(dispatchers.io) { local.clearAll() }

    /** The six parts of the VN as one model, or null when no VN has this identifier. */
    internal suspend fun fetchDetails(id: VnId): VnDetails? = remote.fetchDetails(id)?.toModel()

    /** Every page of characters, read until the API has no more; a cold flow. */
    internal fun characterPages(id: VnId): Flow<Page<VnCharacter>> =
        remote.characterPages(id).map { page -> page.toPage { it.toModel() } }

    /** Every page of releases, read until the API has no more; a cold flow. */
    internal fun releasePages(id: VnId): Flow<Page<VnRelease>> =
        remote.releasePages(id).map { page -> page.toPage { it.toModel() } }

    private suspend fun refresh(
        id: VnId,
        section: DetailsSection,
        maxAgeSeconds: Long,
        fetchAndStore: suspend () -> Unit,
    ) {
        withContext(dispatchers.io) {
            if (!isFresh(id, section, maxAgeSeconds)) fetchAndStore()
        }
    }

    /**
     * A copy that can be read counts as an access, also when it is too old: a page opened offline stays among the
     * recent ones. A corrupt row is reported once, deleted, and read as a miss. A negative age, after the clock of the
     * device was moved back, is too old.
     */
    private suspend fun isFresh(
        id: VnId,
        section: DetailsSection,
        maxAgeSeconds: Long,
    ): Boolean {
        val fetchedAt =
            try {
                local.fetchedAt(id, section)
            } catch (corrupt: CorruptDetailsCacheException) {
                errorReporter.capture(corrupt)
                local.discard(id, section)
                null
            } ?: return false
        local.touch(id)
        return clock.epochSecond() - fetchedAt.epochSecond in 0 until maxAgeSeconds
    }
}
