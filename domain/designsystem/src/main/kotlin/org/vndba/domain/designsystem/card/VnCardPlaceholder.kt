package org.vndba.domain.designsystem.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import org.vndba.domain.designsystem.components.CardShell
import org.vndba.domain.designsystem.loading.ShimmerBox
import org.vndba.domain.designsystem.preview.PreviewSurface

private const val TITLE_WIDTH_FRACTION = 0.8f
private const val INFO_WIDTH_FRACTION = 0.5f

/** The place of a [VnCard] while the content loads, with its sizes. It is hidden from accessibility services. */
@Composable
fun VnCardPlaceholder(
    isCompact: Boolean,
    modifier: Modifier = Modifier,
) {
    val sizes = vnCardSizes(isCompact)
    CardShell(modifier = modifier.clearAndSetSemantics { }) {
        Row(modifier = Modifier.fillMaxWidth().heightIn(min = sizes.minHeight).height(IntrinsicSize.Min)) {
            ShimmerBox(modifier = Modifier.width(sizes.coverWidth).fillMaxHeight(), shape = RectangleShape)
            Column(
                modifier = Modifier.weight(1f).padding(sizes.textPadding),
                horizontalAlignment = if (isCompact) Alignment.Start else Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ShimmerBox(Modifier.fillMaxWidth(TITLE_WIDTH_FRACTION).height(if (isCompact) 16.dp else 20.dp))
                ShimmerBox(Modifier.fillMaxWidth(INFO_WIDTH_FRACTION).height(14.dp))
                ShimmerBox(Modifier.size(width = 72.dp, height = 20.dp), RoundedCornerShape(LabelChipCorner))
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun VnCardPlaceholderPreview() {
    PreviewSurface {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            VnCardPlaceholder(isCompact = false)
            VnCardPlaceholder(isCompact = true, modifier = Modifier.width(274.dp))
        }
    }
}
