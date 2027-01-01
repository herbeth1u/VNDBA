package org.vndba.data.character

import kotlinx.serialization.decodeFromString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.core.network.NetworkJson
import org.vndba.core.testing.fixture
import org.vndba.data.character.remote.CharacterDto
import org.vndba.support.vndbclient.VndbPage
import org.vndba.support.vndbmodel.ReleaseId
import org.vndba.support.vndbmodel.VnId

class CharacterDecodingTest {
    private fun characters(name: String): VndbPage<CharacterDto> = NetworkJson.decodeFromString(fixture(name))

    @Test
    fun decodesTheRecordedCharacters() {
        val page = characters("real-characters-v4.json")

        assertEquals(3, page.results.size)
        assertTrue(page.more)
        assertTrue(page.results.all { it.name.isNotBlank() })
        assertTrue(page.results.any { it.vns.isNotEmpty() })
    }

    @Test
    fun sexAndGenderAreLists() {
        val first = characters("edge-characters-shapes.json").results.first()

        assertEquals(listOf("f", "f"), first.sex)
        assertEquals(listOf("f", "f"), first.gender)
        assertEquals(emptyList<String>(), characters("edge-characters-shapes.json").results.last().sex)
    }

    @Test
    fun birthdayIsMonthAndDay() {
        val characters = characters("edge-characters-shapes.json").results

        assertEquals(listOf(3, 14), characters.first().birthday)
        assertNull(characters.last().birthday)
    }

    @Test
    fun nullCupAndAgeAreNull() {
        val first = characters("edge-characters-shapes.json").results.first()

        assertNull(first.cup)
        assertNull(first.age)
        assertEquals(80, first.bust)
    }

    @Test
    fun aCharacterVnWithNullReleaseDecodes() {
        val vns = characters("edge-characters-shapes.json").results.first().vns

        assertEquals(listOf(VnId(1), VnId(2)), vns.map { it.id })
        assertNull(vns[0].release)
        assertEquals(ReleaseId(1), vns[1].release?.id)
    }
}
