package org.vndba.feature.preferences

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.vndba.core.ui.applinks.areAppLinkSettingsAvailable
import org.vndba.core.ui.applinks.openAppLinkSettings
import org.vndba.domain.designsystem.theme.areDynamicColorsAvailable
import org.vndba.domain.web.openCustomTab

/** Gets the ViewModel from Koin, collects the state and passes it down (ARCH-STATE-9, ARCH-STATE-10). */
@Composable
fun PreferencesRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = koinViewModel<PreferencesViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    PreferencesScreen(
        uiState = uiState,
        dynamicColorsAvailable = areDynamicColorsAvailable(),
        appLinkSettingsAvailable = areAppLinkSettingsAvailable(),
        onRetry = viewModel::onRetry,
        onChange = viewModel::onChange,
        onOpenPrivacyPolicy = { context.openCustomTab(uiState.privacyPolicyUrl) },
        onOpenAppLinkSettings = { context.openAppLinkSettings() },
        onMessageShown = viewModel::onMessageShown,
        onBack = onBack,
        modifier = modifier,
    )
}
