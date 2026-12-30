package org.vndba.domain.designsystem.card

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import org.vndba.core.media.NetworkImage
import org.vndba.core.ui.components.CardShell
import org.vndba.domain.designsystem.message.asString
import org.vndba.domain.designsystem.vote.VoteTile
import org.vndba.domain.designsystem.vote.VoteTileStyle

internal val LabelChipCorner = 6.dp

/** The sizes that depend on the layout. [VnCardPlaceholder] uses them too, so that nothing moves after the loading. */
internal data class VnCardSizes(
    val coverWidth: Dp,
    val minHeight: Dp,
    val textPadding: Dp,
    val lineGap: Dp,
    val chipGap: Dp,
)

private val WideSizes =
    VnCardSizes(
        coverWidth = 88.dp,
        minHeight = 128.dp,
        textPadding = 12.dp,
        lineGap = 6.dp,
        chipGap = 6.dp,
    )

private val CompactSizes =
    VnCardSizes(
        coverWidth = 56.dp,
        minHeight = 84.dp,
        textPadding = 8.dp,
        lineGap = 4.dp,
        chipGap = 4.dp,
    )

internal fun vnCardSizes(isCompact: Boolean): VnCardSizes = if (isCompact) CompactSizes else WideSizes

/**
 * The card of a visual novel: its cover with the vote, its title, its information and its labels. It formats nothing
 * and reads no preference. A compact card, for a narrow list, leaves out the hours of the length and the custom labels.
 * Without [onClick], the card has no action and no ripple.
 */
@Composable
fun VnCard(
    card: VnCardUi,
    isCompact: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val sizes = vnCardSizes(isCompact)
    CardShell(modifier = modifier.semantics(mergeDescendants = true) { }, onClick = onClick) {
        Row(modifier = Modifier.fillMaxWidth().heightIn(min = sizes.minHeight).height(IntrinsicSize.Min)) {
            Box(
                modifier =
                    Modifier
                        .width(sizes.coverWidth)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                // Not `fillMaxSize`: the proportions of the image would then take part in the height of the card.
                NetworkImage(card.coverUrl, card.isCoverBlurred, Modifier.matchParentSize())
                card.vote?.let {
                    val style = if (isCompact) VoteTileStyle.CompactCard else VoteTileStyle.Card
                    VoteTile(it, style, Modifier.align(Alignment.BottomStart))
                }
            }
            VnCardText(card, isCompact, Modifier.weight(1f))
        }
    }
}

@Composable
private fun VnCardText(
    card: VnCardUi,
    isCompact: Boolean,
    modifier: Modifier = Modifier,
) {
    val sizes = vnCardSizes(isCompact)
    val typography = MaterialTheme.typography
    val textAlign = if (isCompact) TextAlign.Start else TextAlign.Center
    val alignment = if (isCompact) Alignment.Start else Alignment.CenterHorizontally
    val info = if (isCompact) card.compactInfo else card.info
    val labels = if (isCompact) card.compactLabels else card.labels
    Column(
        modifier = modifier.padding(sizes.textPadding),
        horizontalAlignment = alignment,
        verticalArrangement = Arrangement.spacedBy(sizes.lineGap),
    ) {
        Text(
            text = card.title,
            textAlign = textAlign,
            overflow = TextOverflow.Ellipsis,
            maxLines = if (isCompact) 1 else 2,
            style = if (isCompact) typography.titleSmall else typography.titleMedium,
        )
        if (info != null) {
            Text(
                text = info.asString(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = textAlign,
                style = typography.bodySmall,
            )
        }
        if (labels.isNotEmpty()) {
            if (!isCompact) HorizontalDivider()
            LabelChips(labels, sizes.chipGap, alignment)
        }
    }
}

@Composable
private fun LabelChips(
    labels: ImmutableList<VnCardLabelUi>,
    gap: Dp,
    alignment: Alignment.Horizontal,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(gap, alignment),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        labels.forEach { label ->
            val color = label.tone.color()
            Text(
                text = label.text.asString(),
                modifier =
                    Modifier
                        .background(color.copy(alpha = LABEL_CHIP_ALPHA), RoundedCornerShape(LabelChipCorner))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                color = color,
                overflow = TextOverflow.Ellipsis,
                maxLines = 1,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}
