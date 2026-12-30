package org.vndba.domain.designsystem.vote

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import org.vndba.domain.designsystem.theme.ExtendedColors
import org.vndba.domain.designsystem.theme.LocalExtendedColors

/** A raw vote of VNDB is ten times what the app shows. */
private const val RAW_PER_POINT = 10
private const val HIGHEST_RAW_VOTE = 100f

/** Lower bounds, in raw votes, of the medium and of the high tone. */
private const val VOTE_MEDIUM_FROM = 40
private const val VOTE_HIGH_FROM = 70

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

/** [raw] is a vote of VNDB, from 10 to 100. */
fun voteUi(raw: Int): VoteUi = VoteUi(text = voteText(raw), tone = voteTone(raw), fraction = raw / HIGHEST_RAW_VOTE)

/** 100 gives "10" and 87 gives "8.7". */
fun voteText(raw: Int): String {
    val decimal = raw % RAW_PER_POINT
    return if (decimal == 0) "${raw / RAW_PER_POINT}" else "${raw / RAW_PER_POINT}.$decimal"
}

/** Low below 40, Medium from 40 to 69, High from 70. */
fun voteTone(raw: Int): VoteTone =
    when {
        raw < VOTE_MEDIUM_FROM -> VoteTone.Low
        raw < VOTE_HIGH_FROM -> VoteTone.Medium
        else -> VoteTone.High
    }

@Composable
@ReadOnlyComposable
fun VoteTone.color(): Color = color(LocalExtendedColors.current)

/** A vote has the colours of the labels Dropped, Stalled and Playing. */
internal fun VoteTone.color(colors: ExtendedColors): Color =
    when (this) {
        VoteTone.Low -> colors.labelDropped
        VoteTone.Medium -> colors.labelStalled
        VoteTone.High -> colors.labelPlaying
    }
