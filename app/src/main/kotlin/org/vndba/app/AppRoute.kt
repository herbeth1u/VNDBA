package org.vndba.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.vndba.domain.designsystem.theme.VndbaTheme
import org.vndba.feature.welcome.WelcomeRoute

/**
 * The root of the UI (ADR 0020). It gets the same [AppViewModel] as `MainActivity` (the Activity is the
 * `ViewModelStoreOwner` of both), collects [AppViewModel.uiState] and switches on [AppUiState.screen]. Collecting is
 * what runs the startup reactions. A full-screen state outside the four stacks is a value of [AppScreen]: there is no
 * fifth stack and no navigation key (ARCH-NAV-1). It also applies the theme of the state to the content and to the
 * system bars, and it is the only place that does.
 */
@Composable
fun AppRoute(modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<AppViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val darkTheme = isDarkTheme(uiState.theme.mode, isSystemInDarkTheme())
    SystemBarsEffect(darkTheme)
    VndbaTheme(darkTheme = darkTheme, dynamicColor = uiState.theme.dynamicColors) {
        when (uiState.screen) {
            // The splash still covers the window: nothing is drawn, so no frame is replaced by the first emission.
            AppScreen.Loading -> {
                Unit
            }

            AppScreen.Welcome -> {
                WelcomeRoute(
                    iconBackground = R.drawable.ic_launcher_background,
                    iconForeground = R.drawable.ic_launcher_foreground,
                    modifier = modifier,
                )
            }

            AppScreen.Main -> {
                AppShell(modifier = modifier)
            }
        }
    }
}
