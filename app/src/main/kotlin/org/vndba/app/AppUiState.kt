package org.vndba.app

import org.vndba.data.preferences.model.ThemeMode
import org.vndba.data.preferences.model.UserPreferences

/** What the whole app shows. */
enum class AppScreen {
    /** The startup snapshot is not read yet: the splash stays and nothing is drawn. */
    Loading,

    /** The first screen, shown while no choice on the crash reports is stored. */
    Welcome,

    /** The four destinations of the shell. */
    Main,
}

/** The two preferences that the root of the UI applies. */
data class AppTheme(
    val mode: ThemeMode,
    val dynamicColors: Boolean,
)

internal fun UserPreferences.toAppTheme(): AppTheme = AppTheme(mode = themeMode, dynamicColors = dynamicColors)

internal fun isDarkTheme(
    mode: ThemeMode,
    systemInDarkTheme: Boolean,
): Boolean =
    when (mode) {
        ThemeMode.System -> systemInDarkTheme
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }

/** The root state of the app (ADR 0020). A full-screen state outside the four stacks is a value of [AppScreen]. */
data class AppUiState(
    val screen: AppScreen,
    val theme: AppTheme,
)
