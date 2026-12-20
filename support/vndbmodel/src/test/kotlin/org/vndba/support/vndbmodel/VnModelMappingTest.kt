package org.vndba.support.vndbmodel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VnModelMappingTest {
    @Test
    fun sizeOfNeedsExactlyTwoElements() {
        assertNull(sizeOf(null))
        assertNull(sizeOf(emptyList()))
        assertNull(sizeOf(listOf(100)))
        assertEquals(ImageSize(100, 200), sizeOf(listOf(100, 200)))
        assertNull(sizeOf(listOf(100, 200, 300)))
        assertEquals(ImageSize(0, 0), sizeOf(listOf(0, 0)))
    }

    @Test
    fun imageMapsEveryMember() {
        val image =
            ImageDto(
                id = "cv1",
                url = "https://example.org/a.jpg",
                thumbnail = "https://example.org/t.jpg",
                dims = listOf(800, 600),
                thumbnailDims = listOf(256, 192),
                sexual = 0.5,
                violence = 1.0,
                votecount = 12,
            ).toModel()
        assertEquals(
            VnImage(
                id = "cv1",
                url = "https://example.org/a.jpg",
                thumbnail = "https://example.org/t.jpg",
                size = ImageSize(800, 600),
                thumbnailSize = ImageSize(256, 192),
                sexual = 0.5,
                violence = 1.0,
                votecount = 12,
            ),
            image,
        )
    }

    @Test
    fun imageWithEveryMemberNullMapsToNullMembers() {
        assertEquals(VnImage(null, null, null, null, null, null, null, null), ImageDto().toModel())
    }

    @Test
    fun titleMapsBlankLatinToNull() {
        assertNull(TitleDto("ja", "x", latin = "").toModel().latin)
        assertNull(TitleDto("ja", "x", latin = "  ").toModel().latin)
        assertNull(TitleDto("ja", "x", latin = null).toModel().latin)
        assertEquals("y", TitleDto("ja", "x", latin = "y").toModel().latin)
    }

    @Test
    fun titleKeepsAnEmptyOfficialAndMainAsFalse() {
        val title = TitleDto(lang = "en", title = "x").toModel()
        assertFalse(title.official)
        assertFalse(title.main)
        assertTrue(TitleDto("en", "x", official = true, main = true).toModel().let { it.official && it.main })
    }

    @Test
    fun pageHoldsItemsAndHasMore() {
        val page = Page(items = listOf(1, 2, 3), hasMore = true)
        assertEquals(listOf(1, 2, 3), page.items)
        assertTrue(page.hasMore)
    }
}
