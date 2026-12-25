package org.vndba.feature.preferences

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.vndba.domain.designsystem.theme.areDynamicColorsAvailable

/** Gets the ViewModel from Koin, collects the state and passes it down (ARCH-STATE-9, ARCH-STATE-10). */
@Composable
fun PreferencesRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = koinViewModel<PreferencesViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    PreferencesScreen(
        uiState = uiState,
        dynamicColorsAvailable = areDynamicColorsAvailable(),
        onChange = viewModel::onChange,
        onMessageShown = viewModel::onMessageShown,
        onBack = onBack,
        modifier = modifier,
    )
}
