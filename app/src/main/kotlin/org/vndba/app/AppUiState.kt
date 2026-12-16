package org.vndba.app

/**
 * What the whole app shows. T2 adds `Welcome` (the full-screen first-run consent); L6 adds the theme to [AppUiState].
 */
enum class AppScreen {
    /** The startup snapshot is not read yet: the splash stays and nothing is drawn. */
    Loading,

    /** The four destinations of the shell. */
    Main,
}

/** The root state of the app (ADR 0020). A full-screen state outside the four stacks is a value of [AppScreen]. */
data class AppUiState(
    val screen: AppScreen,
)
