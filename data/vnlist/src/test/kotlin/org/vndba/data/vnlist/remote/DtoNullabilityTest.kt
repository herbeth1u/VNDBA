package org.vndba.data.vnlist.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.vndba.core.network.NetworkJson
import org.vndba.core.testing.fixture
import org.vndba.support.vndbclient.VndbPage

/** Every declared-nullable member of the DTOs of `:data:vnlist` decodes as `null` (L3-I21, `docs/api/dto-nullability.md`). */
class DtoNullabilityTest {
    private fun entries(): List<UlistEntryDto> = NetworkJson.decodeFromString<VndbPage<UlistEntryDto>>(fixture("edge-ulist-nulls.json")).results

    @Test
    fun anEntryDecodesWithEveryNullableValueNull() {
        val entry = entries().first()

        assertNull(entry.voted)
        assertNull(entry.vote)
        assertNull(entry.notes)
        assertNull(entry.labels.single().label)
    }

    @Test
    fun theVnOfAnEntryDecodesWithEveryNullableValueNull() {
        val vn = entries().first().vn

        assertNull(vn.alttitle)
        assertNull(vn.titles.single().latin)
        assertNull(vn.olang)
        assertNull(vn.released)
        assertNull(vn.length)
        assertNull(vn.lengthMinutes)
        assertNull(vn.lengthVotes)
        assertNull(vn.rating)
        assertNull(vn.votecount)
        val image = vn.image
        assertNull(image?.id)
        assertNull(image?.url)
        assertNull(image?.thumbnail)
        assertNull(image?.dims)
        assertNull(image?.thumbnailDims)
        assertNull(image?.sexual)
        assertNull(image?.violence)
        assertNull(image?.votecount)
    }

    @Test
    fun aVnWithANullImageDecodes() {
        assertNull(entries().last().vn.image)
    }

    @Test
    fun aLabelWithANullCountDecodes() {
        val label = NetworkJson.decodeFromString<UlistLabelsDto>(fixture("edge-ulist-labels-nulls.json")).labels.single()

        assertEquals(1, label.id)
        assertNull(label.count)
    }
}
