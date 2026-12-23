package org.vndba.data.vncards

import kotlinx.serialization.decodeFromString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.core.network.NetworkJson
import org.vndba.core.testing.fixture
import org.vndba.data.vncards.remote.VnCardDto
import org.vndba.support.vndbclient.VndbPage
import org.vndba.support.vndbmodel.ImageDto
import org.vndba.support.vndbmodel.VnId

class VnCardsDecodingTest {
    private fun decode(name: String): VndbPage<VnCardDto> = NetworkJson.decodeFromString(fixture(name))

    @Test
    fun decodesTheRecordedSearch() {
        val page = decode("real-search-clannad.json")

        assertEquals(3, page.results.size)
        assertTrue(page.more)
        val first = page.results.first()
        assertEquals(VnId(4), first.id)
        assertEquals("CLANNAD", first.title)
        assertNull(first.alttitle)
        assertEquals("ja", first.olang)
        assertEquals("2004-04-28", first.released)
        assertNotNull(first.rating)
        assertNotNull(first.image?.thumbnail)
        assertEquals(0.0, first.image?.sexual)
    }

    @Test
    fun decodesTheRecordedTopRanking() {
        val page = decode("real-top.json")

        assertEquals(3, page.results.size)
        assertTrue(page.results.all { it.rating != null && it.votecount != null })
        assertTrue("sorted by rating, descending", page.results.map { it.rating!! }.let { it == it.sortedDescending() })
    }

    @Test
    fun decodesEveryEdgeState() {
        val page = decode("edge-card-states.json")
        val cards = page.results

        assertEquals(5, cards.size)
        assertEquals(false, page.more)
        // v1: every member, and an unknown key (`zzz`) that is ignored.
        assertEquals(
            VnCardDto(
                id = VnId(1),
                title = "Card One",
                alttitle = null,
                olang = "ja",
                image = ImageDto(thumbnail = "https://example.org/t1.jpg", sexual = 0.0, violence = 0.5),
                released = "2020-05-17",
                rating = 71.5,
                votecount = 10,
                lengthMinutes = 600,
                length = 3,
            ),
            cards[0],
        )
        // v2: a blank alttitle is kept as it is by the DTO, a null rating, a sexual score written as `1`.
        assertEquals("  ", cards[1].alttitle)
        assertNull(cards[1].rating)
        assertEquals(1.0, cards[1].image?.sexual)
        assertEquals("2020-05", cards[1].released)
        // v3: a null image, a year only, and no length.
        assertNull(cards[2].image)
        assertEquals("2020", cards[2].released)
        assertNull(cards[2].length)
        assertNull(cards[2].lengthMinutes)
        // v4: an image object with every member null, and TBA.
        assertEquals(ImageDto(thumbnail = null, sexual = null, violence = null), cards[3].image)
        assertEquals("TBA", cards[3].released)
        // v5: a null released and no image member at all.
        assertNull(cards[4].released)
        assertNull(cards[4].image)
    }
}
