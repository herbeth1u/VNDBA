package org.vndba.domain.designsystem.vote

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.vndba.domain.designsystem.preview.PreviewSurface

private const val TILE_MAX_FONT_SCALE = 1.6f
private const val BAR_WIDTH_FRACTION = 0.8f
private val BarCorner = 2.dp
private val TileCorner = 12.dp
private val CoverCornerShape = RoundedCornerShape(bottomStart = TileCorner, topEnd = TileCorner)

enum class VoteTileStyle { PanelHeader, Card, CompactCard }

/** The sizes of a [VoteTileStyle]. [width] is for the font scale 1. */
private data class TileSizes(
    val width: Dp,
    val horizontalPadding: Dp,
    val verticalPadding: Dp,
    val gap: Dp,
    val barHeight: Dp,
    val shape: Shape,
)

private val PanelHeaderSizes =
    TileSizes(60.dp, 8.dp, 6.dp, gap = 4.dp, barHeight = 4.dp, RoundedCornerShape(TileCorner))
private val CardSizes = TileSizes(48.dp, 4.dp, 4.dp, gap = 2.dp, barHeight = 3.dp, CoverCornerShape)
private val CompactCardSizes = CardSizes.copy(width = 40.dp)

private fun VoteTileStyle.sizes(): TileSizes =
    when (this) {
        VoteTileStyle.PanelHeader -> PanelHeaderSizes
        VoteTileStyle.Card -> CardSizes
        VoteTileStyle.CompactCard -> CompactCardSizes
    }

@Composable
private fun VoteTileStyle.textStyle(): TextStyle =
    when (this) {
        VoteTileStyle.PanelHeader -> MaterialTheme.typography.titleMedium
        VoteTileStyle.Card -> MaterialTheme.typography.titleSmall
        VoteTileStyle.CompactCard -> MaterialTheme.typography.labelMedium
    }

/** The value over its bar. Without a content description: the value is a text. */
@Composable
fun VoteTile(
    vote: VoteUi,
    style: VoteTileStyle,
    modifier: Modifier = Modifier,
) {
    val sizes = style.sizes()
    val color = vote.tone.color()
    val background = color.copy(alpha = TONE_TILE_ALPHA).compositeOver(MaterialTheme.colorScheme.surfaceContainerHigh)
    Column(
        modifier =
            modifier
                .width(sizes.width * LocalDensity.current.fontScale.coerceIn(1f, TILE_MAX_FONT_SCALE))
                .background(background, sizes.shape)
                .padding(horizontal = sizes.horizontalPadding, vertical = sizes.verticalPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(sizes.gap),
    ) {
        Text(text = vote.text, color = color, maxLines = 1, style = style.textStyle())
        LevelBar(fraction = vote.fraction, color = color, height = sizes.barHeight)
    }
}

/** A bar of 80 % of the width. It has no semantics: a text beside it gives the value. */
@Composable
fun LevelBar(
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 4.dp,
) {
    Spacer(
        modifier =
            modifier.fillMaxWidth().height(height).drawBehind {
                val track = Size(size.width * BAR_WIDTH_FRACTION, size.height)
                val start = Offset((size.width - track.width) / 2f, 0f)
                val corner = CornerRadius(BarCorner.toPx())
                drawRoundRect(color.copy(alpha = TONE_TRACK_ALPHA), start, track, corner)
                if (fraction > 0f) {
                    // At least a square, so that the smallest value is seen.
                    val width = (track.width * fraction.coerceAtMost(1f)).coerceAtLeast(track.height)
                    drawRoundRect(color, start, track.copy(width = width), corner)
                }
            },
    )
}

private val PreviewVotes =
    listOf(
        VoteUi(text = "1", tone = VoteTone.Low, fraction = 0.1f),
        VoteUi(text = "5.5", tone = VoteTone.Medium, fraction = 0.55f),
        VoteUi(text = "10", tone = VoteTone.High, fraction = 1f),
    )

@PreviewLightDark
@Composable
private fun VoteTilePreview() {
    PreviewSurface {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            VoteTileStyle.entries.forEach { style ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PreviewVotes.forEach { VoteTile(it, style) }
                }
            }
        }
    }
}
