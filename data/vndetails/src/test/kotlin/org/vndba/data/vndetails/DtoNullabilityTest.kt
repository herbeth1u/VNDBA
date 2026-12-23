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
import org.vndba.data.vndetails.remote.CharacterDto
import org.vndba.data.vndetails.remote.ReleaseDto
import org.vndba.data.vndetails.remote.VnLinksDto
import org.vndba.data.vndetails.remote.VnRelationsDto
import org.vndba.data.vndetails.remote.VnScreenshotsDto
import org.vndba.data.vndetails.remote.VnStaffDto
import org.vndba.data.vndetails.remote.VnSummaryDto
import org.vndba.data.vndetails.remote.VnTagsDto
import org.vndba.support.vndbclient.VndbPage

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

    private fun characters(): List<CharacterDto> = NetworkJson.decodeFromString<VndbPage<CharacterDto>>(fixture("edge-characters-nulls.json")).results

    private fun release(): ReleaseDto = NetworkJson.decodeFromString<VndbPage<ReleaseDto>>(fixture("edge-releases-nulls.json")).results.single()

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

    @Test
    fun aCharacterDecodesWithEveryNullableValueNull() {
        val character = characters().first()

        assertNull(character.original)
        assertNull(character.description)
        assertNull(character.image)
        assertNull(character.age)
        assertNull(character.birthday)
        assertNull(character.bloodType)
        assertNull(character.height)
        assertNull(character.weight)
        assertNull(character.bust)
        assertNull(character.waist)
        assertNull(character.hips)
        assertNull(character.cup)
        val trait = character.traits.single()
        assertNull(trait.groupId)
        assertNull(trait.groupName)
        assertNull(trait.spoiler)
        assertNull(trait.lie)
        val vn = character.vns.single()
        assertNull(vn.role)
        assertNull(vn.spoiler)
        assertNull(vn.release)
    }

    @Test
    fun sexAndGenderKeepTheNullElementsAtTheirPosition() {
        val character = characters().first()

        assertEquals(listOf(null, "b"), character.sex)
        assertEquals(listOf("m", null), character.gender)
        assertEquals(listOf(null, null), characters().last().sex)
        assertEquals(listOf(null, null), characters().last().gender)
    }

    @Test
    fun aNullSexAndGenderDecodeAsAnEmptyList() {
        val character = characters()[1]

        assertEquals(emptyList<String?>(), character.sex)
        assertEquals(emptyList<String?>(), character.gender)
    }

    @Test
    fun aReleaseDecodesWithEveryNullableValueNull() {
        val release = release()

        assertNull(release.alttitle)
        assertNull(release.released)
        assertNull(release.minage)
        assertNull(release.patch)
        assertNull(release.freeware)
        assertNull(release.uncensored)
        assertNull(release.official)
        assertNull(release.hasEro)
        assertNull(release.voiced)
        assertNull(release.resolution)
        assertNull(release.engine)
        assertNull(release.gtin)
        assertNull(release.catalog)
        assertNull(release.notes)
        val language = release.languages.single()
        assertNull(language.title)
        assertNull(language.latin)
        assertNull(language.mtl)
        assertNull(language.main)
        assertNull(release.media.single().qty)
        assertNull(release.vns.single().rtype)
        val producer = release.producers.single()
        assertNull(producer.name)
        assertNull(producer.original)
        assertNull(producer.developer)
        assertNull(producer.publisher)
        val link = release.extlinks.single()
        assertNull(link.label)
        assertNull(link.name)
        assertNull(link.id)
    }
}
