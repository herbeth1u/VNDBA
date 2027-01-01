package org.vndba.data.character

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.vndba.data.character.remote.CHARACTER_DETAILS

/** The string below is the one of `docs/api/field-sets.md`, written a second time on purpose. */
class CharacterFieldSetsTest {
    private val characterDetails =
        "id,name,original,aliases,description,image.url,image.dims,image.sexual,image.violence,sex,gender,age," +
            "birthday,blood_type,height,weight,bust,waist,hips,cup,traits.id,traits.name,traits.group_id," +
            "traits.group_name,traits.spoiler,traits.lie,traits.sexual,vns.id,vns.role,vns.spoiler,vns.release.id"

    @Test
    fun eachSetEqualsTheDocumentedString() {
        assertEquals(characterDetails, CHARACTER_DETAILS.value)
    }

    @Test
    fun noSetHasWhitespaceOrAnEmptyName() {
        assertFalse("whitespace", CHARACTER_DETAILS.value.any { it.isWhitespace() })
        assertFalse("an empty name", CHARACTER_DETAILS.value.split(',').any { it.isEmpty() })
    }

    /** `vns` is allowed as the first segment, the one of the entity itself, and never deeper (`API-CLI-7`). */
    @Test
    fun noSetSelectsTheVnsOrTheTagsOfARelatedEntity() {
        for (name in CHARACTER_DETAILS.value.split(',')) {
            val related = name.split('.').drop(1)
            assertFalse("$name selects the vns or the tags of a related entity", "vns" in related || "tags" in related)
        }
    }
}
