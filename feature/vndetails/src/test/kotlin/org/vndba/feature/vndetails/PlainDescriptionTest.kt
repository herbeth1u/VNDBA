package org.vndba.feature.vndetails

import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.vndba.domain.designsystem.message.UiText

class PlainDescriptionTest {
    private val spoiler = UiText.Resource(R.string.vndetails_spoiler)

    private fun assertPlain(
        expected: String,
        raw: String,
    ) = assertEquals(raw, UiText.Plain(expected), plainDescription(raw))

    @Test
    fun theTagsAreRemoved() {
        for (tag in listOf("b", "i", "u", "s", "quote", "B", "I", "U", "S", "QUOTE")) {
            assertPlain("a text z", "a [$tag]text[/$tag] z")
        }
        assertPlain("a text z", "a [url=/v17]text[/url] z")
        assertPlain("a text z", "a [URL=https://vndb.org/v17]text[/URL] z")

        // A bracket that is not one of the tags is a text.
        assertPlain("text [Edited from X]", "text [Edited from X]")
        assertPlain("[quote=X]text", "[quote=X]text[/quote]")
    }

    /** `L8-I5`. */
    @Test
    fun aSpoilerIsHidden() {
        fun joined(vararg parts: UiText) = UiText.Joined(persistentListOf(*parts))

        assertEquals(
            joined(UiText.Plain("a "), spoiler, UiText.Plain(" z")),
            plainDescription("a [spoiler]secret[/spoiler] z"),
        )
        assertEquals(
            joined(UiText.Plain("a "), spoiler, UiText.Plain(" z")),
            plainDescription("a [spoiler]one [SPOILER]two[/SPOILER] three[/spoiler] z"),
        )
        assertEquals(joined(UiText.Plain("a "), spoiler), plainDescription("a [spoiler]secret [b]to the end[/b]"))
        assertEquals(joined(spoiler), plainDescription("[spoiler]secret[/spoiler]"))
        assertEquals(
            joined(UiText.Plain("a "), spoiler, UiText.Plain(" m "), spoiler, UiText.Plain(" z")),
            plainDescription("a [spoiler]one[/spoiler] m [spoiler]two[/spoiler] z"),
        )
        assertPlain("a z", "a[/spoiler] z")
        // The character that marks a hidden passage does not come from the text.
        assertPlain("a z", "a\uE000 z")
    }

    @Test
    fun rawKeepsItsTags() {
        assertPlain("[b]x[/b]", "[raw][b]x[/b][/raw]")
        assertPlain("[b]x[/b]", "[code][b]x[/b][/code]")
        assertPlain("[spoiler]x[/code] y", "[raw][spoiler]x[/code][/raw] [b]y[/b]")
        assertEquals(
            UiText.Joined(persistentListOf(spoiler)),
            plainDescription("[spoiler][raw][b]x[/b][/raw][/spoiler]"),
        )
    }

    @Test
    fun theBlankLinesAreReduced() {
        assertPlain("a\n\nz", "a\n\n\n\nz")
        assertPlain("a\n\nz", "a\r\n\r\nz")
        assertPlain("a\nz", "a\r\nz")
        assertPlain("a", "\n a \r\n")
        assertNull(plainDescription("[b] [/b]\n[url=/v17][/url]"))
        assertNull(plainDescription(""))
    }
}
