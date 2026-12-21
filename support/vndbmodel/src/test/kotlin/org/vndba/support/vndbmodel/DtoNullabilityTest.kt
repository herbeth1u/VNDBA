package org.vndba.support.vndbmodel

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Every declared-nullable member of `ImageDto` and `TitleDto` decodes as `null` (L3-I21,
 * `docs/api/dto-nullability.md`). `NetworkJson` lives in `:core:network`, which this module does not depend on, so the
 * test builds the same configuration.
 */
class DtoNullabilityTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
            coerceInputValues = true
        }

    @Test
    fun anImageWithEveryMemberNullDecodes() {
        val image =
            json.decodeFromString<ImageDto>(
                """{"id":null,"url":null,"thumbnail":null,"dims":null,"thumbnail_dims":null,""" +
                    """"sexual":null,"violence":null,"votecount":null}""",
            )

        assertNull(image.id)
        assertNull(image.url)
        assertNull(image.thumbnail)
        assertNull(image.dims)
        assertNull(image.thumbnailDims)
        assertNull(image.sexual)
        assertNull(image.violence)
        assertNull(image.votecount)
    }

    @Test
    fun anImageWithNoMemberDecodes() {
        assertEquals(ImageDto(), json.decodeFromString<ImageDto>("{}"))
    }

    @Test
    fun aTitleWithANullLatinDecodes() {
        val title = json.decodeFromString<TitleDto>("""{"lang":"ja","title":"x","latin":null}""")

        assertNull(title.latin)
        assertEquals(false, title.official)
        assertEquals(false, title.main)
    }
}
