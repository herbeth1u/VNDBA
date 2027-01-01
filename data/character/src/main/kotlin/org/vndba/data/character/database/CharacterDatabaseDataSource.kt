package org.vndba.data.character.database

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.vndba.data.character.CharacterBlobEntity
import org.vndba.data.character.CharacterDao
import org.vndba.data.character.model.VnCharacter
import org.vndba.support.vndbmodel.CharacterId
import org.vndba.support.vndbmodel.VnId
import java.io.IOException
import java.time.Clock
import java.time.Instant

/** What a row of the cache holds. [code] is the value of the column `kind`. */
internal enum class CharacterKind(
    val code: Int,
) {
    /** The owner is the visual novel. */
    CharactersOfVn(0),

    /** The owner is the character. */
    Character(1),
}

/** The version of the stored container: a gzip of the compact UTF-8 JSON of the records. Raise it when this changes. */
internal const val CHARACTER_BLOB_FORMAT: Int = 1

/** The number of rows that are kept for each kind. */
internal const val CACHE_CEILING: Int = 100

/** The number of hexadecimal characters of a layout hash. */
internal const val LAYOUT_HASH_LENGTH: Int = 16

/**
 * The database source of this module (ARCH-MOD-4, ARCH-MOD-12). It takes and returns models, converts them to records,
 * JSON text and gzip bytes and back, and never sees a DTO or a JSON tree of the API (ARCH-DATA-16).
 */
@Suppress("TooManyFunctions") // Each kind is observed and written: the functions are the contract.
internal class CharacterDatabaseDataSource(
    private val dao: CharacterDao,
    private val clock: Clock,
) {
    private val characterSerializer = VnCharacterRecord.serializer()
    private val charactersSerializer = ListSerializer(characterSerializer)

    /**
     * The stored characters of the visual novel. Null without a row, with another `format` or `layout_hash`, or with a
     * corrupt body. A cold flow that emits only when they change.
     */
    fun observeCharacters(id: VnId): Flow<List<VnCharacter>?> =
        observe(CharacterKind.CharactersOfVn, id.number, ::decodeCharacters)

    /** The stored copy of the character, by the same rules. */
    fun observeCharacter(id: CharacterId): Flow<VnCharacter?> =
        observe(CharacterKind.Character, id.number, ::decodeCharacter)

    /**
     * The time of the fetch of a row that can be read, or null when a new fetch is needed. It decodes the body, and
     * throws [CorruptCharacterCacheException] when a row that matches cannot be read.
     */
    suspend fun fetchedAt(
        kind: CharacterKind,
        ownerId: Int,
    ): Instant? {
        val row = dao.blob(kind.code, ownerId)?.takeIf { it.isCurrent(kind) } ?: return null
        when (kind) {
            CharacterKind.CharactersOfVn -> decode(kind, row, ::decodeCharacters)
            CharacterKind.Character -> decode(kind, row, ::decodeCharacter)
        }
        return Instant.ofEpochSecond(row.fetchedAt)
    }

    suspend fun writeCharacters(
        id: VnId,
        characters: List<VnCharacter>,
    ) = write(CharacterKind.CharactersOfVn, id.number, charactersSerializer, characters.map { it.toRecord() })

    suspend fun writeCharacter(
        id: CharacterId,
        character: VnCharacter,
    ) = write(CharacterKind.Character, id.number, characterSerializer, character.toRecord())

    /** Sets the last access of the row to `clock.millis()`; nothing happens without a row. */
    suspend fun touch(
        kind: CharacterKind,
        ownerId: Int,
    ) = dao.touch(kind.code, ownerId, clock.millis())

    suspend fun discard(
        kind: CharacterKind,
        ownerId: Int,
    ) = dao.delete(kind.code, ownerId)

    suspend fun clearAll() = dao.deleteAll()

    private fun decodeCharacter(json: String): VnCharacter = Json.decodeFromString(characterSerializer, json).toModel()

    private fun decodeCharacters(json: String): List<VnCharacter> =
        Json.decodeFromString(charactersSerializer, json).map { it.toModel() }

    // Every write to the table runs the query again, `touch` included. The rows are compared before one is decoded, and
    // the last `distinctUntilChanged` keeps a refresh that brought the same content silent.
    private fun <T : Any> observe(
        kind: CharacterKind,
        ownerId: Int,
        decodeBody: (String) -> T,
    ): Flow<T?> =
        dao
            .observeBlob(kind.code, ownerId)
            .distinctUntilChanged(::haveTheSameContent)
            .map { row -> row?.takeIf { it.isCurrent(kind) }?.let { decodeOrNull(kind, it, decodeBody) } }
            .distinctUntilChanged()

    private fun haveTheSameContent(
        old: CharacterBlobEntity?,
        new: CharacterBlobEntity?,
    ): Boolean =
        if (old == null || new == null) {
            old == null && new == null
        } else {
            old.fetchedAt == new.fetchedAt && old.body.contentEquals(new.body)
        }

    /** A row of another format or layout is a miss, and stays until the next refresh replaces it. */
    private fun CharacterBlobEntity.isCurrent(kind: CharacterKind): Boolean =
        format == CHARACTER_BLOB_FORMAT && layoutHash == CharacterBlobCodec.layoutHash(kind)

    /** The refresh that each opening makes reports a corrupt row and deletes it: the flow stays silent about it. */
    private fun <T : Any> decodeOrNull(
        kind: CharacterKind,
        row: CharacterBlobEntity,
        decodeBody: (String) -> T,
    ): T? =
        try {
            decode(kind, row, decodeBody)
        } catch (_: CorruptCharacterCacheException) {
            null
        }

    // `SerializationException` and the check of an id are `IllegalArgumentException`s; a gunzip error is an
    // `IOException`. The cause and the body stay out of the exception (`SEC-6`).
    @Suppress("SwallowedException")
    private fun <T> decode(
        kind: CharacterKind,
        row: CharacterBlobEntity,
        decodeBody: (String) -> T,
    ): T =
        try {
            decodeBody(CharacterBlobCodec.decode(row.body))
        } catch (_: IOException) {
            throw CorruptCharacterCacheException(kind, row.ownerId)
        } catch (_: IllegalArgumentException) {
            throw CorruptCharacterCacheException(kind, row.ownerId)
        }

    private suspend fun <R> write(
        kind: CharacterKind,
        ownerId: Int,
        serializer: KSerializer<R>,
        record: R,
    ) {
        val now = clock.instant()
        val blob =
            CharacterBlobEntity(
                kind = kind.code,
                ownerId = ownerId,
                format = CHARACTER_BLOB_FORMAT,
                layoutHash = CharacterBlobCodec.layoutHash(kind),
                fetchedAt = now.epochSecond,
                lastAccessedAt = now.toEpochMilli(),
                body = CharacterBlobCodec.encode(Json.encodeToString(serializer, record)),
            )
        dao.store(blob, CACHE_CEILING)
    }
}
