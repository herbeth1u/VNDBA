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
import org.vndba.domain.designsystem.loading.LoadingBar
import org.vndba.domain.designsystem.state.EmptyState
import org.vndba.domain.designsystem.state.ErrorState
import org.vndba.domain.designsystem.state.StateAction
import org.vndba.domain.designsystem.theme.VndbaTheme

/** The My VN list screen. It has a Scaffold and no ViewModel (ARCH-STATE-9); the Scaffold applies the insets (UI-1). */
@Composable
fun VnListScreen(
    uiState: VnListUiState,
    onOpenLogin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { AppTopBar(title = stringResource(R.string.vnlist_title)) },
    ) { innerPadding ->
        when (uiState) {
            VnListUiState.Loading -> {
                LoadingBar(modifier = Modifier.padding(innerPadding))
            }

            VnListUiState.NotConnected -> {
                EmptyState(
                    title = stringResource(R.string.vnlist_not_connected_title),
                    message = stringResource(R.string.vnlist_not_connected_message),
                    icon = AppIcon.MyVnList,
                    action = StateAction(stringResource(R.string.vnlist_log_in), onOpenLogin),
                    modifier = Modifier.padding(innerPadding),
                )
            }

            VnListUiState.TokenRejected -> {
                ErrorState(
                    title = stringResource(R.string.vnlist_rejected_title),
                    message = stringResource(R.string.vnlist_rejected_message),
                    action = StateAction(stringResource(R.string.vnlist_log_in_again), onOpenLogin),
                    modifier = Modifier.padding(innerPadding),
                )
            }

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
private fun VnListScreenLoading() = PreviewOf(VnListUiState.Loading)

@PreviewLightDark
@Composable
private fun VnListScreenNotConnected() = PreviewOf(VnListUiState.NotConnected)

@PreviewLightDark
@Composable
private fun VnListScreenTokenRejected() = PreviewOf(VnListUiState.TokenRejected)

@PreviewLightDark
@Composable
private fun VnListScreenEmpty() = PreviewOf(VnListUiState.Empty)

@Composable
private fun PreviewOf(uiState: VnListUiState) {
    VndbaTheme(dynamicColor = false) { VnListScreen(uiState = uiState, onOpenLogin = {}) }
}

@PreviewLightDark
@Composable
private fun VnListDetailPlaceholderPreview() {
    VndbaTheme(dynamicColor = false) { VnListDetailPlaceholder() }
}
