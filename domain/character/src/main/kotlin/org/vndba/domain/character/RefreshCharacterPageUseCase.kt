package org.vndba.domain.character

import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.supervisorScope
import org.vndba.data.character.CharacterRepository
import org.vndba.data.config.RemoteConfigRepository
import org.vndba.data.vndetails.VnDetailsRepository
import org.vndba.support.vndbmodel.CharacterId

/** Brings the page of a character up to date, with the age of the remote configuration. */
class RefreshCharacterPageUseCase(
    private val characterRepository: CharacterRepository,
    private val vnDetailsRepository: VnDetailsRepository,
    private val remoteConfigRepository: RemoteConfigRepository,
) {
    /**
     * The character and its visual novels are asked at the same time, and the failure of one does not stop the other.
     * With [force], VNDB is always asked. When both have ended, throws the failure of the character, otherwise the one
     * of the visual novels.
     */
    suspend operator fun invoke(
        id: CharacterId,
        force: Boolean,
    ) {
        val maxAgeSeconds = if (force) 0L else freshSeconds()
        supervisorScope {
            val character = async { characterRepository.refreshCharacter(id, maxAgeSeconds) }
            val visualNovels = async { vnDetailsRepository.refreshVnsOfCharacter(id, maxAgeSeconds) }
            joinAll(character, visualNovels)
            character.await()
            visualNovels.await()
        }
    }

    private suspend fun freshSeconds(): Long =
        remoteConfigRepository.config
            .first()
            .detailsFreshSeconds
            .toLong()
}
