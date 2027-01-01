package org.vndba.data.character

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.vndba.core.network.NetworkJson
import org.vndba.core.testing.fixture
import org.vndba.data.character.remote.CharacterDto
import org.vndba.support.vndbclient.VndbPage

/**
 * Every DTO of `:data:character` decodes a fixture in which each declared-nullable value is `null` and each nullable element is `null`
 * (L3-I21, `docs/api/dto-nullability.md`). `NetworkJson` coerces an explicit `null` of a property that has a default, so
 * every assertion checks that the decoded value is `null` and not a substitute.
 */
class DtoNullabilityTest {
    private fun characters(): List<CharacterDto> = NetworkJson.decodeFromString<VndbPage<CharacterDto>>(fixture("edge-characters-nulls.json")).results

    @Test
    fun aCharacterDecodesWithEveryNullableValueNull() {
        val character = characters().first()

        assertNull(character.original)
        assertNull(character.description)
        assertNull(character.image)
        assertNull(character.age)
        assertNull(character.birthday)
        assertNull(character.bloodType)
        assertNull(character.height)
        assertNull(character.weight)
        assertNull(character.bust)
        assertNull(character.waist)
        assertNull(character.hips)
        assertNull(character.cup)
        val trait = character.traits.single()
        assertNull(trait.groupId)
        assertNull(trait.groupName)
        assertNull(trait.spoiler)
        assertNull(trait.lie)
        assertNull(trait.sexual)
        val vn = character.vns.single()
        assertNull(vn.role)
        assertNull(vn.spoiler)
        assertNull(vn.release)
    }

    @Test
    fun sexAndGenderKeepTheNullElementsAtTheirPosition() {
        val character = characters().first()

        assertEquals(listOf(null, "b"), character.sex)
        assertEquals(listOf("m", null), character.gender)
        assertEquals(listOf(null, null), characters().last().sex)
        assertEquals(listOf(null, null), characters().last().gender)
    }

    @Test
    fun aNullSexAndGenderDecodeAsAnEmptyList() {
        val character = characters()[1]

        assertEquals(emptyList<String?>(), character.sex)
        assertEquals(emptyList<String?>(), character.gender)
    }
}
