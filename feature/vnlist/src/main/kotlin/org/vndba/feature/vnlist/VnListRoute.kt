package org.vndba.feature.vnlist

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * Gets the ViewModel from Koin with the navigation key, collects the state and passes state and callbacks down
 * (ARCH-STATE-9). The ViewModel is created in the body: it is never a parameter of a composable (ARCH-STATE-10).
 */
@Composable
fun VnListRoute(
    key: VnListKey,
    modifier: Modifier = Modifier,
) {
    val viewModel = koinViewModel<VnListViewModel> { parametersOf(key) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    VnListScreen(uiState = uiState, onToggleSort = viewModel::onToggleSort, modifier = modifier)
}
