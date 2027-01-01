package org.vndba.data.vndetails

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.vndba.core.network.NetworkJson
import org.vndba.core.testing.fixture
import org.vndba.data.vndetails.model.RelationType
import org.vndba.data.vndetails.remote.RelationDto
import org.vndba.data.vndetails.remote.ScreenshotDto
import org.vndba.data.vndetails.remote.VnDetailsDto
import org.vndba.data.vndetails.remote.VnLinksDto
import org.vndba.data.vndetails.remote.VnRelationsDto
import org.vndba.data.vndetails.remote.VnScreenshotsDto
import org.vndba.data.vndetails.remote.VnStaffDto
import org.vndba.data.vndetails.remote.VnSummaryDto
import org.vndba.data.vndetails.remote.VnTagsDto
import org.vndba.data.vndetails.remote.toModel
import org.vndba.support.vndbmodel.CharacterId
import org.vndba.support.vndbmodel.DisplayTitles
import org.vndba.support.vndbmodel.ExtLinkDto
import org.vndba.support.vndbmodel.ImageSize
import org.vndba.support.vndbmodel.LengthBand
import org.vndba.support.vndbmodel.Released
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbmodel.toModel

class VnDetailsMappingTest {
    private fun edgeDetails(): VnDetailsDto {
        val element: JsonObject =
            Json
                .parseToJsonElement(fixture("edge-vn-details-unknowns.json"))
                .jsonObject
                .getValue("results")
                .jsonArray
                .first()
                .jsonObject
        return VnDetailsDto(
            summary = NetworkJson.decodeFromJsonElement<VnSummaryDto>(element),
            tags = NetworkJson.decodeFromJsonElement<VnTagsDto>(element),
            screenshots = NetworkJson.decodeFromJsonElement<VnScreenshotsDto>(element),
            staff = NetworkJson.decodeFromJsonElement<VnStaffDto>(element),
            relations = NetworkJson.decodeFromJsonElement<VnRelationsDto>(element),
            links = NetworkJson.decodeFromJsonElement<VnLinksDto>(element),
        )
    }

    @Test
    fun theSixPartsAreFlattenedIntoOneModel() {
        val model = edgeDetails().toModel()

        assertEquals(VnId(1), model.summary.id)
        assertEquals(listOf("g1"), model.tags.map { it.id })
        assertEquals(emptyList<Any>(), model.screenshots)
        assertEquals(listOf("s1"), model.staff.map { it.id })
        assertEquals(listOf(CharacterId(1)), model.voiceActors.map { it.character?.id })
        assertEquals(listOf(VnId(2)), model.relations.map { it.id })
        assertEquals(3, model.extlinks.size)
        assertEquals(listOf(1), model.editions.map { it.eid })
    }

    @Test
    fun extlinkIdIsAStringForANumberAStringAndNull() {
        assertEquals(listOf("5", "b1", null), edgeDetails().toModel().extlinks.map { it.id })
        assertNull(ExtLinkDto(url = "u", id = JsonNull).toModel().id)
        assertNull(ExtLinkDto(url = "u", id = null).toModel().id)
    }

    @Test
    fun screenshotDimsBecomeSizes() {
        val screenshot = ScreenshotDto(dims = listOf(100, 200), thumbnailDims = listOf(1)).toModel()

        assertEquals(ImageSize(100, 200), screenshot.size)
        assertNull(screenshot.thumbnailSize)
    }

    @Test
    fun blankLatinAndAlttitleBecomeNull() {
        val summary = VnSummaryDto(id = VnId(1), title = "T", alttitle = "  ").toModel()
        val relation = RelationDto(id = VnId(2), title = "R", relation = "seq", alttitle = "").toModel()

        assertNull(summary.alttitle)
        assertNull(relation.alttitle)
    }

    @Test
    fun releasedIsParsed() {
        fun released(raw: String?) = VnSummaryDto(id = VnId(1), title = "T", released = raw).toModel().released

        assertEquals(Released.FullDate(2020, 5, 17), released("2020-05-17"))
        assertEquals(Released.YearAndMonth(2020, 5), released("2020-05"))
        assertEquals(Released.YearOnly(2020), released("2020"))
        assertEquals(Released.Tba, released("TBA"))
        assertNull(released(null))
        assertEquals(Released.Tba, RelationDto(id = VnId(2), title = "R", relation = "seq", released = "TBA").toModel().released)
    }

    @Test
    fun theLengthOfARelation() {
        for ((length, minutes) in listOf(5 to 3_600, 5 to null, null to 3_600, null to null)) {
            val relation = RelationDto(id = VnId(2), title = "R", relation = "seq", length = length, lengthMinutes = minutes).toModel()

            assertEquals(length, relation.length)
            assertEquals(minutes, relation.lengthMinutes)
            assertEquals(LengthBand.of(length, minutes), relation.lengthBand)
        }
    }

    @Test
    fun anUnknownRelationIsKept() {
        assertEquals(listOf(RelationType.Unrecognised("zzz")), edgeDetails().toModel().relations.map { it.relation })
    }

    @Test
    fun displayTitlesAppliesTheTitleRule() {
        val model = edgeDetails().toModel()
        val withOriginal = VnSummaryDto(id = VnId(1), title = "Romaji", alttitle = "Original").toModel()

        assertEquals(DisplayTitles("Fixture", "Fixture"), model.summary.displayTitles)
        assertEquals(DisplayTitles("R", "R"), model.relations.single().displayTitles)
        assertEquals(DisplayTitles("Romaji", "Original"), withOriginal.displayTitles)
    }
}
