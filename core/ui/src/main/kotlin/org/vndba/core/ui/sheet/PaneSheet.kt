package org.vndba.core.ui.sheet

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.vndba.core.ui.preview.PreviewSurface

private const val SCRIM_ALPHA = 0.32f

/**
 * A sheet at the bottom of the pane that holds it, and not of the window. It is drawn in the tree of its caller, so the
 * caller puts it last in a `Box` that fills the pane. A tap on the scrim, a swipe down and Back call [onDismiss].
 * [topInset] stays free above the sheet, and [bottomInset] is added under the content.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaneSheet(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    topInset: Dp,
    bottomInset: Dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val state = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
    LaunchedEffect(isOpen) { if (isOpen) state.show() else state.hide() }
    if (!isOpen && !state.isVisible) return
    val alpha by animateFloatAsState(
        targetValue = if (isOpen && state.targetValue != SheetValue.Hidden) SCRIM_ALPHA else 0f,
        label = "paneSheetScrim",
    )
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { this.alpha = alpha }
                .background(MaterialTheme.colorScheme.scrim)
                .pointerInput(onDismiss) { detectTapGestures { onDismiss() } },
        )
        BottomSheet(
            modifier = Modifier.align(Alignment.TopCenter).padding(top = topInset),
            state = state,
            onDismissRequest = onDismiss,
            contentWindowInsets = { WindowInsets(0) },
        ) {
            Column(
                modifier =
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, bottom = 24.dp + bottomInset),
                content = content,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun PaneSheetPreview() {
    PreviewSurface {
        Box(Modifier.fillMaxSize()) {
            Text(text = "The content of the pane", modifier = Modifier.padding(16.dp))
            PaneSheet(isOpen = true, onDismiss = {}, topInset = 24.dp, bottomInset = 24.dp) {
                Text(text = "A sheet", style = MaterialTheme.typography.titleLarge)
                repeat(6) { Text(text = "Row ${it + 1}", modifier = Modifier.padding(top = 12.dp)) }
            }
        }
    }
}
