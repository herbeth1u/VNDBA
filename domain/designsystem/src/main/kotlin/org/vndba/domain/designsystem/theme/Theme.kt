package org.vndba.domain.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext

/** Dynamic colours need Android 12 (API 31). Below it, the scheme derived from the seed is used. */
private const val DYNAMIC_COLOR_MIN_SDK = Build.VERSION_CODES.S

/**
 * The scheme of the app: dark, light, or dynamic (decided by the owner on 2026-12-15).
 *
 * By default the theme follows the system light or dark setting and uses dynamic colours on API 31 and above. When
 * dynamic colours are off or unavailable, the scheme is derived from the seed `#2979FF`. `AppRoute` of `:app` feeds
 * both parameters from the preferences. Nothing here reads a preference, so startup is never blocked (`PROD-7`).
 */
@Composable
fun VndbaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalExtendedColors provides if (darkTheme) DarkExtendedColors else LightExtendedColors) {
        MaterialTheme(
            colorScheme = colorSchemeFor(darkTheme, dynamicColor),
            content = content,
        )
    }
}

/** False below Android 12 (API 31), where [VndbaTheme] ignores `dynamicColor`. */
fun areDynamicColorsAvailable(): Boolean = Build.VERSION.SDK_INT >= DYNAMIC_COLOR_MIN_SDK

@Composable
private fun colorSchemeFor(
    darkTheme: Boolean,
    dynamicColor: Boolean,
): ColorScheme {
    val useDynamic = dynamicColor && areDynamicColorsAvailable()
    return when {
        useDynamic -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> {
            DarkColors
        }

        else -> {
            LightColors
        }
    }
}
