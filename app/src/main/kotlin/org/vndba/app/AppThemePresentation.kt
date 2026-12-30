package org.vndba.app

import org.vndba.data.preferences.model.ThemeMode
import org.vndba.data.preferences.model.UserPreferences

internal fun UserPreferences.toAppTheme(): AppTheme = AppTheme(mode = themeMode.toUi(), dynamicColors = dynamicColors)

private fun ThemeMode.toUi(): AppThemeMode =
    when (this) {
        ThemeMode.System -> AppThemeMode.System
        ThemeMode.Light -> AppThemeMode.Light
        ThemeMode.Dark -> AppThemeMode.Dark
    }
