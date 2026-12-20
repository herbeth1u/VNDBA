package org.vndba.data.vnlist.remote

import kotlinx.serialization.decodeFromString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.core.network.NetworkJson
import org.vndba.data.vnlist.fixture
import org.vndba.support.vndbclient.VndbPage
import org.vndba.support.vndbmodel.ImageDto
import org.vndba.support.vndbmodel.VnId

class UlistDecodingTest {
    private fun entries(): VndbPage<UlistEntryDto> = NetworkJson.decodeFromString(fixture("edge-ulist-page.json"))

    @Test
    fun decodesAnEntryWithAllMembers() {
        val page = entries()
        val first = page.results.first()

        assertEquals(5, page.results.size)
        assertTrue(page.more)
        assertEquals(VnId(1), first.id)
        assertEquals(1_700_000_000L, first.added)
        assertEquals(1_700_000_100L, first.lastmod)
        assertEquals(1_700_000_050L, first.voted)
        assertEquals(85, first.vote)
        assertEquals("note", first.notes)
        assertEquals(listOf(UlistEntryLabelDto(1, "Playing"), UlistEntryLabelDto(7, "Voted")), first.labels)
        assertEquals("Card One", first.vn.title)
        assertNull(first.vn.alttitle)
        assertEquals("ja", first.vn.olang)
        assertEquals(
            "ja",
            first.vn.titles
                .single()
                .lang,
        )
        assertEquals("2020-05-17", first.vn.released)
        assertEquals(3, first.vn.length)
        assertEquals(600, first.vn.lengthMinutes)
        assertEquals(4, first.vn.lengthVotes)
        assertEquals(71.5, first.vn.rating)
        assertEquals(10, first.vn.votecount)
        // `sexual` is written as `0` and `violence` as `0.5`: both decode as Double.
        val image: ImageDto = requireNotNull(first.vn.image)
        assertEquals(0.0, image.sexual)
        assertEquals(0.5, image.violence)
        assertEquals(listOf(100, 150), image.dims)
    }

    @Test
    fun decodesAnEntryWithNullVoteAndNullImage() {
        val second = entries().results[1]

        assertNull(second.voted)
        assertNull(second.vote)
        assertNull(second.notes)
        assertTrue(second.labels.isEmpty())
        assertNull(second.vn.image)
        assertTrue(second.vn.titles.isEmpty())
    }

    @Test
    fun decodesEveryReleasedState() {
        assertEquals(
            listOf("2020-05-17", "TBA", "2020", "2020-05", null),
            entries().results.map { it.vn.released },
        )
    }

    @Test
    fun decodesALabelList() {
        val labels = NetworkJson.decodeFromString<UlistLabelsDto>(fixture("edge-ulist-labels.json")).labels

        assertEquals(listOf(0, 1, 10), labels.map { it.id })
        assertEquals(listOf(false, false, true), labels.map { it.isPrivate })
        assertEquals(listOf("No label", "Playing", "Custom A"), labels.map { it.label })
        assertEquals(listOf(2, 1, null), labels.map { it.count })
    }

    @Test
    fun decodesASweepPage() {
        val page = NetworkJson.decodeFromString<VndbPage<UlistSweepDto>>(fixture("edge-ulist-sweep-page.json"))

        assertFalse(page.more)
        assertEquals(listOf(VnId(1), VnId(2)), page.results.map { it.id })
        assertEquals(listOf(1_700_000_100L, 1_700_000_300L), page.results.map { it.lastmod })
    }

    @Test
    fun theEntryIdIsAVnId() {
        assertEquals(listOf(1, 2, 3, 4, 5).map { VnId(it) }, entries().results.map { it.id })
    }
}
