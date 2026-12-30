package org.vndba.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.data.preferences.model.ThemeMode
import org.vndba.data.preferences.model.UserPreferences

class AppThemeTest {
    @Test
    fun theThemeOfTheAppFollowsTheChoice() {
        assertTrue(isDarkTheme(AppThemeMode.System, systemInDarkTheme = true))
        assertFalse(isDarkTheme(AppThemeMode.System, systemInDarkTheme = false))
        for (systemInDarkTheme in listOf(true, false)) {
            assertFalse(isDarkTheme(AppThemeMode.Light, systemInDarkTheme))
            assertTrue(isDarkTheme(AppThemeMode.Dark, systemInDarkTheme))
        }

        val modes =
            mapOf(
                ThemeMode.System to AppThemeMode.System,
                ThemeMode.Light to AppThemeMode.Light,
                ThemeMode.Dark to AppThemeMode.Dark,
            )
        assertEquals(ThemeMode.entries.toSet(), modes.keys)
        for ((mode, expected) in modes) {
            for (dynamicColors in listOf(true, false)) {
                val preferences = UserPreferences.Default.copy(themeMode = mode, dynamicColors = dynamicColors)
                assertEquals(AppTheme(expected, dynamicColors), preferences.toAppTheme())
            }
        }
    }
}
