package org.vndba.domain.designsystem.card

import androidx.compose.ui.graphics.compositeOver
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.domain.designsystem.catalog.PLATFORM_CHIP_ALPHA
import org.vndba.domain.designsystem.catalog.PlatformFamily
import org.vndba.domain.designsystem.catalog.color
import org.vndba.domain.designsystem.theme.DarkColors
import org.vndba.domain.designsystem.theme.DarkExtendedColors
import org.vndba.domain.designsystem.theme.LightColors
import org.vndba.domain.designsystem.theme.LightExtendedColors
import org.vndba.domain.designsystem.theme.contrast
import org.vndba.domain.designsystem.vote.TONE_TILE_ALPHA
import org.vndba.domain.designsystem.vote.VoteTone
import org.vndba.domain.designsystem.vote.color

class VnCardColorsTest {
    @Test
    fun everyLabelKeepsItsContrast() {
        listOf(DarkExtendedColors to DarkColors, LightExtendedColors to LightColors).forEach { (colors, scheme) ->
            LabelTone.entries.forEach { tone ->
                val color = tone.color(colors, scheme.onSurfaceVariant)
                val chips =
                    mapOf(
                        "card" to color.copy(alpha = LABEL_CHIP_ALPHA).compositeOver(scheme.surfaceContainerHighest),
                        "selected" to color.copy(alpha = SELECTED_CHIP_ALPHA).compositeOver(scheme.surfaceContainer),
                    )
                chips.forEach { (place, background) ->
                    val value = contrast(color, background)
                    assertTrue("$tone, dark ${colors == DarkExtendedColors}, $place: $value", value >= MIN_LABEL_CONTRAST)
                }
            }
            VoteTone.entries.forEach { tone ->
                val color = tone.color(colors)
                listOf(scheme.surfaceContainerHigh, scheme.surface).forEach { surface ->
                    val value = contrast(color, color.copy(alpha = TONE_TILE_ALPHA).compositeOver(surface))
                    assertTrue("vote $tone, dark ${colors == DarkExtendedColors}: $value", value >= MIN_LABEL_CONTRAST)
                }
            }
            PlatformFamily.entries.forEach { family ->
                val color = family.color(colors)
                val value = contrast(color, color.copy(alpha = PLATFORM_CHIP_ALPHA).compositeOver(scheme.surface))
                assertTrue("$family, dark ${colors == DarkExtendedColors}: $value", value >= MIN_TEXT_CONTRAST)
            }
        }
    }

    private companion object {
        /** The contrast of the colours that the owner validated on the images; lot L16 owns the subject. */
        const val MIN_LABEL_CONTRAST = 3.8f
        const val MIN_TEXT_CONTRAST = 4.5f

        /** The background of a selected chip of the panel "Advanced filters". */
        const val SELECTED_CHIP_ALPHA = 0.24f
    }
}
