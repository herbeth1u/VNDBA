package org.vndba.domain.designsystem.text

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import org.vndba.domain.designsystem.preview.PreviewSurface

private val StyledText =
    FormattedTextUi(
        persistentListOf(
            TextPassageUi(
                persistentListOf(
                    TextRunUi("Bold", persistentSetOf(TextStyleUi.Bold)),
                    TextRunUi(", "),
                    TextRunUi("italic", persistentSetOf(TextStyleUi.Italic)),
                    TextRunUi(", "),
                    TextRunUi("underlined", persistentSetOf(TextStyleUi.Underline)),
                    TextRunUi(", "),
                    TextRunUi("struck", persistentSetOf(TextStyleUi.Strikethrough)),
                    TextRunUi(". See "),
                    TextRunUi("v17", link = "https://vndb.org/v17"),
                    TextRunUi(" for more.\n"),
                    TextRunUi("A quote starts on its own line.", persistentSetOf(TextStyleUi.Quote)),
                    TextRunUi("\nText after the quote.\n"),
                    TextRunUi("code  keeps [b]its[/b] tags", persistentSetOf(TextStyleUi.Code)),
                    TextRunUi("\nThe end."),
                ),
            ),
        ),
    )

private val TextWithASpoiler =
    FormattedTextUi(
        persistentListOf(
            TextPassageUi(
                persistentListOf(
                    TextRunUi("He visits the park with two friends, and he never lets go of his camera. "),
                ),
            ),
            TextPassageUi(
                persistentListOf(
                    TextRunUi("Hokuto is the twin brother of "),
                    TextRunUi("Sara Matsunaga", link = "https://vndb.org/c200"),
                    TextRunUi(", and he takes the place of the child."),
                ),
                isSpoiler = true,
            ),
            TextPassageUi(
                persistentListOf(TextRunUi(" The three of them come back every summer, until the park closes.")),
            ),
        ),
    )

@Composable
private fun PreviewFrame(text: FormattedTextUi) {
    PreviewSurface {
        FormattedText(text, areSpoilersShown = true, onOpenLink = {}, modifier = Modifier.padding(16.dp))
    }
}

@PreviewLightDark
@Composable
private fun FormattedTextStyles() = PreviewFrame(StyledText)

@PreviewLightDark
@Composable
private fun FormattedTextSpoilers() = PreviewFrame(TextWithASpoiler)
