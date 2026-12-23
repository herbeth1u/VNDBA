package org.vndba.data.vndetails

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.core.network.NetworkJson
import org.vndba.core.testing.fixture
import org.vndba.data.vndetails.remote.CharacterDto
import org.vndba.data.vndetails.remote.ReleaseDto
import org.vndba.support.vndbclient.VndbPage
import org.vndba.support.vndbmodel.VnId

class CharacterReleaseDecodingTest {
    private fun characters(name: String): VndbPage<CharacterDto> = NetworkJson.decodeFromString(fixture(name))

    private fun releases(name: String): VndbPage<ReleaseDto> = NetworkJson.decodeFromString(fixture(name))

    @Test
    fun decodesTheRecordedCharacters() {
        val page = characters("real-characters-v4.json")

        assertEquals(3, page.results.size)
        assertTrue(page.more)
        assertTrue(page.results.all { it.id.startsWith("c") && it.name.isNotBlank() })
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
        assertEquals("r1", vns[1].release?.id)
    }

    @Test
    fun decodesTheRecordedReleases() {
        val page = releases("real-releases-v4.json")

        assertEquals(3, page.results.size)
        assertTrue(page.more)
        assertTrue(page.results.all { it.id.startsWith("r") && it.title.isNotBlank() })
        assertTrue(page.results.all { release -> release.vns.any { it.id == VnId(4) } })
    }

    @Test
    fun resolutionAsAnArrayOrAStringDecodes() {
        val releases = releases("edge-releases-shapes.json").results

        assertEquals(JsonArray(listOf(JsonPrimitive(1280), JsonPrimitive(720))), releases[0].resolution)
        assertEquals(JsonPrimitive("non-standard"), releases[1].resolution)
    }

    @Test
    fun nullUncensoredIsNull() {
        val releases = releases("edge-releases-shapes.json").results

        assertNull(releases[0].uncensored)
        assertEquals(true, releases[0].official)
    }

    @Test
    fun mediaAndProducersAndLanguagesDecode() {
        val release = releases("edge-releases-shapes.json").results.first()

        assertEquals("dvd", release.media.single().medium)
        assertEquals(2, release.media.single().qty)
        assertEquals("p1", release.producers.single().id)
        assertEquals(true, release.producers.single().developer)
        assertEquals("en", release.languages.single().lang)
        assertNull(release.languages.single().latin)
        assertEquals(VnId(1), release.vns.single().id)
        assertEquals(JsonPrimitive("x1"), release.extlinks.single().id)
    }
}
