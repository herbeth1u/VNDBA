package org.vndba.data.vndetails.database

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.vndba.data.vndetails.VnDetailsBlobEntity
import org.vndba.data.vndetails.VnDetailsDao
import org.vndba.data.vndetails.model.CharacterVns
import org.vndba.data.vndetails.model.LinkedVn
import org.vndba.data.vndetails.model.VnDetails
import org.vndba.support.vndbmodel.CharacterId
import org.vndba.support.vndbmodel.ReleaseId
import org.vndba.support.vndbmodel.VnId
import java.io.IOException
import java.time.Clock
import java.time.Instant

/** What a row of the cache holds. [code] is the value of the column `kind`. */
internal enum class DetailsKind(
    val code: Int,
) {
    /** The owner is the visual novel. */
    Details(0),

    /** The visual novels of a character, with its voices. The owner is the character. */
    VnsOfCharacter(1),

    /** The visual novels of a release. The owner is the release. */
    VnsOfRelease(2),
}

/** The version of the stored container: a gzip of the compact UTF-8 JSON of the records. Raise it when this changes. */
internal const val DETAILS_BLOB_FORMAT: Int = 1

/** The number of rows that are kept for each kind. */
internal const val CACHE_CEILING: Int = 100

/** The number of hexadecimal characters of a layout hash. */
internal const val LAYOUT_HASH_LENGTH: Int = 16

/**
 * The database source of this module (ARCH-MOD-4, ARCH-MOD-12). It takes and returns models, converts them to records,
 * JSON text and gzip bytes and back, and never sees a DTO or a JSON tree of the API (ARCH-DATA-16).
 */
@Suppress("TooManyFunctions") // Each kind is observed and written: the functions are the contract.
internal class VnDetailsDatabaseDataSource(
    private val dao: VnDetailsDao,
    private val clock: Clock,
) {
    private val detailsSerializer = VnDetailsRecord.serializer()
    private val characterVnsSerializer = CharacterVnsRecord.serializer()
    private val linkedVnsSerializer = ListSerializer(LinkedVnRecord.serializer())

    /**
     * The stored details of the visual novel. Null without a row, with another `format` or `layout_hash`, or with a
     * corrupt body. A cold flow that emits only when they change.
     */
    fun observeDetails(id: VnId): Flow<VnDetails?> = observe(DetailsKind.Details, id.number, ::decodeDetails)

    /** The stored visual novels of the character, by the same rules. */
    fun observeVnsOfCharacter(id: CharacterId): Flow<CharacterVns?> =
        observe(DetailsKind.VnsOfCharacter, id.number, ::decodeCharacterVns)

    /** The stored visual novels of the release, by the same rules. */
    fun observeVnsOfRelease(id: ReleaseId): Flow<List<LinkedVn>?> =
        observe(DetailsKind.VnsOfRelease, id.number, ::decodeLinkedVns)

    /**
     * The time of the fetch of a row that can be read, or null when a new fetch is needed. It decodes the body, and
     * throws [CorruptDetailsCacheException] when a row that matches cannot be read.
     */
    suspend fun fetchedAt(
        kind: DetailsKind,
        ownerId: Int,
    ): Instant? {
        val row = dao.blob(kind.code, ownerId)?.takeIf { it.isCurrent(kind) } ?: return null
        when (kind) {
            DetailsKind.Details -> decode(kind, row, ::decodeDetails)
            DetailsKind.VnsOfCharacter -> decode(kind, row, ::decodeCharacterVns)
            DetailsKind.VnsOfRelease -> decode(kind, row, ::decodeLinkedVns)
        }
        return Instant.ofEpochSecond(row.fetchedAt)
    }

    suspend fun writeDetails(
        id: VnId,
        details: VnDetails,
    ) = write(DetailsKind.Details, id.number, detailsSerializer, details.toRecord())

    suspend fun writeVnsOfCharacter(
        id: CharacterId,
        vns: CharacterVns,
    ) = write(DetailsKind.VnsOfCharacter, id.number, characterVnsSerializer, vns.toRecord())

    suspend fun writeVnsOfRelease(
        id: ReleaseId,
        vns: List<LinkedVn>,
    ) = write(DetailsKind.VnsOfRelease, id.number, linkedVnsSerializer, vns.map { it.toRecord() })

    /** Sets the last access of the row to `clock.millis()`; nothing happens without a row. */
    suspend fun touch(
        kind: DetailsKind,
        ownerId: Int,
    ) = dao.touch(kind.code, ownerId, clock.millis())

    suspend fun discard(
        kind: DetailsKind,
        ownerId: Int,
    ) = dao.delete(kind.code, ownerId)

    suspend fun clearAll() = dao.deleteAll()

    private fun decodeDetails(json: String): VnDetails = Json.decodeFromString(detailsSerializer, json).toModel()

    private fun decodeCharacterVns(json: String): CharacterVns =
        Json.decodeFromString(characterVnsSerializer, json).toModel()

    private fun decodeLinkedVns(json: String): List<LinkedVn> =
        Json.decodeFromString(linkedVnsSerializer, json).map { it.toModel() }

    // Every write to the table runs the query again, `touch` included. The rows are compared before one is decoded, and
    // the last `distinctUntilChanged` keeps a refresh that brought the same content silent.
    private fun <T : Any> observe(
        kind: DetailsKind,
        ownerId: Int,
        decodeBody: (String) -> T,
    ): Flow<T?> =
        dao
            .observeBlob(kind.code, ownerId)
            .distinctUntilChanged(::haveTheSameContent)
            .map { row -> row?.takeIf { it.isCurrent(kind) }?.let { decodeOrNull(kind, it, decodeBody) } }
            .distinctUntilChanged()

    private fun haveTheSameContent(
        old: VnDetailsBlobEntity?,
        new: VnDetailsBlobEntity?,
    ): Boolean =
        if (old == null || new == null) {
            old == null && new == null
        } else {
            old.fetchedAt == new.fetchedAt && old.body.contentEquals(new.body)
        }

    /** A row of another format or layout is a miss, and stays until the next refresh replaces it. */
    private fun VnDetailsBlobEntity.isCurrent(kind: DetailsKind): Boolean =
        format == DETAILS_BLOB_FORMAT && layoutHash == VnDetailsBlobCodec.layoutHash(kind)

    /** The refresh that each opening makes reports a corrupt row and deletes it: the flow stays silent about it. */
    private fun <T : Any> decodeOrNull(
        kind: DetailsKind,
        row: VnDetailsBlobEntity,
        decodeBody: (String) -> T,
    ): T? =
        try {
            decode(kind, row, decodeBody)
        } catch (_: CorruptDetailsCacheException) {
            null
        }

    // `SerializationException` and the check of an id are `IllegalArgumentException`s; a gunzip error is an
    // `IOException`. The cause and the body stay out of the exception (`SEC-6`).
    @Suppress("SwallowedException")
    private fun <T> decode(
        kind: DetailsKind,
        row: VnDetailsBlobEntity,
        decodeBody: (String) -> T,
    ): T =
        try {
            decodeBody(VnDetailsBlobCodec.decode(row.body))
        } catch (_: IOException) {
            throw CorruptDetailsCacheException(kind, row.ownerId)
        } catch (_: IllegalArgumentException) {
            throw CorruptDetailsCacheException(kind, row.ownerId)
        }

    private suspend fun <R> write(
        kind: DetailsKind,
        ownerId: Int,
        serializer: KSerializer<R>,
        record: R,
    ) {
        val now = clock.instant()
        val blob =
            VnDetailsBlobEntity(
                kind = kind.code,
                ownerId = ownerId,
                format = DETAILS_BLOB_FORMAT,
                layoutHash = VnDetailsBlobCodec.layoutHash(kind),
                fetchedAt = now.epochSecond,
                lastAccessedAt = now.toEpochMilli(),
                body = VnDetailsBlobCodec.encode(Json.encodeToString(serializer, record)),
            )
        dao.store(blob, CACHE_CEILING)
    }
}
