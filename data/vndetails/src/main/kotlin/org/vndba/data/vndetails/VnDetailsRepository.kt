package org.vndba.data.vndetails

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.withContext
import org.vndba.core.common.AppDispatchers
import org.vndba.core.logging.ErrorReporter
import org.vndba.data.vndetails.database.CorruptDetailsCacheException
import org.vndba.data.vndetails.database.DetailsSection
import org.vndba.data.vndetails.database.VnDetailsDatabaseDataSource
import org.vndba.data.vndetails.model.Cached
import org.vndba.data.vndetails.model.VnCharacter
import org.vndba.data.vndetails.model.VnDetails
import org.vndba.data.vndetails.model.VnRelease
import org.vndba.data.vndetails.remote.VnDetailsRemoteDataSource
import org.vndba.data.vndetails.remote.toModel
import org.vndba.support.vndbclient.toPage
import org.vndba.support.vndbmodel.Page
import org.vndba.support.vndbmodel.VnId

/**
 * The details, the characters and the releases of a VN: models, [Page] and [Cached] only, never a DTO, an entity or a
 * record (`L2-I16`). The Repository is the only orchestrator of the two sources (ARCH-DATA-16): it converts the DTOs of
 * the remote source to models and hands the models to the database source.
 *
 * `cached*` reads, `refresh*` fetches and stores. A screen needs nothing else: it shows `cached*`, and calls
 * `refresh*` when the section is missing, too old or pulled to refresh. The three fetch functions of lot L2 are
 * `internal`, because nothing happens between a fetch and its store (errata E5). The Time To Live of a section is not
 * decided here: the lot that shows the data compares [Cached.fetchedAt] with the clock. Every `suspend` function runs
 * on the injected IO dispatcher (ARCH-STATE-18).
 */
@Suppress("TooManyFunctions") // Three sections, each cached and refreshed, and the three fetches behind them.
class VnDetailsRepository internal constructor(
    private val remote: VnDetailsRemoteDataSource,
    private val local: VnDetailsDatabaseDataSource,
    private val dispatchers: AppDispatchers,
    private val errorReporter: ErrorReporter,
) {
    /** The cached details, or null on a miss: no row, a `format` or `layout_hash` that differs, or a corrupt row. */
    suspend fun cachedDetails(id: VnId): Cached<VnDetails>? =
        cached(id, DetailsSection.Details) { local.readDetails(id) }

    suspend fun cachedCharacters(id: VnId): Cached<List<VnCharacter>>? =
        cached(id, DetailsSection.Characters) { local.readCharacters(id) }

    suspend fun cachedReleases(id: VnId): Cached<List<VnRelease>>? =
        cached(id, DetailsSection.Releases) { local.readReleases(id) }

    /** Fetches, stores and returns the details; null, with nothing stored, when no VN has this id. */
    suspend fun refreshDetails(id: VnId): Cached<VnDetails>? =
        withContext(dispatchers.io) {
            val details = fetchDetails(id) ?: return@withContext null
            Cached(details, local.writeDetails(id, details))
        }

    /** Fetches every page, then stores the whole section once; a failure midway leaves the stored section as it was. */
    suspend fun refreshCharacters(id: VnId): Cached<List<VnCharacter>> =
        withContext(dispatchers.io) {
            val characters = characterPages(id).toList().flatMap { it.items }
            Cached(characters, local.writeCharacters(id, characters))
        }

    /** Fetches every page, then stores the whole section once; a failure midway leaves the stored section as it was. */
    suspend fun refreshReleases(id: VnId): Cached<List<VnRelease>> =
        withContext(dispatchers.io) {
            val releases = releasePages(id).toList().flatMap { it.items }
            Cached(releases, local.writeReleases(id, releases))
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

    /** A hit refreshes the access time of the VN. A corrupt row is reported once, deleted, and read as a miss. */
    private suspend fun <T> cached(
        id: VnId,
        section: DetailsSection,
        read: suspend () -> Cached<T>?,
    ): Cached<T>? =
        withContext(dispatchers.io) {
            try {
                read()?.also { local.touch(id) }
            } catch (corrupt: CorruptDetailsCacheException) {
                errorReporter.capture(corrupt)
                local.discard(id, section)
                null
            }
        }
}
