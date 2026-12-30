package org.vndba.domain.descriptionparser

/** A piece of a description of VNDB. Lot LP adds the formatting. */
sealed interface DescriptionPart {
    /** A text without its formatting tags. */
    data class Text(
        val text: String,
    ) : DescriptionPart

    /** Stands in the place of a passage that is a spoiler. Its text is not given. */
    data object Spoiler : DescriptionPart
}
