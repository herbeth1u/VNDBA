package org.vndba.feature.settings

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

/** The Settings screen. It has a Scaffold and no ViewModel (ARCH-STATE-9); the Scaffold applies the insets (UI-1). */
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { AppTopBar(title = stringResource(R.string.settings_title)) },
    ) { innerPadding ->
        when (uiState) {
            SettingsUiState.Empty -> {
                EmptyState(
                    title = stringResource(R.string.settings_empty_title),
                    message = stringResource(R.string.settings_empty_message),
                    icon = AppIcon.Settings,
                    modifier = Modifier.padding(innerPadding),
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun SettingsScreenPreview() {
    VndbaTheme(dynamicColor = false) { SettingsScreen(uiState = SettingsUiState.Empty) }
}
