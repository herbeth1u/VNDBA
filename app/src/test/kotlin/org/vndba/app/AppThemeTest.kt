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
        assertTrue(isDarkTheme(ThemeMode.System, systemInDarkTheme = true))
        assertFalse(isDarkTheme(ThemeMode.System, systemInDarkTheme = false))
        for (systemInDarkTheme in listOf(true, false)) {
            assertFalse(isDarkTheme(ThemeMode.Light, systemInDarkTheme))
            assertTrue(isDarkTheme(ThemeMode.Dark, systemInDarkTheme))
        }

        for (mode in ThemeMode.entries) {
            for (dynamicColors in listOf(true, false)) {
                val preferences = UserPreferences.Default.copy(themeMode = mode, dynamicColors = dynamicColors)
                assertEquals(AppTheme(mode, dynamicColors), preferences.toAppTheme())
            }
        }
    }
}
