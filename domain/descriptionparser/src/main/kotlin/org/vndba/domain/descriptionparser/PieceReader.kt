package org.vndba.domain.descriptionparser

/** What a relative link and a bare id start with. */
private const val SITE = "https://vndb.org"

private const val WORD = "\\p{L}\\p{M}\\p{N}\\p{Pc}"

/** A tag, an id or an address: the expression of VNDB (`VNDB::BBCode`). */
private val TOKEN =
    Regex(
        "\\[/?(?i:b|i|u|s|spoiler|quote|code|url|raw)[^ \\t\\n\\x0B\\f\\]]*]" +
            "|d[1-9][0-9]*#[1-9][0-9]*(?:\\.[1-9][0-9]*)?" +
            "|[tdvprcswgi][1-9][0-9]*\\.[1-9][0-9]*" +
            "|[tdvprcswgiu][1-9][0-9]*" +
            "|https?://[^><\" \\t\\n\\x0B\\f\\]\\[]+[$WORD=/-]",
    )

private val LINK_TAG = Regex("\\[url=((?:https?://|/)[^\\]>]+)]", RegexOption.IGNORE_CASE)

private val NOT_AFTER_A_WORD = Regex("(?<![$WORD-])")
private val NOT_BEFORE_A_WORD = Regex("(?![$WORD-])")

/** A text between two tags, with what the open tags give to it. */
internal data class Piece(
    val text: String,
    val styles: Set<DescriptionStyle>,
    val link: String?,
    /** Changes each time a quote or a code opens or closes. */
    val block: Int,
    /** The number of the outermost open spoiler, or null. */
    val spoiler: Int?,
)

private enum class Tag(
    val code: String,
    val style: DescriptionStyle? = null,
) {
    Bold("b", DescriptionStyle.Bold),
    Italic("i", DescriptionStyle.Italic),
    Underline("u", DescriptionStyle.Underline),
    Strikethrough("s", DescriptionStyle.Strikethrough),
    Quote("quote", DescriptionStyle.Quote),
    Code("code", DescriptionStyle.Code),
    Spoiler("spoiler"),
    Raw("raw"),
    Link("url"),
    ;

    val isBlock: Boolean get() = this == Quote || this == Code
}

/** An open [tag], with what a text gets from it and from the tags around it. The bottom one has no tag. */
private class OpenTag(
    val tag: Tag? = null,
    val styles: Set<DescriptionStyle> = emptySet(),
    val link: String? = null,
    val spoiler: Int? = null,
) {
    fun allows(other: Tag): Boolean =
        when (tag) {
            null, Tag.Quote -> true
            Tag.Bold, Tag.Italic, Tag.Underline, Tag.Strikethrough, Tag.Spoiler -> !other.isBlock
            Tag.Link -> other == Tag.Raw
            Tag.Code, Tag.Raw -> false
        }
}

/** Finds the tags, the ids and the addresses of [raw], from the left to the right. Used once. */
internal class PieceReader(
    private val raw: String,
) {
    private val pieces = mutableListOf<Piece>()

    /** The last one is the top: it decides which tags can open, and only it can close. */
    private val openTags = mutableListOf(OpenTag())
    private val top: OpenTag get() = openTags.last()

    private var block = 0
    private var spoilers = 0

    fun read(): List<Piece> {
        var position = 0
        for (token in TOKEN.findAll(raw)) {
            write(raw.substring(position, token.range.first))
            position = token.range.last + 1
            if (token.value.startsWith("[")) readTag(token.value) else readReference(token)
        }
        write(raw.substring(position))
        return pieces
    }

    private fun write(
        text: String,
        link: String? = top.link,
    ) {
        if (text.isNotEmpty()) pieces += Piece(text, top.styles, link, block, top.spoiler)
    }

    private fun readTag(token: String) {
        val name = token.lowercase()
        val address = LINK_TAG.matchEntire(token)?.groupValues?.get(1)
        val opening = if (address != null) Tag.Link else Tag.entries.find { it != Tag.Link && name == "[${it.code}]" }
        val closing = top.tag?.takeIf { name == "[/${it.code}]" }
        when {
            closing != null -> close(closing)
            opening != null && top.allows(opening) -> open(opening, address)
            else -> write(token)
        }
    }

    private fun open(
        tag: Tag,
        address: String?,
    ) {
        if (tag.isBlock) block++
        val isOutermostSpoiler = tag == Tag.Spoiler && top.spoiler == null
        if (isOutermostSpoiler) spoilers++
        openTags +=
            OpenTag(
                tag = tag,
                styles = if (tag.style == null) top.styles else top.styles + tag.style,
                link = if (address?.startsWith("/") == true) SITE + address else address,
                spoiler = if (isOutermostSpoiler) spoilers else top.spoiler,
            )
    }

    private fun close(tag: Tag) {
        if (tag.isBlock) block++
        openTags.removeAt(openTags.lastIndex)
    }

    /** Reads a bare id or a bare address. */
    private fun readReference(token: MatchResult) {
        val text = token.value
        when {
            !top.allows(Tag.Link) -> write(text)
            text.startsWith("http") -> write(text, link = text)
            standsAlone(token.range) -> write(text, link = "$SITE/$text")
            else -> write(text)
        }
    }

    private fun standsAlone(range: IntRange): Boolean =
        NOT_AFTER_A_WORD.matchesAt(raw, range.first) && NOT_BEFORE_A_WORD.matchesAt(raw, range.last + 1)
}
