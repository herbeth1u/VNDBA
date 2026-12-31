package org.vndba.domain.designsystem.text

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentSetOf

/**
 * A text with styles, links and spoilers, that [FormattedText] draws. Without `@Immutable`, it is not `stable` in the
 * module that fills it (`ARCH-STATE-12`).
 */
@Immutable
data class FormattedTextUi(
    val passages: ImmutableList<TextPassageUi>,
)

/** A part of the text that is shown or hidden as a whole. Only a spoiler can be hidden. */
data class TextPassageUi(
    val runs: ImmutableList<TextRunUi>,
    val isSpoiler: Boolean = false,
)

/** A text that has the same [styles] and the same [link] from its start to its end. [link] is a whole address. */
data class TextRunUi(
    val text: String,
    val styles: ImmutableSet<TextStyleUi> = persistentSetOf(),
    val link: String? = null,
)

/** The looks that a [TextRunUi] can combine. */
enum class TextStyleUi { Bold, Italic, Underline, Strikethrough, Quote, Code }
