package org.vndba.data.vndetails.database

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.vndba.data.vndetails.VnDetailsBlobEntity
import org.vndba.data.vndetails.VnDetailsDao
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
@Suppress("TooManyFunctions") // Three sections, each observed and written: the functions are the contract.
internal class VnDetailsDatabaseDataSource(
    private val dao: VnDetailsDao,
    private val clock: Clock,
) {
    private val charactersSerializer = ListSerializer(VnCharacterRecord.serializer())
    private val releasesSerializer = ListSerializer(VnReleaseRecord.serializer())

    /**
     * The stored section. Null without a row, with another `format` or `layout_hash`, or with a corrupt body. A cold
     * flow that emits only when the section changes.
     */
    fun observeDetails(id: VnId): Flow<VnDetails?> = observe(id, DetailsSection.Details, ::decodeDetails)

    fun observeCharacters(id: VnId): Flow<List<VnCharacter>?> =
        observe(id, DetailsSection.Characters, ::decodeCharacters)

    fun observeReleases(id: VnId): Flow<List<VnRelease>?> = observe(id, DetailsSection.Releases, ::decodeReleases)

    /**
     * The time of the fetch of a section that can be read, or null when a new fetch is needed. It decodes the body, and
     * throws [CorruptDetailsCacheException] when a row that matches cannot be read.
     */
    suspend fun fetchedAt(
        id: VnId,
        section: DetailsSection,
    ): Instant? {
        val row = dao.blob(id.number, section.code)?.takeIf { it.isCurrent(section) } ?: return null
        when (section) {
            DetailsSection.Details -> decode(id, section, row, ::decodeDetails)
            DetailsSection.Characters -> decode(id, section, row, ::decodeCharacters)
            DetailsSection.Releases -> decode(id, section, row, ::decodeReleases)
        }
        return Instant.ofEpochSecond(row.fetchedAt)
    }

    suspend fun writeDetails(
        id: VnId,
        details: VnDetails,
    ) = write(id, DetailsSection.Details, VnDetailsRecord.serializer(), details.toRecord())

    suspend fun writeCharacters(
        id: VnId,
        characters: List<VnCharacter>,
    ) = write(id, DetailsSection.Characters, charactersSerializer, characters.map { it.toRecord() })

    suspend fun writeReleases(
        id: VnId,
        releases: List<VnRelease>,
    ) = write(id, DetailsSection.Releases, releasesSerializer, releases.map { it.toRecord() })

    /** Sets the last access of the VN to `clock.millis()`; nothing happens for a VN without a row. */
    suspend fun touch(id: VnId) = dao.touch(id.number, clock.millis())

    suspend fun discard(
        id: VnId,
        section: DetailsSection,
    ) = dao.discard(id.number, section.code)

    suspend fun clearAll() = dao.clearAll()

    private fun decodeDetails(json: String): VnDetails =
        Json.decodeFromString(VnDetailsRecord.serializer(), json).toModel()

    private fun decodeCharacters(json: String): List<VnCharacter> =
        Json.decodeFromString(charactersSerializer, json).map { it.toModel() }

    private fun decodeReleases(json: String): List<VnRelease> =
        Json.decodeFromString(releasesSerializer, json).map { it.toModel() }

    // A write to the row of another VN runs the query again: `distinctUntilChanged` keeps it silent.
    private fun <T : Any> observe(
        id: VnId,
        section: DetailsSection,
        decodeBody: (String) -> T,
    ): Flow<T?> =
        dao
            .observeBlob(id.number, section.code)
            .map { row -> row?.takeIf { it.isCurrent(section) }?.let { decodeOrNull(id, section, it, decodeBody) } }
            .distinctUntilChanged()

    /** A row of another format or layout is a miss, and stays until the next refresh replaces it. */
    private fun VnDetailsBlobEntity.isCurrent(section: DetailsSection): Boolean =
        format == DETAILS_BLOB_FORMAT && layoutHash == VnDetailsBlobCodec.layoutHash(section)

    /** The refresh that each opening makes reports a corrupt row and deletes it: the flow stays silent about it. */
    private fun <T : Any> decodeOrNull(
        id: VnId,
        section: DetailsSection,
        row: VnDetailsBlobEntity,
        decodeBody: (String) -> T,
    ): T? =
        try {
            decode(id, section, row, decodeBody)
        } catch (_: CorruptDetailsCacheException) {
            null
        }

    // `SerializationException` and the check of `VnId` are `IllegalArgumentException`s; a gunzip error is an
    // `IOException`. The cause and the body stay out of the exception (`SEC-6`).
    @Suppress("SwallowedException")
    private fun <T> decode(
        id: VnId,
        section: DetailsSection,
        row: VnDetailsBlobEntity,
        decodeBody: (String) -> T,
    ): T =
        try {
            decodeBody(VnDetailsBlobCodec.decode(row.body))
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
    ) {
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
    }
}
