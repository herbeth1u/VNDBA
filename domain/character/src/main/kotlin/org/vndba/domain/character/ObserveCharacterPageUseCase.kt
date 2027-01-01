package org.vndba.domain.character

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import org.vndba.data.character.CharacterRepository
import org.vndba.data.character.model.VnCharacter
import org.vndba.data.vndetails.VnDetailsRepository
import org.vndba.support.vndbmodel.CharacterId
import org.vndba.support.vndbmodel.VnId

/** The stored page of a character. */
class ObserveCharacterPageUseCase(
    private val characterRepository: CharacterRepository,
    private val vnDetailsRepository: VnDetailsRepository,
) {
    /** Null without a copy. Until the character has its own copy, the one of the visual novel [from] is used. */
    operator fun invoke(
        id: CharacterId,
        from: VnId?,
    ): Flow<CharacterPage?> =
        combine(observeCharacter(id, from), vnDetailsRepository.observeVnsOfCharacter(id)) { character, vns ->
            character?.let { CharacterPage(it, vns?.visualNovels, vns?.voices.orEmpty()) }
        }.distinctUntilChanged()

    private fun observeCharacter(
        id: CharacterId,
        from: VnId?,
    ): Flow<VnCharacter?> {
        val own = characterRepository.observeCharacter(id)
        if (from == null) return own
        return combine(own, characterRepository.observeCharacters(from)) { character, ofVn ->
            character ?: ofVn?.find { it.id == id }
        }
    }
}
