package org.vndba.data.character

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.vndba.data.character.model.Birthday
import org.vndba.data.character.model.CharacterGender
import org.vndba.data.character.model.CharacterSex
import org.vndba.data.character.remote.CharacterDto
import org.vndba.data.character.remote.CharacterTraitDto
import org.vndba.data.character.remote.CharacterVnDto
import org.vndba.data.character.remote.toModel
import org.vndba.support.vndbmodel.CharacterId
import org.vndba.support.vndbmodel.VnId

class CharacterMappingTest {
    @Test
    fun birthdayIsMappedOnlyForTwoElements() {
        fun birthday(list: List<Int>?) = CharacterDto(id = CharacterId(1), name = "N", birthday = list).toModel().birthday

        assertEquals(Birthday(3, 14), birthday(listOf(3, 14)))
        assertNull(birthday(listOf(3)))
        assertNull(birthday(listOf(3, 14, 1)))
        assertNull(birthday(null))
        // The count is checked, not the values: they are kept as they are.
        assertEquals(Birthday(13, 40), birthday(listOf(13, 40)))
    }

    @Test
    fun sexAndGenderStayLists() {
        val character = CharacterDto(id = CharacterId(1), name = "N", sex = listOf("f", "m"), gender = listOf("f")).toModel()

        assertEquals(listOf(CharacterSex.Known.Female, CharacterSex.Known.Male), character.sex)
        assertEquals(listOf(CharacterGender.Known.Female), character.gender)
    }

    @Test
    fun aCharacterVnWithNullReleaseStaysNull() {
        val character =
            CharacterDto(id = CharacterId(1), name = "N", vns = listOf(CharacterVnDto(id = VnId(1), release = null))).toModel()

        assertNull(character.vns.single().release)
    }

    @Test
    fun aSexualTrait() {
        for (sexual in listOf(true, false, null)) {
            assertEquals(sexual, CharacterTraitDto(id = "i1", name = "T", sexual = sexual).toModel().sexual)
        }
    }
}
