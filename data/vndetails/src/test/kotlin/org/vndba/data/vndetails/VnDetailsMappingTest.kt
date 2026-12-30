package org.vndba.data.vndetails

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.vndba.core.network.NetworkJson
import org.vndba.core.testing.fixture
import org.vndba.data.vndetails.model.Birthday
import org.vndba.data.vndetails.model.CharacterGender
import org.vndba.data.vndetails.model.CharacterSex
import org.vndba.data.vndetails.model.RelationType
import org.vndba.data.vndetails.model.Resolution
import org.vndba.data.vndetails.remote.CharacterDto
import org.vndba.data.vndetails.remote.CharacterVnDto
import org.vndba.data.vndetails.remote.ExtLinkDto
import org.vndba.data.vndetails.remote.RelationDto
import org.vndba.data.vndetails.remote.ReleaseDto
import org.vndba.data.vndetails.remote.ReleaseLanguageDto
import org.vndba.data.vndetails.remote.ScreenshotDto
import org.vndba.data.vndetails.remote.VnDetailsDto
import org.vndba.data.vndetails.remote.VnLinksDto
import org.vndba.data.vndetails.remote.VnRelationsDto
import org.vndba.data.vndetails.remote.VnScreenshotsDto
import org.vndba.data.vndetails.remote.VnStaffDto
import org.vndba.data.vndetails.remote.VnSummaryDto
import org.vndba.data.vndetails.remote.VnTagsDto
import org.vndba.data.vndetails.remote.toModel
import org.vndba.support.vndbmodel.DisplayTitles
import org.vndba.support.vndbmodel.ImageSize
import org.vndba.support.vndbmodel.Released
import org.vndba.support.vndbmodel.VnId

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

    private fun release(resolution: JsonElement?) = ReleaseDto(id = "r1", title = "T", resolution = resolution)

    @Test
    fun theSixPartsAreFlattenedIntoOneModel() {
        val model = edgeDetails().toModel()

        assertEquals(VnId(1), model.summary.id)
        assertEquals(listOf("g1"), model.tags.map { it.id })
        assertEquals(emptyList<Any>(), model.screenshots)
        assertEquals(listOf("s1"), model.staff.map { it.id })
        assertEquals(listOf("c1"), model.voiceActors.map { it.character?.id })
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
    fun resolutionIsMappedOnlyForTwoIntegers() {
        fun resolution(element: JsonElement?) = release(element).toModel().resolution

        assertEquals(Resolution(1280, 720), resolution(JsonArray(listOf(JsonPrimitive(1280), JsonPrimitive(720)))))
        assertNull(resolution(JsonArray(listOf(JsonPrimitive(1280)))))
        assertNull(resolution(JsonArray(listOf(JsonPrimitive(1280), JsonPrimitive(720), JsonPrimitive(1)))))
        assertNull(resolution(JsonArray(listOf(JsonPrimitive("a"), JsonPrimitive("b")))))
        assertNull(resolution(JsonArray(listOf(JsonPrimitive(1280.5), JsonPrimitive(720)))))
        assertNull(resolution(JsonArray(listOf(JsonPrimitive("1280"), JsonPrimitive("720")))))
        assertNull(resolution(JsonPrimitive("non-standard")))
        assertNull(resolution(JsonObject(emptyMap())))
        assertNull(resolution(JsonNull))
        assertNull(resolution(null))
    }

    @Test
    fun birthdayIsMappedOnlyForTwoElements() {
        fun birthday(list: List<Int>?) = CharacterDto(id = "c1", name = "N", birthday = list).toModel().birthday

        assertEquals(Birthday(3, 14), birthday(listOf(3, 14)))
        assertNull(birthday(listOf(3)))
        assertNull(birthday(listOf(3, 14, 1)))
        assertNull(birthday(null))
        // The count is checked, not the values: they are kept as they are.
        assertEquals(Birthday(13, 40), birthday(listOf(13, 40)))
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
        val release = ReleaseDto(id = "r1", title = "T", alttitle = " ", languages = listOf(ReleaseLanguageDto("en", latin = " ")))

        assertNull(summary.alttitle)
        assertNull(relation.alttitle)
        assertNull(release.toModel().alttitle)
        assertNull(
            release
                .toModel()
                .languages
                .single()
                .latin,
        )
        assertEquals("kept", ReleaseLanguageDto("en", latin = "kept").toModel().latin)
    }

    @Test
    fun releasedIsParsed() {
        fun released(raw: String?) = VnSummaryDto(id = VnId(1), title = "T", released = raw).toModel().released

        assertEquals(Released.FullDate(2020, 5, 17), released("2020-05-17"))
        assertEquals(Released.YearAndMonth(2020, 5), released("2020-05"))
        assertEquals(Released.YearOnly(2020), released("2020"))
        assertEquals(Released.Tba, released("TBA"))
        assertNull(released(null))
        assertEquals(Released.FullDate(2020, 5, 17), release(null).copy(released = "2020-05-17").toModel().released)
        assertEquals(Released.Tba, RelationDto(id = VnId(2), title = "R", relation = "seq", released = "TBA").toModel().released)
    }

    @Test
    fun anUnknownRelationIsKept() {
        assertEquals(listOf(RelationType.Unrecognised("zzz")), edgeDetails().toModel().relations.map { it.relation })
    }

    @Test
    fun sexAndGenderStayLists() {
        val character = CharacterDto(id = "c1", name = "N", sex = listOf("f", "m"), gender = listOf("f")).toModel()

        assertEquals(listOf(CharacterSex.Known.Female, CharacterSex.Known.Male), character.sex)
        assertEquals(listOf(CharacterGender.Known.Female), character.gender)
    }

    @Test
    fun aCharacterVnWithNullReleaseStaysNull() {
        val character =
            CharacterDto(id = "c1", name = "N", vns = listOf(CharacterVnDto(id = VnId(1), release = null))).toModel()

        assertNull(character.vns.single().release)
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
