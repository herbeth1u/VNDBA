package org.vndba.domain.descriptionparser

import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.inject
import org.vndba.domain.descriptionparser.DescriptionPart.Spoiler
import org.vndba.domain.descriptionparser.DescriptionPart.Text

class ParseDescriptionUseCaseTest : KoinTest {
    @get:Rule
    val koinRule = KoinTestRule.create { modules(descriptionParserDomainModule) }

    private val parse: ParseDescriptionUseCase by inject()

    private fun assertParts(
        raw: String,
        vararg expected: DescriptionPart,
    ) = assertEquals(raw, expected.toList(), parse(raw))

    @Test
    fun theTagsAreRemoved() {
        for (tag in listOf("b", "i", "u", "s", "quote", "B", "I", "U", "S", "QUOTE")) {
            assertParts("a [$tag]text[/$tag] z", Text("a text z"))
        }
        assertParts("a [url=/v17]text[/url] z", Text("a text z"))
        assertParts("a [URL=https://vndb.org/v17]text[/URL] z", Text("a text z"))

        // A bracket that is not one of the tags is a text.
        assertParts("text [Edited from X]", Text("text [Edited from X]"))
        assertParts("[quote=X]text[/quote]", Text("[quote=X]text"))
    }

    /** `L8-I5`. */
    @Test
    fun aSpoilerIsHidden() {
        assertParts("a [spoiler]secret[/spoiler] z", Text("a "), Spoiler, Text(" z"))
        assertParts("a [spoiler]one [SPOILER]two[/SPOILER] three[/spoiler] z", Text("a "), Spoiler, Text(" z"))
        assertParts("a [spoiler]secret [b]to the end[/b]", Text("a "), Spoiler)
        assertParts("[spoiler]secret[/spoiler]", Spoiler)
        assertParts(
            "a [spoiler]one[/spoiler] m [spoiler]two[/spoiler] z",
            Text("a "),
            Spoiler,
            Text(" m "),
            Spoiler,
            Text(" z"),
        )
        assertParts("a[/spoiler] z", Text("a z"))
        // The character that marks a hidden passage does not come from the text.
        assertParts("a\uE000 z", Text("a z"))
    }

    @Test
    fun rawKeepsItsTags() {
        assertParts("[raw][b]x[/b][/raw]", Text("[b]x[/b]"))
        assertParts("[code][b]x[/b][/code]", Text("[b]x[/b]"))
        assertParts("[raw][spoiler]x[/code][/raw] [b]y[/b]", Text("[spoiler]x[/code] y"))
        assertParts("[spoiler][raw][b]x[/b][/raw][/spoiler]", Spoiler)
    }

    @Test
    fun theBlankLinesAreReduced() {
        assertParts("a\n\n\n\nz", Text("a\n\nz"))
        assertParts("a\r\n\r\nz", Text("a\n\nz"))
        assertParts("a\r\nz", Text("a\nz"))
        assertParts("\n a \r\n", Text("a"))
        assertParts("[b] [/b]\n[url=/v17][/url]")
        assertParts("")
    }
}
