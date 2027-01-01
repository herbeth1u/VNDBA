package org.vndba.domain.character

import org.vndba.data.character.model.VnCharacter
import org.vndba.data.vndetails.model.CharacterVoice
import org.vndba.data.vndetails.model.LinkedVn

/** [visualNovels] is null without a copy of them. */
data class CharacterPage(
    val character: VnCharacter,
    val visualNovels: List<LinkedVn>?,
    val voices: List<CharacterVoice>,
)
