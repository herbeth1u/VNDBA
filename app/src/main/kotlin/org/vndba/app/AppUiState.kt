package org.vndba.app

/** What the whole app shows. */
enum class AppScreen {
    /** The startup snapshot is not read yet: the splash stays and nothing is drawn. */
    Loading,

    /** The first screen, shown while no choice on the crash reports is stored. */
    Welcome,

    /** The four destinations of the shell. */
    Main,
}

enum class AppThemeMode { System, Light, Dark }

/** The two preferences that the root of the UI applies. */
data class AppTheme(
    val mode: AppThemeMode,
    val dynamicColors: Boolean,
)

internal fun isDarkTheme(
    mode: AppThemeMode,
    systemInDarkTheme: Boolean,
): Boolean =
    when (mode) {
        AppThemeMode.System -> systemInDarkTheme
        AppThemeMode.Light -> false
        AppThemeMode.Dark -> true
    }

/** The root state of the app (ADR 0020). A full-screen state outside the four stacks is a value of [AppScreen]. */
data class AppUiState(
    val screen: AppScreen,
    val theme: AppTheme,
)
