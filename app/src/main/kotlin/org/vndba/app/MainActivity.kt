package org.vndba.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import org.vndba.domain.designsystem.theme.VndbaTheme

/** The only Activity. Nothing is read before the first frame: the splash has no keep condition yet (lot LA adds it). */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            VndbaTheme { AppShell() }
        }
    }
}
