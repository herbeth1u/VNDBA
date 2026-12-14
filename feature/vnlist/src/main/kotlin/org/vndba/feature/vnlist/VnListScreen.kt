package org.vndba.feature.vnlist

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.collections.immutable.persistentListOf
import org.vndba.domain.designsystem.SkeletonText

/** Not a real screen: it gives the architecture tests and the stability task something to target. */
@Composable
fun VnListScreen(
    uiState: VnListUiState,
    onToggleSort: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // The Scaffold applies the system bar insets to its content padding.
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            SkeletonText(text = uiState.heading)
            TextButton(onClick = onToggleSort) { SkeletonText(text = "Sort") }
            uiState.titles.forEach { title -> SkeletonText(text = title) }
        }
    }
}

@Preview
@Composable
private fun VnListScreenPreview() {
    VnListScreen(
        uiState = VnListUiState(heading = "My VN list", titles = persistentListOf("Alpha", "Beta")),
        onToggleSort = {},
    )
}
