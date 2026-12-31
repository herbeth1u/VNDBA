package org.vndba.domain.descriptionparser

import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.inject
import org.vndba.domain.descriptionparser.DescriptionPart.Spoiler
import org.vndba.domain.descriptionparser.DescriptionPart.Text
import org.vndba.domain.descriptionparser.DescriptionStyle.Bold
import org.vndba.domain.descriptionparser.DescriptionStyle.Code
import org.vndba.domain.descriptionparser.DescriptionStyle.Italic
import org.vndba.domain.descriptionparser.DescriptionStyle.Quote
import org.vndba.domain.descriptionparser.DescriptionStyle.Strikethrough
import org.vndba.domain.descriptionparser.DescriptionStyle.Underline

private const val S = "https://vndb.org"

/** `API-PIT-10`. */
class ParseDescriptionUseCaseTest : KoinTest {
    @get:Rule
    val koinRule = KoinTestRule.create { modules(descriptionParserDomainModule) }

    private val parse: ParseDescriptionUseCase by inject()

    private fun assertParts(
        raw: String,
        vararg expected: DescriptionPart,
    ) = assertEquals(raw, expected.toList(), parse(raw))

    private fun text(
        text: String,
        vararg styles: DescriptionStyle,
        link: String? = null,
    ) = Text(text, styles.toSet(), link)

    @Test
    fun theStylesAreKept() {
        assertParts("a [b]b[/b] c", text("a "), text("b", Bold), text(" c"))
        assertParts("[i]a[/i][u]b[/u][s]c[/s]", text("a", Italic), text("b", Underline), text("c", Strikethrough))
        assertParts("[B]a[/b]", text("a", Bold))
    }

    @Test
    fun theTagsNestAsOnVndb() {
        assertParts("[b][i]a[/i][/b]", text("a", Bold, Italic))
        assertParts("[b]a[i]b[/b]c", text("a", Bold), text("b[/b]c", Bold, Italic))
        assertParts("[b][quote]a[/quote][/b]", text("[quote]a[/quote]", Bold))
    }

    @Test
    fun anUnclosedTagAppliesToTheEnd() {
        assertParts("a [b]b c", text("a "), text("b c", Bold))
        assertParts("a [spoiler]b", text("a "), Spoiler(listOf(text("b"))))
        assertParts("[url=https://a.org/x]b", text("b", link = "https://a.org/x"))
        assertParts(
            "[From [url=https://a.org/[/url]A]",
            text("[From "),
            text("A]", link = "https://a.org/[/url"),
        )
    }

    @Test
    fun aLinkHasAWholeAddress() {
        assertParts("[url=/c200]Sara[/url]", text("Sara", link = "$S/c200"))
        assertParts(
            "[From [url=https://a.org/]A[/url]]",
            text("[From "),
            text("A", link = "https://a.org/"),
            text("]"),
        )
        assertParts("[url=/v1]v2 [b]x[/b][/url]", text("v2 [b]x[/b]", link = "$S/v1"))
    }

    @Test
    fun aBareIdIsALink() {
        assertParts(
            "See v17, c1 and d9#4.2.",
            text("See "),
            text("v17", link = "$S/v17"),
            text(", "),
            text("c1", link = "$S/c1"),
            text(" and "),
            text("d9#4.2", link = "$S/d9#4.2"),
            text("."),
        )
        val noId = "av17 v17a v17-x x-v17 _v17 év17 v0 v017"
        assertParts(noId, text(noId))
    }

    @Test
    fun aBareAddressIsALink() {
        assertParts("See https://vndb.org/v17.", text("See "), text("$S/v17", link = "$S/v17"), text("."))
        assertParts(
            "see [url=https://a.org x",
            text("see [url="),
            text("https://a.org", link = "https://a.org"),
            text(" x"),
        )
    }

    @Test
    fun aSpoilerHoldsItsTexts() {
        assertParts(
            "a [spoiler] [b]b[/b] c [/spoiler] d",
            text("a "),
            Spoiler(listOf(text("b", Bold), text(" c"))),
            text(" d"),
        )
        assertParts("[spoiler]a[spoiler]b[/spoiler]c[/spoiler]", Spoiler(listOf(text("abc"))))
        assertParts(
            "[spoiler]a[/spoiler][spoiler]b[/spoiler]",
            Spoiler(listOf(text("a"))),
            Spoiler(listOf(text("b"))),
        )
        assertParts("[spoiler] [/spoiler]a", text("a"))
    }

    @Test
    fun rawAndCodeKeepTheirTags() {
        assertParts("[raw][b]x[/b] v17[/raw]", text("[b]x[/b] v17"))
        assertParts("[code]a  [b]x[/b][/code]b", text("a  [b]x[/b]", Code), text("\nb"))
    }

    @Test
    fun aBlockIsOnItsOwnLine() {
        val expected = arrayOf(text("a\n"), text("b", Quote), text("\nc"))
        assertParts("a[quote]b[/quote]c", *expected)
        assertParts("a\n[quote]\nb[/quote]\nc", *expected)
    }

    @Test
    fun theBlankSpaceIsReduced() {
        assertParts("  a  b\r\n\n\n\nc \n", text("a b\n\nc"))
        assertParts("")
        assertParts("  \n")
        assertParts("[b][/b]")
    }

    @Test
    fun anUnknownBracketIsAText() {
        val raw = "[sic] [url]a[/url] [url=a.org]b[/url] [/b]"
        assertParts(raw, text(raw))
    }
}
