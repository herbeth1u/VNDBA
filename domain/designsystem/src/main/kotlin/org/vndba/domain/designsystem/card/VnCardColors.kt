package org.vndba.domain.designsystem.card

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import org.vndba.domain.designsystem.theme.ExtendedColors
import org.vndba.domain.designsystem.theme.LocalExtendedColors

/** The part of the colour of a label that fills its chip on a card. */
internal const val LABEL_CHIP_ALPHA: Float = 0.16f

/** The colour of a label, the same on a card and in a panel. */
@Composable
@ReadOnlyComposable
fun LabelTone.color(): Color = color(LocalExtendedColors.current, neutral = MaterialTheme.colorScheme.onSurfaceVariant)

/** The colour of a label among the tokens [colors], in a scheme whose `onSurfaceVariant` is [neutral]. */
internal fun LabelTone.color(
    colors: ExtendedColors,
    neutral: Color,
): Color =
    when (this) {
        LabelTone.Playing -> colors.labelPlaying
        LabelTone.Finished -> colors.labelFinished
        LabelTone.Stalled -> colors.labelStalled
        LabelTone.Dropped -> colors.labelDropped
        LabelTone.Wishlist -> colors.labelWishlist
        LabelTone.Neutral -> neutral
    }

/** The background of the vote badge. */
internal fun VoteTone.color(colors: ExtendedColors): Color =
    when (this) {
        VoteTone.Low -> colors.voteLow
        VoteTone.Medium -> colors.voteMedium
        VoteTone.High -> colors.voteHigh
    }
