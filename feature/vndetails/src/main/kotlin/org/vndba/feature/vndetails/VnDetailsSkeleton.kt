package org.vndba.feature.vndetails

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.vndba.domain.designsystem.loading.ShimmerBox

private const val TITLE_WIDTH = 0.7f
private const val OTHER_TITLES_WIDTH = 0.5f
private const val DEVELOPER_WIDTH = 0.4f
private val TileHeight = 66.dp

@Suppress("MagicNumber") // One width per line.
private val DescriptionLineWidths = listOf(1f, 0.95f, 1f, 0.6f)

/** The shape of the Summary tab while it loads (`UI-9`). TalkBack reads one text for the whole of it. */
@Composable
internal fun SummarySkeleton(modifier: Modifier = Modifier) {
    val loading = stringResource(R.string.vndetails_loading)
    Column(
        modifier = modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = loading },
        verticalArrangement = Arrangement.spacedBy(SummaryGap),
    ) {
        ShimmerLine(TITLE_WIDTH, height = 32.dp)
        ShimmerLine(OTHER_TITLES_WIDTH, height = 20.dp)
        ShimmerLine(DEVELOPER_WIDTH, height = 20.dp)
        repeat(2) {
            Row(horizontalArrangement = Arrangement.spacedBy(SummaryGap)) {
                repeat(2) { ShimmerBox(Modifier.weight(1f).height(TileHeight), RoundedCornerShape(12.dp)) }
            }
        }
        ShimmerBox(Modifier.padding(top = SummaryGap).size(width = 96.dp, height = 20.dp))
        DescriptionLineWidths.forEach { ShimmerLine(it, height = 16.dp) }
    }
}

@Composable
private fun ShimmerLine(
    widthFraction: Float,
    height: Dp,
) {
    ShimmerBox(Modifier.fillMaxWidth(widthFraction).height(height))
}
