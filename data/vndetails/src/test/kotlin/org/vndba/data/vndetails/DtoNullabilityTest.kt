package org.vndba.data.vndetails

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.vndba.core.network.NetworkJson
import org.vndba.core.testing.fixture
import org.vndba.data.vndetails.remote.LinkedVnDto
import org.vndba.data.vndetails.remote.VnLinksDto
import org.vndba.data.vndetails.remote.VnRelationsDto
import org.vndba.data.vndetails.remote.VnScreenshotsDto
import org.vndba.data.vndetails.remote.VnStaffDto
import org.vndba.data.vndetails.remote.VnSummaryDto
import org.vndba.data.vndetails.remote.VnTagsDto

/**
 * Every DTO of `:data:vndetails` decodes a fixture in which each declared-nullable value is `null` and each nullable
 * element is `null` (L3-I21, `docs/api/dto-nullability.md`). `NetworkJson` coerces an explicit `null` of a property
 * that has a default, so every assertion checks that the decoded value is `null` and not a substitute.
 */
class DtoNullabilityTest {
    /** The one element of `results` of the VN fixture, which holds the six parts side by side. */
    private fun element(): JsonObject =
        Json
            .parseToJsonElement(fixture("edge-vn-details-nulls.json"))
            .jsonObject
            .getValue("results")
            .jsonArray
            .first()
            .jsonObject

    @Test
    fun theSummaryDecodesWithEveryNullableValueNull() {
        val summary = NetworkJson.decodeFromJsonElement<VnSummaryDto>(element())

        assertNull(summary.alttitle)
        assertNull(summary.titles.single().latin)
        assertNull(summary.olang)
        assertNull(summary.description)
        assertNull(summary.image)
        assertNull(summary.released)
        assertNull(summary.devstatus)
        assertNull(summary.length)
        assertNull(summary.lengthMinutes)
        assertNull(summary.lengthVotes)
        assertNull(summary.rating)
        assertNull(summary.votecount)
        assertNull(summary.average)
        val developer = summary.developers.single()
        assertNull(developer.original)
        assertNull(developer.type)
    }

    @Test
    fun theTagsDecodeWithEveryNullableValueNull() {
        val tag = NetworkJson.decodeFromJsonElement<VnTagsDto>(element()).tags.single()

        assertNull(tag.rating)
        assertNull(tag.spoiler)
        assertNull(tag.lie)
        assertNull(tag.category)
    }

    @Test
    fun theScreenshotsDecodeWithEveryNullableValueNull() {
        val screenshots =
            NetworkJson.decodeFromJsonElement<VnScreenshotsDto>(element()).screenshots
        val empty = screenshots.first()

        assertNull(empty.id)
        assertNull(empty.url)
        assertNull(empty.thumbnail)
        assertNull(empty.dims)
        assertNull(empty.thumbnailDims)
        assertNull(empty.sexual)
        assertNull(empty.violence)
        assertNull(empty.votecount)
        assertNull(empty.release)
        assertNull(screenshots.last().release?.title)
    }

    @Test
    fun theStaffAndVoiceActorsDecodeWithEveryNullableValueNull() {
        val dto = NetworkJson.decodeFromJsonElement<VnStaffDto>(element())

        val entry = dto.staff.single()
        assertNull(entry.aid)
        assertNull(entry.eid)
        assertNull(entry.name)
        assertNull(entry.original)
        assertNull(entry.role)
        assertNull(entry.note)
        val bare = dto.va.first()
        assertNull(bare.note)
        assertNull(bare.character)
        assertNull(bare.staff)
        val full = dto.va.last()
        assertNull(full.note)
        assertNull(full.character?.name)
        assertNull(full.character?.original)
        assertNull(full.character?.image)
        assertNull(full.staff?.aid)
        assertNull(full.staff?.name)
        assertNull(full.staff?.original)
    }

    @Test
    fun theRelationsDecodeWithEveryNullableValueNull() {
        val relation =
            NetworkJson.decodeFromJsonElement<VnRelationsDto>(element()).relations.single()

        assertNull(relation.alttitle)
        assertNull(relation.relationOfficial)
        assertNull(relation.released)
        assertNull(relation.rating)
        assertNull(relation.olang)
        assertNull(relation.devstatus)
        assertNull(relation.length)
        assertNull(relation.lengthMinutes)
        val image = relation.image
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
    fun aLinkedVisualNovelDecodesWithEveryNullableValueNull() {
        val vn = NetworkJson.decodeFromJsonElement<LinkedVnDto>(element())

        assertNull(vn.alttitle)
        assertNull(vn.released)
        assertNull(vn.length)
        assertNull(vn.lengthMinutes)
        assertNull(vn.image)
        assertNull(vn.va.first().character)
        assertEquals(emptyList<Any>(), NetworkJson.decodeFromString<LinkedVnDto>("""{"id":"v1","title":"T","va":null}""").va)
    }

    @Test
    fun theLinksAndEditionsDecodeWithEveryNullableValueNull() {
        val dto = NetworkJson.decodeFromJsonElement<VnLinksDto>(element())

        val link = dto.extlinks.single()
        assertNull(link.label)
        assertNull(link.name)
        assertNull(link.id)
        val edition = dto.editions.single()
        assertNull(edition.lang)
        assertNull(edition.official)
    }
}
