package org.vndba.domain.designsystem.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

class AccentColorsTest {
    @Test
    fun theSchemeGivesTheAccentOnlyWhenItIsDynamic() {
        listOf(LightColors, DarkColors).forEach { scheme ->
            assertEquals(AccentColors(scheme.primary, scheme.onPrimary), accentColors(scheme, isDynamic = true))
            assertEquals(AccentColors(Color(0xFF2979FF), Color.White), accentColors(scheme, isDynamic = false))
        }
    }
}
