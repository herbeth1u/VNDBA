package org.vndba.data.vndetails

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.core.network.NetworkJson
import org.vndba.core.testing.fixture
import org.vndba.data.vndetails.remote.VnLinksDto
import org.vndba.data.vndetails.remote.VnRelationsDto
import org.vndba.data.vndetails.remote.VnScreenshotsDto
import org.vndba.data.vndetails.remote.VnStaffDto
import org.vndba.data.vndetails.remote.VnSummaryDto
import org.vndba.data.vndetails.remote.VnTagsDto
import org.vndba.support.vndbmodel.CharacterId
import org.vndba.support.vndbmodel.VnId

class VnDetailsDecodingTest {
    /** The one element of `results` of a fixture, which holds the six parts side by side. */
    private fun element(name: String): JsonObject =
        Json
            .parseToJsonElement(fixture(name))
            .jsonObject
            .getValue("results")
            .jsonArray
            .first()
            .jsonObject

    private fun summary(element: JsonObject): VnSummaryDto = NetworkJson.decodeFromJsonElement(element)

    private fun tags(element: JsonObject): VnTagsDto = NetworkJson.decodeFromJsonElement(element)

    private fun staff(element: JsonObject): VnStaffDto = NetworkJson.decodeFromJsonElement(element)

    private fun relations(element: JsonObject): VnRelationsDto = NetworkJson.decodeFromJsonElement(element)

    private fun links(element: JsonObject): VnLinksDto = NetworkJson.decodeFromJsonElement(element)

    private fun screenshots(element: JsonObject): VnScreenshotsDto = NetworkJson.decodeFromJsonElement(element)

    @Test
    fun decodesTheSixPartsOfV4() {
        val element = element("real-vn-v4-details.json")

        val summary = summary(element)
        assertEquals(VnId(4), summary.id)
        assertEquals("CLANNAD", summary.title)
        assertEquals("ja", summary.olang)
        assertNotNull(summary.rating)
        assertTrue(summary.titles.isNotEmpty())
        assertTrue(summary.developers.isNotEmpty())
        assertTrue(tags(element).tags.isNotEmpty())
        assertTrue(screenshots(element).screenshots.isNotEmpty())
        val staff = staff(element)
        assertTrue(staff.staff.isNotEmpty())
        assertTrue(staff.va.isNotEmpty())
        assertTrue(relations(element).relations.isNotEmpty())
        val links = links(element)
        assertTrue(links.extlinks.isNotEmpty())
        assertTrue(links.editions.isNotEmpty())
    }

    @Test
    fun decodesTheSparseV71586() {
        val element = element("real-vn-v71586-details.json")

        val summary = summary(element)
        assertEquals(VnId(71586), summary.id)
        assertEquals("TBA", summary.released)
        assertNull(summary.rating)
        assertNull(summary.description)
        assertNull(summary.length)
        assertEquals(emptyList<Any>(), summary.developers)
        assertEquals(emptyList<Any>(), summary.languages)
        assertEquals(emptyList<Any>(), screenshots(element).screenshots)
        assertEquals(emptyList<Any>(), staff(element).staff)
        assertEquals(emptyList<Any>(), staff(element).va)
        assertEquals(emptyList<Any>(), relations(element).relations)
        assertEquals(emptyList<Any>(), links(element).extlinks)
        assertEquals(emptyList<Any>(), links(element).editions)
    }

    @Test
    fun decodesUnknownRelationValue() {
        val relation = relations(element("edge-vn-details-unknowns.json")).relations.single()

        assertEquals("zzz", relation.relation)
        assertEquals(false, relation.relationOfficial)
        assertNull(relation.image)
    }

    @Test
    fun decodesNullStaffEid() {
        val entry = staff(element("edge-vn-details-unknowns.json")).staff.single()

        assertNull(entry.eid)
        assertEquals(1, entry.aid)
        assertEquals("scenario", entry.role)
    }

    @Test
    fun decodesNullVoiceActorNote() {
        val actor = staff(element("edge-vn-details-unknowns.json")).va.single()

        assertNull(actor.note)
        assertEquals("s2", actor.staff?.id)
    }

    @Test
    fun decodesNullVoiceActorCharacterImage() {
        val actor = staff(element("edge-vn-details-unknowns.json")).va.single()

        assertEquals(CharacterId(1), actor.character?.id)
        assertNull(actor.character?.image)
    }

    @Test
    fun decodesExtlinkIdAsNumberAndAsString() {
        val ids = links(element("edge-vn-details-unknowns.json")).extlinks.map { it.id }

        assertEquals(listOf(JsonPrimitive(5), JsonPrimitive("b1"), null), ids)
    }

    @Test
    fun decodesBlankLatin() {
        assertEquals("", summary(element("edge-vn-details-unknowns.json")).titles.single().latin)
    }

    @Test
    fun decodesNullAlttitle() {
        assertNull(summary(element("edge-vn-details-unknowns.json")).alttitle)
    }

    @Test
    fun decodesTagLieAndSpoiler() {
        val tag = tags(element("edge-vn-details-unknowns.json")).tags.single()

        assertEquals(2.5, tag.rating)
        assertEquals(1, tag.spoiler)
        assertEquals(true, tag.lie)
        assertEquals("cont", tag.category)
    }

    @Test
    fun ignoresAnUnknownKey() {
        // The fixture holds `"zzz":1` at the top level of the element: every part still decodes.
        val element = element("edge-vn-details-unknowns.json")

        assertTrue(element.containsKey("zzz"))
        assertEquals(VnId(1), summary(element).id)
    }
}
