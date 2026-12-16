package org.vndba.domain.designsystem.scroller

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.toImmutableList
import org.vndba.domain.designsystem.preview.PreviewSurface

/**
 * The scroller on a list. The thumb fades in after the first layout, so this static render shows the list and the
 * place of the scroller node (see the semantics of the render); [ThumbAndBubblePreview] shows what is drawn.
 */
@PreviewLightDark
@Composable
private fun FastScrollerPreview() {
    PreviewSurface {
        val labels = List(200) { ('A' + it % 26).toString() }.toImmutableList()
        val state = rememberLazyListState(initialFirstVisibleItemIndex = 60)
        Box(modifier = Modifier.fillMaxWidth().height(320.dp)) {
            LazyColumn(state = state) {
                items(labels) { label -> Text(text = "Item $label", modifier = Modifier.padding(16.dp)) }
            }
            FastScroller(state = state, indexLabels = labels, modifier = Modifier.align(Alignment.CenterEnd))
        }
    }
}

/** The bubble, the thumb while it is dragged, and the thumb at rest. */
@PreviewLightDark
@Composable
private fun ThumbAndBubblePreview() {
    PreviewSurface {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(BubbleGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IndexBubble(label = "M")
            Box(modifier = Modifier.size(ThumbTouchSize), contentAlignment = Alignment.CenterEnd) {
                ThumbPill(dragging = true)
            }
            Box(modifier = Modifier.size(ThumbTouchSize), contentAlignment = Alignment.CenterEnd) {
                ThumbPill(dragging = false)
            }
        }
    }
}
