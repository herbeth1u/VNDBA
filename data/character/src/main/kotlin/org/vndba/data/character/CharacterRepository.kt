package org.vndba.data.character

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.withContext
import org.vndba.core.common.AppDispatchers
import org.vndba.core.common.epochSecond
import org.vndba.core.logging.ErrorReporter
import org.vndba.data.character.database.CharacterDatabaseDataSource
import org.vndba.data.character.database.CharacterKind
import org.vndba.data.character.database.CorruptCharacterCacheException
import org.vndba.data.character.model.CharacterNotFoundException
import org.vndba.data.character.model.VnCharacter
import org.vndba.data.character.remote.CharacterRemoteDataSource
import org.vndba.data.character.remote.toModel
import org.vndba.support.vndbclient.toPage
import org.vndba.support.vndbmodel.CharacterId
import org.vndba.support.vndbmodel.Page
import org.vndba.support.vndbmodel.VnId
import java.time.Clock

/**
 * The characters of a VN, and one character: for each, a local copy to observe and one function that brings it up to
 * date (ADR 0036, ADR 0041).
 * Models and [Page] only, never a DTO, an entity or a record (`L2-I16`). The Repository is the only orchestrator of the
 * two sources (ARCH-DATA-16): it converts the DTOs of the remote source to models and hands the models to the database
 * source.
 *
 * The maximal age of a copy is not decided here: the caller of `refresh*` gives it. Every function and flow runs on
 * the injected IO dispatcher (ARCH-STATE-18).
 */
class CharacterRepository internal constructor(
    private val remote: CharacterRemoteDataSource,
    private val local: CharacterDatabaseDataSource,
    private val dispatchers: AppDispatchers,
    private val clock: Clock,
    private val errorReporter: ErrorReporter,
) {
    /** The stored characters of the VN [id], or null without a copy that can be read. It emits after every change. */
    fun observeCharacters(id: VnId): Flow<List<VnCharacter>?> = local.observeCharacters(id).flowOn(dispatchers.io)

    /**
     * Brings the stored characters up to date: nothing when the copy is younger than [maxAgeSeconds], otherwise every
     * page of the answer, stored once, after the last page. 0 always asks VNDB. A failure is thrown and leaves the copy
     * unchanged. VNDB gives an empty list for an unknown VN.
     */
    suspend fun refreshCharacters(
        id: VnId,
        maxAgeSeconds: Long,
    ) = refresh(CharacterKind.CharactersOfVn, id.number, maxAgeSeconds) {
        val characters = characterPages(id).toList().flatMap { it.items }
        local.writeCharacters(id, characters)
    }

    /** The stored copy of the character [id], or null without a copy that can be read. It emits after every change. */
    fun observeCharacter(id: CharacterId): Flow<VnCharacter?> = local.observeCharacter(id).flowOn(dispatchers.io)

    /**
     * Brings the stored character up to date, by the rules of [refreshCharacters], with one request. Throws
     * [CharacterNotFoundException] when VNDB has no character with this id; the copy stays.
     */
    suspend fun refreshCharacter(
        id: CharacterId,
        maxAgeSeconds: Long,
    ) = refresh(CharacterKind.Character, id.number, maxAgeSeconds) {
        val character = remote.fetchCharacter(id) ?: throw CharacterNotFoundException(id)
        local.writeCharacter(id, character.toModel())
    }

    /** Erases the cache. */
    suspend fun clearCharacterCache() = withContext(dispatchers.io) { local.clearAll() }

    /** Every page of characters, read until the API has no more; a cold flow. */
    internal fun characterPages(id: VnId): Flow<Page<VnCharacter>> =
        remote.characterPages(id).map { page -> page.toPage { it.toModel() } }

    private suspend fun refresh(
        kind: CharacterKind,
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
        kind: CharacterKind,
        ownerId: Int,
        maxAgeSeconds: Long,
    ): Boolean {
        val fetchedAt =
            try {
                local.fetchedAt(kind, ownerId)
            } catch (corrupt: CorruptCharacterCacheException) {
                errorReporter.capture(corrupt)
                local.discard(kind, ownerId)
                null
            } ?: return false
        local.touch(kind, ownerId)
        return clock.epochSecond() - fetchedAt.epochSecond in 0 until maxAgeSeconds
    }
}
