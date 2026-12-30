package org.vndba.data.vncards

import kotlinx.serialization.decodeFromString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.vndba.core.network.NetworkJson
import org.vndba.core.testing.fixture
import org.vndba.data.vncards.model.VnCard
import org.vndba.data.vncards.remote.VnCardDto
import org.vndba.data.vncards.remote.toModel
import org.vndba.support.vndbclient.VndbPage
import org.vndba.support.vndbmodel.DisplayTitles
import org.vndba.support.vndbmodel.ImageDto
import org.vndba.support.vndbmodel.ImageSize
import org.vndba.support.vndbmodel.Language
import org.vndba.support.vndbmodel.Released
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbmodel.VnImage

class VnCardsMappingTest {
    private val edgeCards: List<VnCardDto> =
        NetworkJson.decodeFromString<VndbPage<VnCardDto>>(fixture("edge-card-states.json")).results

    @Test
    fun mapsEveryMember() {
        assertEquals(
            VnCard(
                id = VnId(1),
                title = "Card One",
                alttitle = null,
                olang = Language.Known.Japanese,
                image =
                    VnImage(
                        id = null,
                        url = null,
                        thumbnail = "https://example.org/t1.jpg",
                        size = null,
                        thumbnailSize = null,
                        sexual = 0.0,
                        violence = 0.5,
                        votecount = null,
                    ),
                released = Released.FullDate(2020, 5, 17),
                rating = 71.5,
                votecount = 10,
                lengthMinutes = 600,
                length = 3,
            ),
            edgeCards[0].toModel(),
        )
    }

    @Test
    fun blankAlttitleBecomesNull() {
        assertNull(edgeCards[1].toModel().alttitle)
    }

    @Test
    fun releasedIsParsed() {
        assertEquals(
            listOf(
                Released.FullDate(2020, 5, 17),
                Released.YearAndMonth(2020, 5),
                Released.YearOnly(2020),
                Released.Tba,
                null,
            ),
            edgeCards.map { it.toModel().released },
        )
    }

    @Test
    fun aNullImageStaysNull() {
        assertNull(edgeCards[2].toModel().image)
        assertNull(edgeCards[4].toModel().image)
    }

    @Test
    fun anImageWithEveryMemberNullIsAnImageWithNullMembers() {
        val image = edgeCards[3].toModel().image

        assertEquals(VnImage(null, null, null, null, null, null, null, null), image)
    }

    @Test
    fun imageDimensionsBecomeSizes() {
        val dto = VnCardDto(VnId(9), "T", image = ImageDto(dims = listOf(100, 200), thumbnailDims = listOf(1)))

        assertEquals(ImageSize(100, 200), dto.toModel().image?.size)
        assertNull(dto.toModel().image?.thumbnailSize)
    }

    @Test
    fun displayTitlesAppliesTheTitleRule() {
        val cards = edgeCards.map { it.toModel() }

        // null alttitle, blank alttitle: the original is the title; a real alttitle is the original.
        assertEquals(DisplayTitles("Card One", "Card One"), cards[0].displayTitles)
        assertEquals(DisplayTitles("Card Two", "Card Two"), cards[1].displayTitles)
        assertEquals(DisplayTitles("Card Three", "Three"), cards[2].displayTitles)
    }
}
