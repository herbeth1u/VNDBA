package org.vndba.feature.vnlist

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.vndba.domain.designsystem.components.AppTopBar
import org.vndba.domain.designsystem.icons.AppIcon
import org.vndba.domain.designsystem.state.EmptyState
import org.vndba.domain.designsystem.theme.VndbaTheme

/** The My VN list screen. It has a Scaffold and no ViewModel (ARCH-STATE-9); the Scaffold applies the insets (UI-1). */
@Composable
fun VnListScreen(
    uiState: VnListUiState,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { AppTopBar(title = stringResource(R.string.vnlist_title)) },
    ) { innerPadding ->
        when (uiState) {
            VnListUiState.Empty -> {
                EmptyState(
                    title = stringResource(R.string.vnlist_empty_title),
                    message = stringResource(R.string.vnlist_empty_message),
                    icon = AppIcon.MyVnList,
                    modifier = Modifier.padding(innerPadding),
                )
            }
        }
    }
}

/**
 * The detail pane of the list-detail scene while no detail is open. It has no top bar and handles the insets itself
 * (UI-1).
 */
@Composable
fun VnListDetailPlaceholder(modifier: Modifier = Modifier) {
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        EmptyState(
            title = stringResource(R.string.vnlist_detail_placeholder_title),
            modifier = Modifier.padding(innerPadding),
        )
    }
}

@PreviewLightDark
@Composable
private fun VnListScreenPreview() {
    VndbaTheme(dynamicColor = false) { VnListScreen(uiState = VnListUiState.Empty) }
}

@PreviewLightDark
@Composable
private fun VnListDetailPlaceholderPreview() {
    VndbaTheme(dynamicColor = false) { VnListDetailPlaceholder() }
}
