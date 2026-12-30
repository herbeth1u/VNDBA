package org.vndba.domain.descriptionparser

private val TAG = Regex("""\[(/?)(b|i|u|s|url|spoiler|quote|raw|code)]|\[url=[^\]]*]""", RegexOption.IGNORE_CASE)

private val BLANK_LINES = Regex("\n{3,}")

/** Stands for a hidden passage while the text is built: a character of the private use area. */
private const val HIDDEN = "\uE000"

/** Reads the BBCode of a description of VNDB. For now, the formatting tags are removed: lot LP keeps them. */
class ParseDescriptionUseCase {
    /** The parts of [raw], in order. Empty when nothing is left without the tags. */
    operator fun invoke(raw: String): List<DescriptionPart> {
        val text = DescriptionReader().read(raw.replace(HIDDEN, "").replace("\r\n", "\n"))
        // A hidden passage stands between two pieces.
        val pieces = text.replace(BLANK_LINES, "\n\n").trim().split(HIDDEN)
        return pieces.flatMapIndexed { index, piece ->
            listOfNotNull(
                DescriptionPart.Spoiler.takeIf { index > 0 },
                DescriptionPart.Text(piece).takeIf { piece.isNotEmpty() },
            )
        }
    }
}

private class DescriptionReader {
    private val out = StringBuilder()

    /** The number of `[spoiler]` that are open. */
    private var spoilers = 0

    /** `raw` or `code` while it is open: VNDB interprets no tag inside. */
    private var verbatim: String? = null

    fun read(text: String): String {
        var position = 0
        for (tag in TAG.findAll(text)) {
            write(text.substring(position, tag.range.first))
            position = tag.range.last + 1
            readTag(tag)
        }
        write(text.substring(position))
        return out.toString()
    }

    private fun write(text: String) {
        if (spoilers == 0) out.append(text)
    }

    private fun readTag(tag: MatchResult) {
        val isClosing = tag.groups[1]?.value == "/"
        val name = tag.groups[2]?.value?.lowercase() ?: "url"
        when {
            verbatim != null && !(isClosing && name == verbatim) -> write(tag.value)
            name == "raw" || name == "code" -> verbatim = if (isClosing) null else name
            name == "spoiler" -> readSpoiler(isClosing)
        }
    }

    private fun readSpoiler(isClosing: Boolean) {
        if (isClosing) {
            spoilers = maxOf(0, spoilers - 1)
        } else {
            write(HIDDEN)
            spoilers++
        }
    }
}
