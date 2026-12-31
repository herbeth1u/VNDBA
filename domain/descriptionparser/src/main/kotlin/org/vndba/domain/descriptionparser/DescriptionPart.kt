package org.vndba.domain.descriptionparser

/** A style that VNDB gives to a passage of a text. */
enum class DescriptionStyle { Bold, Italic, Underline, Strikethrough, Quote, Code }

/** A piece of a text of VNDB, such as the description of a visual novel. */
sealed interface DescriptionPart {
    /** A text with its [styles]. [link] is a whole address, or null. */
    data class Text(
        val text: String,
        val styles: Set<DescriptionStyle> = emptySet(),
        val link: String? = null,
    ) : DescriptionPart

    /** A passage that is a spoiler. The caller decides when its [texts] are shown. */
    data class Spoiler(
        val texts: List<Text>,
    ) : DescriptionPart
}
