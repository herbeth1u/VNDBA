package org.vndba.data.vnlist.remote

import kotlinx.serialization.decodeFromString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.vndba.core.network.NetworkJson
import org.vndba.data.vnlist.fixture
import org.vndba.data.vnlist.model.UlistEntryLabel
import org.vndba.data.vnlist.model.UlistLabel
import org.vndba.data.vnlist.model.UlistSweepEntry
import org.vndba.support.vndbclient.VndbPage
import org.vndba.support.vndbmodel.DisplayTitles
import org.vndba.support.vndbmodel.ImageSize
import org.vndba.support.vndbmodel.Released
import org.vndba.support.vndbmodel.VnId
import java.time.Instant

class UlistMappingTest {
    private val entries: List<UlistEntryDto> =
        NetworkJson.decodeFromString<VndbPage<UlistEntryDto>>(fixture("edge-ulist-page.json")).results

    @Test
    fun releasedIsParsedForTheFiveStates() {
        assertEquals(
            listOf(
                Released.FullDate(2020, 5, 17),
                Released.Tba,
                Released.YearOnly(2020),
                Released.YearAndMonth(2020, 5),
                null,
            ),
            entries.map { it.toModel().vn.released },
        )
    }

    @Test
    fun epochSecondsBecomeInstants() {
        val first = entries[0].toModel()
        assertEquals(Instant.ofEpochSecond(1_700_000_000), first.added)
        assertEquals(Instant.ofEpochSecond(1_700_000_100), first.lastmod)
        assertEquals(Instant.ofEpochSecond(1_700_000_050), first.voted)

        val epoch = UlistEntryDto(VnId(9), added = 0, lastmod = 1, vn = UlistVnDto(title = "T")).toModel()
        assertEquals(Instant.EPOCH, epoch.added)
    }

    @Test
    fun aNullVotedStaysNull() {
        val second = entries[1].toModel()

        assertNull(second.voted)
        assertNull(second.vote)
    }

    @Test
    fun blankAlttitleBecomesNull() {
        val dto = UlistVnDto(title = "T", alttitle = "  ")

        assertNull(dto.toModel().alttitle)
        assertEquals("Orig", UlistVnDto(title = "T", alttitle = "Orig").toModel().alttitle)
    }

    @Test
    fun titlesAndImageAreMapped() {
        val vn = entries[0].toModel().vn

        assertEquals("ja", vn.titles.single().lang)
        assertEquals("y", vn.titles.single().latin)
        assertEquals("https://example.org/t1.jpg", vn.image?.thumbnail)
        assertEquals(0.5, vn.image?.violence)
        assertEquals(ImageSize(100, 150), vn.image?.size)
    }

    @Test
    fun entryLabelsKeepTheirOrder() {
        assertEquals(
            listOf(UlistEntryLabel(1, "Playing"), UlistEntryLabel(7, "Voted")),
            entries[0].toModel().labels,
        )
    }

    @Test
    fun labelsDtoBecomesAList() {
        val labels =
            NetworkJson
                .decodeFromString<UlistLabelsDto>(fixture("edge-ulist-labels.json"))
                .labels
                .map { it.toModel() }

        assertEquals(
            listOf(
                UlistLabel(0, isPrivate = false, label = "No label", count = 2),
                UlistLabel(1, isPrivate = false, label = "Playing", count = 1),
                UlistLabel(10, isPrivate = true, label = "Custom A", count = null),
            ),
            labels,
        )
    }

    @Test
    fun sweepEntryMapsTheLastmod() {
        assertEquals(
            UlistSweepEntry(VnId(1), Instant.ofEpochSecond(1_700_000_100)),
            UlistSweepDto(VnId(1), 1_700_000_100).toModel(),
        )
    }

    @Test
    fun displayTitlesAppliesTheTitleRule() {
        val first = entries[0].toModel().vn
        val withAlt = UlistVnDto(title = "Three", alttitle = "Orig").toModel()

        assertEquals(DisplayTitles("Card One", "Card One"), first.displayTitles)
        assertEquals(DisplayTitles(romanized = "Three", original = "Orig"), withAlt.displayTitles)
    }
}
