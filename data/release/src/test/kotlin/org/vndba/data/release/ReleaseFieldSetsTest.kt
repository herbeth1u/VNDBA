package org.vndba.data.release

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.vndba.data.release.remote.RELEASE_DETAILS

/** The string below is the one of `docs/api/field-sets.md`, written a second time on purpose. */
class ReleaseFieldSetsTest {
    private val releaseDetails =
        "id,title,alttitle,languages.lang,languages.title,languages.latin,languages.mtl,languages.main,platforms," +
            "media.medium,media.qty,released,minage,patch,freeware,uncensored,official,has_ero,voiced,resolution," +
            "engine,gtin,catalog,notes,vns.id,vns.rtype,producers.id,producers.name,producers.original," +
            "producers.developer,producers.publisher,extlinks.url,extlinks.label,extlinks.name,extlinks.id," +
            "images.id,images.url,images.dims,images.thumbnail,images.thumbnail_dims,images.sexual,images.violence," +
            "images.votecount,images.type,images.photo,images.vn,images.languages"

    @Test
    fun eachSetEqualsTheDocumentedString() {
        assertEquals(releaseDetails, RELEASE_DETAILS.value)
    }

    @Test
    fun noSetHasWhitespaceOrAnEmptyName() {
        assertFalse("whitespace", RELEASE_DETAILS.value.any { it.isWhitespace() })
        assertFalse("an empty name", RELEASE_DETAILS.value.split(',').any { it.isEmpty() })
    }

    /** `vns` is allowed as the first segment, the one of the entity itself, and never deeper (`API-CLI-7`). */
    @Test
    fun noSetSelectsTheVnsOrTheTagsOfARelatedEntity() {
        for (name in RELEASE_DETAILS.value.split(',')) {
            val related = name.split('.').drop(1)
            assertFalse("$name selects the vns or the tags of a related entity", "vns" in related || "tags" in related)
        }
    }
}
