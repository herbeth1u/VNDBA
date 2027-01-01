package org.vndba.domain.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The contrast of two opaque colours (WCAG 2). */
internal fun contrast(
    a: Color,
    b: Color,
): Float {
    val (light, dark) = listOf(a.luminance(), b.luminance()).sortedDescending()
    return (light + 0.05f) / (dark + 0.05f)
}

/** The contrast of every text pair of the static schemes (WCAG 2, level AA for normal text: 4.5 to 1). */
class ColorSchemesTest {
    private fun textPairs(scheme: ColorScheme): Map<String, Pair<Color, Color>> =
        mapOf(
            "onPrimary on primary" to (scheme.onPrimary to scheme.primary),
            "onPrimaryContainer on primaryContainer" to (scheme.onPrimaryContainer to scheme.primaryContainer),
            "onSecondary on secondary" to (scheme.onSecondary to scheme.secondary),
            "onSecondaryContainer on secondaryContainer" to (scheme.onSecondaryContainer to scheme.secondaryContainer),
            "onTertiary on tertiary" to (scheme.onTertiary to scheme.tertiary),
            "onTertiaryContainer on tertiaryContainer" to (scheme.onTertiaryContainer to scheme.tertiaryContainer),
            "onError on error" to (scheme.onError to scheme.error),
            "onErrorContainer on errorContainer" to (scheme.onErrorContainer to scheme.errorContainer),
            "onBackground on background" to (scheme.onBackground to scheme.background),
            "onSurface on surface" to (scheme.onSurface to scheme.surface),
            "onSurface on surfaceDim" to (scheme.onSurface to scheme.surfaceDim),
            "onSurface on surfaceBright" to (scheme.onSurface to scheme.surfaceBright),
            "onSurface on surfaceContainerLowest" to (scheme.onSurface to scheme.surfaceContainerLowest),
            "onSurface on surfaceContainerLow" to (scheme.onSurface to scheme.surfaceContainerLow),
            "onSurface on surfaceContainer" to (scheme.onSurface to scheme.surfaceContainer),
            "onSurface on surfaceContainerHigh" to (scheme.onSurface to scheme.surfaceContainerHigh),
            "onSurface on surfaceContainerHighest" to (scheme.onSurface to scheme.surfaceContainerHighest),
            "onSurfaceVariant on surface" to (scheme.onSurfaceVariant to scheme.surface),
            "onSurfaceVariant on surfaceVariant" to (scheme.onSurfaceVariant to scheme.surfaceVariant),
            "onSurfaceVariant on surfaceContainerHighest" to
                (scheme.onSurfaceVariant to scheme.surfaceContainerHighest),
            "inverseOnSurface on inverseSurface" to (scheme.inverseOnSurface to scheme.inverseSurface),
            "primary on surface (links, accents)" to (scheme.primary to scheme.surface),
            "error on surface (error text)" to (scheme.error to scheme.surface),
        )

    private fun assertAllPairsReadable(
        name: String,
        scheme: ColorScheme,
    ) {
        val failures =
            textPairs(scheme).filter { (_, pair) -> contrast(pair.first, pair.second) < MIN_TEXT_CONTRAST }
        assertTrue(
            "$name: pairs under $MIN_TEXT_CONTRAST to 1: " +
                failures.map { (label, pair) -> "$label = ${contrast(pair.first, pair.second)}" },
            failures.isEmpty(),
        )
    }

    @Test
    fun lightSchemeTextPairsAreReadable() = assertAllPairsReadable("light", LightColors)

    @Test
    fun darkSchemeTextPairsAreReadable() = assertAllPairsReadable("dark", DarkColors)

    @Test
    fun theAccuracyColoursAreReadable() {
        val themes = listOf(LightColors to LightExtendedColors, DarkColors to DarkExtendedColors)
        for ((scheme, colors) in themes) {
            val tokens =
                with(colors) { listOf(accuracyHighest, accuracyHigh, accuracyMedium, accuracyLow, accuracyLowest) }
            tokens.forEachIndexed { index, color ->
                val value = contrast(color, scheme.surface)
                assertTrue("accuracy token $index on ${scheme.surface}: $value", value >= MIN_TEXT_CONTRAST)
            }
        }
    }

    @Test
    fun contrastFunctionKnowsTheExtremes() {
        assertEquals(21f, contrast(Color.Black, Color.White), 0.01f)
        assertEquals(1f, contrast(Color.White, Color.White), 0.001f)
    }

    /** A faulty sample: mid grey on white is under the threshold, so the check is able to fail. */
    @Test
    fun aLowContrastPairIsDetected() {
        val faulty = LightColors.copy(onSurface = Color(0xFF9E9E9E))
        val failures = textPairs(faulty).filter { (_, pair) -> contrast(pair.first, pair.second) < MIN_TEXT_CONTRAST }
        assertTrue(failures.isNotEmpty())
    }

    private companion object {
        const val MIN_TEXT_CONTRAST = 4.5f
    }
}
