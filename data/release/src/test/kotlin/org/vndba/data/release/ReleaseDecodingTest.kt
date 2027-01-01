package org.vndba.data.release

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.core.network.NetworkJson
import org.vndba.core.testing.fixture
import org.vndba.data.release.remote.ReleaseDto
import org.vndba.support.vndbclient.VndbPage
import org.vndba.support.vndbmodel.VnId

class ReleaseDecodingTest {
    private fun releases(name: String): VndbPage<ReleaseDto> = NetworkJson.decodeFromString(fixture(name))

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
