package org.vndba.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.vndba.domain.designsystem.theme.VndbaTheme

/**
 * The only Activity. It holds no logic besides the keep condition of the splash, and it never collects (ADR 0020).
 */
class MainActivity : ComponentActivity() {
    // ARCH-STATE-10, the one exception: the splash API reads its condition in `onCreate`, outside any composable.
    private val viewModel: AppViewModel by viewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setKeepOnScreenCondition { viewModel.uiState.value.screen == AppScreen.Loading }
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            VndbaTheme { AppRoute() }
        }
    }
}
