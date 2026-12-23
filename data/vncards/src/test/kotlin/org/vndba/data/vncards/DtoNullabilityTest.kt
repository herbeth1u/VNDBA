package org.vndba.data.vncards

import org.junit.Assert.assertNull
import org.junit.Test
import org.vndba.core.network.NetworkJson
import org.vndba.core.testing.fixture
import org.vndba.data.vncards.remote.VnCardDto
import org.vndba.support.vndbclient.VndbPage

/** Every declared-nullable member of `VnCardDto` decodes as `null` (L3-I21, `docs/api/dto-nullability.md`). */
class DtoNullabilityTest {
    private fun cards(): List<VnCardDto> = NetworkJson.decodeFromString<VndbPage<VnCardDto>>(fixture("edge-card-nulls.json")).results

    @Test
    fun aCardDecodesWithEveryNullableValueNull() {
        val card = cards().first()

        assertNull(card.alttitle)
        assertNull(card.olang)
        assertNull(card.image)
        assertNull(card.released)
        assertNull(card.rating)
        assertNull(card.votecount)
        assertNull(card.lengthMinutes)
        assertNull(card.length)
    }

    @Test
    fun anImageWithEveryMemberNullDecodes() {
        val image = cards().last().image

        assertNull(image?.id)
        assertNull(image?.url)
        assertNull(image?.thumbnail)
        assertNull(image?.dims)
        assertNull(image?.thumbnailDims)
        assertNull(image?.sexual)
        assertNull(image?.violence)
        assertNull(image?.votecount)
    }
}
