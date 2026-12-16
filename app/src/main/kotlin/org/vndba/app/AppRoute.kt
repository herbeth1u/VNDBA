package org.vndba.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

/**
 * The root of the UI (ADR 0020). It gets the same [AppViewModel] as `MainActivity` (the Activity is the
 * `ViewModelStoreOwner` of both), collects [AppViewModel.uiState] and switches on [AppUiState.screen]. Collecting is
 * what runs the startup reactions. A full-screen state outside the four stacks is a value of [AppScreen]: there is no
 * fifth stack and no navigation key (ARCH-NAV-1).
 */
@Composable
fun AppRoute(modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<AppViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    when (uiState.screen) {
        // The splash still covers the window: nothing is drawn, so no frame is replaced by the first emission.
        AppScreen.Loading -> Unit

        AppScreen.Main -> AppShell(modifier = modifier)
    }
}
