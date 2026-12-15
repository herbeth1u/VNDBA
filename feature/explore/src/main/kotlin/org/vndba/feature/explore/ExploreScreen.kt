package org.vndba.feature.explore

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

/** The Explore screen. It has a Scaffold and no ViewModel (ARCH-STATE-9); the Scaffold applies the insets (UI-1). */
@Composable
fun ExploreScreen(
    uiState: ExploreUiState,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { AppTopBar(title = stringResource(R.string.explore_title)) },
    ) { innerPadding ->
        when (uiState) {
            ExploreUiState.Empty -> {
                EmptyState(
                    title = stringResource(R.string.explore_empty_title),
                    message = stringResource(R.string.explore_empty_message),
                    icon = AppIcon.Explore,
                    modifier = Modifier.padding(innerPadding),
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun ExploreScreenPreview() {
    VndbaTheme(dynamicColor = false) { ExploreScreen(uiState = ExploreUiState.Empty) }
}
