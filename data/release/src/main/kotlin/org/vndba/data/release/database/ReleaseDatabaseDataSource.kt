package org.vndba.data.release.database

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.vndba.data.release.ReleaseBlobEntity
import org.vndba.data.release.ReleaseDao
import org.vndba.data.release.model.VnRelease
import org.vndba.support.vndbmodel.ReleaseId
import org.vndba.support.vndbmodel.VnId
import java.io.IOException
import java.time.Clock
import java.time.Instant

/** What a row of the cache holds. [code] is the value of the column `kind`. */
internal enum class ReleaseKind(
    val code: Int,
) {
    /** The owner is the visual novel. */
    ReleasesOfVn(0),

    /** The owner is the release. */
    Release(1),
}

/** The version of the stored container: a gzip of the compact UTF-8 JSON of the records. Raise it when this changes. */
internal const val RELEASE_BLOB_FORMAT: Int = 1

/** The number of rows that are kept for each kind. */
internal const val CACHE_CEILING: Int = 100

/** The number of hexadecimal characters of a layout hash. */
internal const val LAYOUT_HASH_LENGTH: Int = 16

/**
 * The database source of this module (ARCH-MOD-4, ARCH-MOD-12). It takes and returns models, converts them to records,
 * JSON text and gzip bytes and back, and never sees a DTO or a JSON tree of the API (ARCH-DATA-16).
 */
@Suppress("TooManyFunctions") // Each kind is observed and written: the functions are the contract.
internal class ReleaseDatabaseDataSource(
    private val dao: ReleaseDao,
    private val clock: Clock,
) {
    private val releaseSerializer = VnReleaseRecord.serializer()
    private val releasesSerializer = ListSerializer(releaseSerializer)

    /**
     * The stored releases of the visual novel. Null without a row, with another `format` or `layout_hash`, or with a
     * corrupt body. A cold flow that emits only when they change.
     */
    fun observeReleases(id: VnId): Flow<List<VnRelease>?> =
        observe(ReleaseKind.ReleasesOfVn, id.number, ::decodeReleases)

    /** The stored copy of the release, by the same rules. */
    fun observeRelease(id: ReleaseId): Flow<VnRelease?> = observe(ReleaseKind.Release, id.number, ::decodeRelease)

    /**
     * The time of the fetch of a row that can be read, or null when a new fetch is needed. It decodes the body, and
     * throws [CorruptReleaseCacheException] when a row that matches cannot be read.
     */
    suspend fun fetchedAt(
        kind: ReleaseKind,
        ownerId: Int,
    ): Instant? {
        val row = dao.blob(kind.code, ownerId)?.takeIf { it.isCurrent(kind) } ?: return null
        when (kind) {
            ReleaseKind.ReleasesOfVn -> decode(kind, row, ::decodeReleases)
            ReleaseKind.Release -> decode(kind, row, ::decodeRelease)
        }
        return Instant.ofEpochSecond(row.fetchedAt)
    }

    suspend fun writeReleases(
        id: VnId,
        releases: List<VnRelease>,
    ) = write(ReleaseKind.ReleasesOfVn, id.number, releasesSerializer, releases.map { it.toRecord() })

    suspend fun writeRelease(
        id: ReleaseId,
        release: VnRelease,
    ) = write(ReleaseKind.Release, id.number, releaseSerializer, release.toRecord())

    /** Sets the last access of the row to `clock.millis()`; nothing happens without a row. */
    suspend fun touch(
        kind: ReleaseKind,
        ownerId: Int,
    ) = dao.touch(kind.code, ownerId, clock.millis())

    suspend fun discard(
        kind: ReleaseKind,
        ownerId: Int,
    ) = dao.delete(kind.code, ownerId)

    suspend fun clearAll() = dao.deleteAll()

    private fun decodeRelease(json: String): VnRelease = Json.decodeFromString(releaseSerializer, json).toModel()

    private fun decodeReleases(json: String): List<VnRelease> =
        Json.decodeFromString(releasesSerializer, json).map { it.toModel() }

    // Every write to the table runs the query again, `touch` included. The rows are compared before one is decoded, and
    // the last `distinctUntilChanged` keeps a refresh that brought the same content silent.
    private fun <T : Any> observe(
        kind: ReleaseKind,
        ownerId: Int,
        decodeBody: (String) -> T,
    ): Flow<T?> =
        dao
            .observeBlob(kind.code, ownerId)
            .distinctUntilChanged(::haveTheSameContent)
            .map { row -> row?.takeIf { it.isCurrent(kind) }?.let { decodeOrNull(kind, it, decodeBody) } }
            .distinctUntilChanged()

    private fun haveTheSameContent(
        old: ReleaseBlobEntity?,
        new: ReleaseBlobEntity?,
    ): Boolean =
        if (old == null || new == null) {
            old == null && new == null
        } else {
            old.fetchedAt == new.fetchedAt && old.body.contentEquals(new.body)
        }

    /** A row of another format or layout is a miss, and stays until the next refresh replaces it. */
    private fun ReleaseBlobEntity.isCurrent(kind: ReleaseKind): Boolean =
        format == RELEASE_BLOB_FORMAT && layoutHash == ReleaseBlobCodec.layoutHash(kind)

    /** The refresh that each opening makes reports a corrupt row and deletes it: the flow stays silent about it. */
    private fun <T : Any> decodeOrNull(
        kind: ReleaseKind,
        row: ReleaseBlobEntity,
        decodeBody: (String) -> T,
    ): T? =
        try {
            decode(kind, row, decodeBody)
        } catch (_: CorruptReleaseCacheException) {
            null
        }

    // `SerializationException` and the check of an id are `IllegalArgumentException`s; a gunzip error is an
    // `IOException`. The cause and the body stay out of the exception (`SEC-6`).
    @Suppress("SwallowedException")
    private fun <T> decode(
        kind: ReleaseKind,
        row: ReleaseBlobEntity,
        decodeBody: (String) -> T,
    ): T =
        try {
            decodeBody(ReleaseBlobCodec.decode(row.body))
        } catch (_: IOException) {
            throw CorruptReleaseCacheException(kind, row.ownerId)
        } catch (_: IllegalArgumentException) {
            throw CorruptReleaseCacheException(kind, row.ownerId)
        }

    private suspend fun <R> write(
        kind: ReleaseKind,
        ownerId: Int,
        serializer: KSerializer<R>,
        record: R,
    ) {
        val now = clock.instant()
        val blob =
            ReleaseBlobEntity(
                kind = kind.code,
                ownerId = ownerId,
                format = RELEASE_BLOB_FORMAT,
                layoutHash = ReleaseBlobCodec.layoutHash(kind),
                fetchedAt = now.epochSecond,
                lastAccessedAt = now.toEpochMilli(),
                body = ReleaseBlobCodec.encode(Json.encodeToString(serializer, record)),
            )
        dao.store(blob, CACHE_CEILING)
    }
}
