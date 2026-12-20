package org.vndba.data.vndetails

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.vndba.data.vndetails.remote.CHARACTER_DETAILS
import org.vndba.data.vndetails.remote.RELEASE_DETAILS
import org.vndba.data.vndetails.remote.VN_DETAILS
import org.vndba.data.vndetails.remote.VN_LINKS
import org.vndba.data.vndetails.remote.VN_RELATIONS
import org.vndba.data.vndetails.remote.VN_SCREENSHOTS
import org.vndba.data.vndetails.remote.VN_STAFF
import org.vndba.data.vndetails.remote.VN_SUMMARY
import org.vndba.data.vndetails.remote.VN_TAGS
import org.vndba.support.vndbclient.FieldSet

/** The strings below are the table of contracts, "Field sets", written a second time on purpose. */
class VnDetailsFieldSetsTest {
    private val vnSummary =
        "title,alttitle,titles.lang,titles.title,titles.latin,titles.official,titles.main,olang,aliases,description," +
            "image.id,image.url,image.thumbnail,image.dims,image.thumbnail_dims,image.sexual,image.violence," +
            "image.votecount,released,languages,platforms,devstatus,length,length_minutes,length_votes,rating," +
            "votecount,average,developers.id,developers.name,developers.original,developers.type"
    private val vnTags = "tags.id,tags.name,tags.rating,tags.spoiler,tags.lie,tags.category"
    private val vnScreenshots =
        "screenshots.id,screenshots.url,screenshots.thumbnail,screenshots.dims,screenshots.thumbnail_dims," +
            "screenshots.sexual,screenshots.violence,screenshots.votecount,screenshots.release.id," +
            "screenshots.release.title"
    private val vnStaff =
        "staff.id,staff.aid,staff.eid,staff.name,staff.original,staff.role,staff.note,va.note,va.character.id," +
            "va.character.name,va.character.original,va.character.image.url,va.character.image.sexual," +
            "va.character.image.violence,va.staff.id,va.staff.aid,va.staff.name,va.staff.original"
    private val vnRelations =
        "relations.id,relations.title,relations.alttitle,relations.relation,relations.relation_official," +
            "relations.released,relations.rating,relations.olang,relations.devstatus,relations.image.thumbnail," +
            "relations.image.sexual,relations.image.violence"
    private val vnLinks =
        "extlinks.url,extlinks.label,extlinks.name,extlinks.id,editions.eid,editions.lang,editions.name," +
            "editions.official"
    private val characterDetails =
        "id,name,original,aliases,description,image.url,image.dims,image.sexual,image.violence,sex,gender,age," +
            "birthday,blood_type,height,weight,bust,waist,hips,cup,traits.id,traits.name,traits.group_id," +
            "traits.group_name,traits.spoiler,traits.lie,vns.id,vns.role,vns.spoiler,vns.release.id"
    private val releaseDetails =
        "id,title,alttitle,languages.lang,languages.title,languages.latin,languages.mtl,languages.main,platforms," +
            "media.medium,media.qty,released,minage,patch,freeware,uncensored,official,has_ero,voiced,resolution," +
            "engine,gtin,catalog,notes,vns.id,vns.rtype,producers.id,producers.name,producers.original," +
            "producers.developer,producers.publisher,extlinks.url,extlinks.label,extlinks.name,extlinks.id"

    private val everySet: Map<String, FieldSet> =
        mapOf(
            "VN_SUMMARY" to VN_SUMMARY,
            "VN_TAGS" to VN_TAGS,
            "VN_SCREENSHOTS" to VN_SCREENSHOTS,
            "VN_STAFF" to VN_STAFF,
            "VN_RELATIONS" to VN_RELATIONS,
            "VN_LINKS" to VN_LINKS,
            "VN_DETAILS" to VN_DETAILS,
            "CHARACTER_DETAILS" to CHARACTER_DETAILS,
            "RELEASE_DETAILS" to RELEASE_DETAILS,
        )

    @Test
    fun eachSetEqualsTheDocumentedString() {
        assertEquals(vnSummary, VN_SUMMARY.value)
        assertEquals(vnTags, VN_TAGS.value)
        assertEquals(vnScreenshots, VN_SCREENSHOTS.value)
        assertEquals(vnStaff, VN_STAFF.value)
        assertEquals(vnRelations, VN_RELATIONS.value)
        assertEquals(vnLinks, VN_LINKS.value)
        assertEquals(characterDetails, CHARACTER_DETAILS.value)
        assertEquals(releaseDetails, RELEASE_DETAILS.value)
    }

    @Test
    fun vnDetailsIsTheSixSetsJoinedInOrder() {
        assertEquals(
            listOf(vnSummary, vnTags, vnScreenshots, vnStaff, vnRelations, vnLinks).joinToString(","),
            VN_DETAILS.value,
        )
    }

    @Test
    fun vnSummaryHasNoPopularity() {
        everySet.forEach { (name, set) ->
            assertFalse("$name must not select popularity (API-FLD-7)", "popularity" in set.value.split(','))
        }
    }

    @Test
    fun noSetHasWhitespaceOrAnEmptyName() {
        everySet.forEach { (name, set) ->
            assertFalse("$name has whitespace", set.value.any { it.isWhitespace() })
            assertFalse("$name has an empty name", set.value.split(',').any { it.isEmpty() })
        }
    }
}
