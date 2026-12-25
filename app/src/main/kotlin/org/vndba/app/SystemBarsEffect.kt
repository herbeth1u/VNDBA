package org.vndba.app

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalConfiguration

/**
 * Keeps the icons of the system bars readable when the theme of the app differs from the one of the system.
 *
 * Both bars are fully transparent (UI-1). `SystemBarStyle.auto` is not used: with it the system draws a translucent
 * background behind the three navigation buttons, even when the two colours are transparent. The configuration is a key
 * because `enableEdgeToEdge` applies the style of its first call again when the configuration changes without a new
 * Activity.
 */
@Composable
internal fun SystemBarsEffect(darkTheme: Boolean) {
    // Null in a preview.
    val activity = LocalActivity.current as? ComponentActivity ?: return
    DisposableEffect(activity, darkTheme, LocalConfiguration.current) {
        val style =
            if (darkTheme) {
                SystemBarStyle.dark(Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            }
        activity.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
        onDispose { }
    }
}
