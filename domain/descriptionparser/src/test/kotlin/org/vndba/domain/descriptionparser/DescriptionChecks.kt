package org.vndba.domain.descriptionparser

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.vndba.domain.descriptionparser.DescriptionPart.Spoiler
import org.vndba.domain.descriptionparser.DescriptionPart.Text

/** What looks like a tag of VNDB. */
internal val TAGS = Regex("\\[/?(?i:b|i|u|s|spoiler|quote|code|raw|url)[^ \\t\\n\\x0B\\f\\]]*]")

/** All the texts of the parts, the spoilers included. */
internal fun List<DescriptionPart>.allTexts(): List<Text> =
    flatMap { part ->
        when (part) {
            is Text -> listOf(part)
            is Spoiler -> part.texts
        }
    }

/** The visible text of the parts is in the source, in order, and only tags are missing. */
internal fun assertKeepsTheText(
    raw: String,
    parts: List<DescriptionPart>,
) {
    val result = visible(parts.allTexts().joinToString("") { it.text })
    assertTrue("a text was added: $raw", isSubsequence(result, of = visible(raw)))
    assertTrue("a text was lost: $raw", isSubsequence(visible(raw.replace(TAGS, "")), of = result))
}

/** No empty text, no space or line break too many outside code, and both ends are visible. */
internal fun assertIsTidy(parts: List<DescriptionPart>) {
    assertTrue("an empty text: $parts", parts.allTexts().none { it.text.isEmpty() })
    assertEndsAreVisible(parts, parts)
    for (group in groupsOf(parts)) {
        if (group.none { DescriptionStyle.Code in it.styles }) {
            val text = group.joinToString("") { it.text }
            assertFalse("two spaces in a row: $parts", "  " in text)
            assertFalse("three line breaks in a row: $parts", "\n\n\n" in text)
        }
    }
}

private fun assertEndsAreVisible(
    group: List<DescriptionPart>,
    parts: List<DescriptionPart>,
) {
    val start = (group.firstOrNull() as? Text)?.text?.firstOrNull()
    val end = (group.lastOrNull() as? Text)?.text?.lastOrNull()
    assertFalse("a blank start: $parts", start?.isWhitespace() == true)
    assertFalse("a blank end: $parts", end?.isWhitespace() == true)
    for (spoiler in group.filterIsInstance<Spoiler>()) {
        assertTrue("an empty spoiler: $parts", spoiler.texts.isNotEmpty())
        assertEndsAreVisible(spoiler.texts, parts)
    }
}

/** The runs of neighbour texts: between two spoilers, or in one spoiler. */
private fun groupsOf(parts: List<DescriptionPart>): List<List<Text>> {
    val groups = mutableListOf(mutableListOf<Text>())
    for (part in parts) {
        when (part) {
            is Text -> {
                groups.last() += part
            }

            is Spoiler -> {
                groups += part.texts.toMutableList()
                groups += mutableListOf<Text>()
            }
        }
    }
    return groups
}

private fun visible(text: String): String = text.filterNot { it.isWhitespace() }

private fun isSubsequence(
    text: String,
    of: String,
): Boolean {
    var matched = 0
    for (char in of) {
        if (matched < text.length && text[matched] == char) matched++
    }
    return matched == text.length
}
