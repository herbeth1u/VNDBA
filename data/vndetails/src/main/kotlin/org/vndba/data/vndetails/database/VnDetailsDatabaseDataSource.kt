package org.vndba.data.vndetails.database

import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.vndba.data.vndetails.VnDetailsBlobEntity
import org.vndba.data.vndetails.VnDetailsDao
import org.vndba.data.vndetails.model.Cached
import org.vndba.data.vndetails.model.VnCharacter
import org.vndba.data.vndetails.model.VnDetails
import org.vndba.data.vndetails.model.VnRelease
import org.vndba.support.vndbmodel.VnId
import java.io.IOException
import java.time.Clock
import java.time.Instant

/** The three sections of the details of a VN. [code] is the value of the column `section`. */
internal enum class DetailsSection(
    val code: Int,
) {
    Details(0),
    Characters(1),
    Releases(2),
}

/** The version of the stored container: a gzip of the compact UTF-8 JSON of the records. Raise it when this changes. */
internal const val DETAILS_BLOB_FORMAT: Int = 1

/** The number of VNs whose details are kept. */
internal const val DETAILS_CACHE_CEILING: Int = 100

/** The number of hexadecimal characters of a layout hash. */
internal const val LAYOUT_HASH_LENGTH: Int = 16

/**
 * The database source of this module (ARCH-MOD-4, ARCH-MOD-12). It takes and returns models, converts them to records,
 * JSON text and gzip bytes and back, and never sees a DTO or a JSON tree of the API (ARCH-DATA-16).
 */
@Suppress("TooManyFunctions") // Three sections, each read and written: the functions are the contract.
internal class VnDetailsDatabaseDataSource(
    private val dao: VnDetailsDao,
    private val clock: Clock,
) {
    private val charactersSerializer = ListSerializer(VnCharacterRecord.serializer())
    private val releasesSerializer = ListSerializer(VnReleaseRecord.serializer())

    /**
     * The stored section, or null when there is no row or when its `format` or `layout_hash` differs from the current
     * ones. Throws [CorruptDetailsCacheException] when a row that matches cannot be read.
     */
    suspend fun readDetails(id: VnId): Cached<VnDetails>? =
        read(id, DetailsSection.Details, VnDetailsRecord.serializer()) { it.toModel() }

    suspend fun readCharacters(id: VnId): Cached<List<VnCharacter>>? =
        read(id, DetailsSection.Characters, charactersSerializer) { records -> records.map { it.toModel() } }

    suspend fun readReleases(id: VnId): Cached<List<VnRelease>>? =
        read(id, DetailsSection.Releases, releasesSerializer) { records -> records.map { it.toModel() } }

    /** Stores the section and returns the time of the write, truncated to the second. */
    suspend fun writeDetails(
        id: VnId,
        details: VnDetails,
    ): Instant = write(id, DetailsSection.Details, VnDetailsRecord.serializer(), details.toRecord())

    suspend fun writeCharacters(
        id: VnId,
        characters: List<VnCharacter>,
    ): Instant = write(id, DetailsSection.Characters, charactersSerializer, characters.map { it.toRecord() })

    suspend fun writeReleases(
        id: VnId,
        releases: List<VnRelease>,
    ): Instant = write(id, DetailsSection.Releases, releasesSerializer, releases.map { it.toRecord() })

    /** Sets the last access of the VN to `clock.millis()`; nothing happens for a VN without a row. */
    suspend fun touch(id: VnId) = dao.touch(id.number, clock.millis())

    suspend fun discard(
        id: VnId,
        section: DetailsSection,
    ) = dao.discard(id.number, section.code)

    suspend fun clearAll() = dao.clearAll()

    private suspend fun <R, T> read(
        id: VnId,
        section: DetailsSection,
        serializer: KSerializer<R>,
        toModel: (R) -> T,
    ): Cached<T>? {
        val layoutHash = VnDetailsBlobCodec.layoutHash(section)
        // A row of another format or layout is a miss, and stays until the next refresh replaces it.
        return dao
            .blob(id.number, section.code)
            ?.takeIf { it.format == DETAILS_BLOB_FORMAT && it.layoutHash == layoutHash }
            ?.let { Cached(decode(id, section, it, serializer, toModel), Instant.ofEpochSecond(it.fetchedAt)) }
    }

    // `SerializationException` and the check of `VnId` are `IllegalArgumentException`s; a gunzip error is an
    // `IOException`. The cause and the body stay out of the exception (`SEC-6`).
    @Suppress("SwallowedException")
    private fun <R, T> decode(
        id: VnId,
        section: DetailsSection,
        row: VnDetailsBlobEntity,
        serializer: KSerializer<R>,
        toModel: (R) -> T,
    ): T =
        try {
            toModel(Json.decodeFromString(serializer, VnDetailsBlobCodec.decode(row.body)))
        } catch (_: IOException) {
            throw CorruptDetailsCacheException(id, section)
        } catch (_: IllegalArgumentException) {
            throw CorruptDetailsCacheException(id, section)
        }

    private suspend fun <R> write(
        id: VnId,
        section: DetailsSection,
        serializer: KSerializer<R>,
        record: R,
    ): Instant {
        val now = clock.instant()
        val blob =
            VnDetailsBlobEntity(
                vnId = id.number,
                section = section.code,
                format = DETAILS_BLOB_FORMAT,
                layoutHash = VnDetailsBlobCodec.layoutHash(section),
                fetchedAt = now.epochSecond,
                body = VnDetailsBlobCodec.encode(Json.encodeToString(serializer, record)),
            )
        dao.store(blob, now.toEpochMilli(), DETAILS_CACHE_CEILING)
        return Instant.ofEpochSecond(now.epochSecond)
    }
}
