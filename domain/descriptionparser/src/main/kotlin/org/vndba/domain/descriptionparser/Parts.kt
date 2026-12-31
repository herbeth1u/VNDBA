package org.vndba.domain.descriptionparser

import org.vndba.domain.descriptionparser.DescriptionPart.Spoiler
import org.vndba.domain.descriptionparser.DescriptionPart.Text

/** The longest run of line breaks outside code. */
private const val MAX_BREAKS = 2

/** Joins the [pieces] in texts and spoilers, puts each block on its own line and reduces the blank space. */
internal fun partsOf(pieces: List<Piece>): List<DescriptionPart> {
    val filledSpoilers = pieces.filter { it.text.isNotBlank() }.mapNotNullTo(mutableSetOf()) { it.spoiler }
    val groups = mutableListOf(Group(spoiler = null))
    var block = 0
    for (piece in pieces.filter { it.spoiler == null || it.spoiler in filledSpoilers }) {
        val isNewBlock = piece.block != block
        block = piece.block
        if (isNewBlock) groups.startLine()
        if (groups.last().spoiler != piece.spoiler) groups += Group(piece.spoiler)
        val text = if (isNewBlock) piece.text.removePrefix("\n") else piece.text
        groups.last().write(text, piece.styles, piece.link)
    }
    return groups.flatMapIndexed { index, group ->
        val isSpoiler = group.spoiler != null
        var texts = group.texts()
        if (isSpoiler || index == 0) texts = texts.trimStart()
        if (isSpoiler || index == groups.lastIndex) texts = texts.trimEnd()
        if (isSpoiler) listOf(Spoiler(texts)) else texts
    }
}

private fun MutableList<Group>.startLine() {
    if (last().spoiler != null) {
        this += Group(spoiler = null)
        last().write("\n")
    } else if (!last().isAtLineStart) {
        last().write("\n")
    }
}

private fun List<Text>.trimStart(): List<Text> {
    val visible = dropWhile { it.text.isBlank() }
    val first = visible.firstOrNull() ?: return emptyList()
    return listOf(first.copy(text = first.text.trimStart())) + visible.drop(1)
}

private fun List<Text>.trimEnd(): List<Text> {
    val visible = dropLastWhile { it.text.isBlank() }
    val last = visible.lastOrNull() ?: return emptyList()
    return visible.dropLast(1) + last.copy(text = last.text.trimEnd())
}

/** The texts between two spoilers, or those of the spoiler of number [spoiler]. */
private class Group(
    val spoiler: Int?,
) {
    private class Run(
        val styles: Set<DescriptionStyle>,
        val link: String?,
    ) {
        val text = StringBuilder()
    }

    private val runs = mutableListOf<Run>()
    private var last: Char? = null
    private var breaks = 0

    /** True at the start of the group and after a line break. */
    val isAtLineStart: Boolean get() = last == null || last == '\n'

    fun texts(): List<Text> = runs.map { Text(it.text.toString(), it.styles, it.link) }

    fun write(
        text: String,
        styles: Set<DescriptionStyle> = emptySet(),
        link: String? = null,
    ) {
        val isCode = DescriptionStyle.Code in styles
        for (char in text) {
            if (isCode || !isTooMany(char)) {
                breaks = if (char == '\n') breaks + 1 else 0
                last = char
                runFor(styles, link).text.append(char)
            }
        }
    }

    private fun isTooMany(char: Char): Boolean =
        when (char) {
            ' ' -> last == ' '
            '\n' -> breaks >= MAX_BREAKS
            else -> false
        }

    private fun runFor(
        styles: Set<DescriptionStyle>,
        link: String?,
    ): Run =
        runs.lastOrNull()?.takeIf { it.styles == styles && it.link == link }
            ?: Run(styles, link).also { runs += it }
}
