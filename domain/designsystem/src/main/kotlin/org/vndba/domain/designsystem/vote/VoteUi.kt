package org.vndba.domain.designsystem.vote

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import org.vndba.domain.designsystem.theme.ExtendedColors
import org.vndba.domain.designsystem.theme.VndbaTheme

/** The part of the colour of a tone that fills a tile, and the part that draws the track of a bar. */
const val TONE_TILE_ALPHA: Float = 0.16f
const val TONE_TRACK_ALPHA: Float = 0.24f

enum class VoteTone { Low, Medium, High }

/** A vote prepared by a ViewModel. [fraction] fills the bar, from 0 to 1. */
@Immutable
data class VoteUi(
    val text: String,
    val tone: VoteTone,
    val fraction: Float,
)

@Composable
@ReadOnlyComposable
fun VoteTone.color(): Color = color(VndbaTheme.colors)

/** A vote has the colours of the labels Dropped, Stalled and Playing. */
internal fun VoteTone.color(colors: ExtendedColors): Color =
    when (this) {
        VoteTone.Low -> colors.labelDropped
        VoteTone.Medium -> colors.labelStalled
        VoteTone.High -> colors.labelPlaying
    }
