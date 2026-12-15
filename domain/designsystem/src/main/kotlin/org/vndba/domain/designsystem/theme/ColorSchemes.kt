@file:Suppress("MagicNumber") // The ARGB literals of the colour tokens are data, not magic numbers.

package org.vndba.domain.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/*
 * Tokens derived from the seed `#2979FF` (the accent of the 3.x UI) with the Material 3 tonal palette rules
 * (docs/product/ui-principles.md):
 * - hue and chroma of the seed in HCT: hue 268.5, chroma 70.1 (the seed has tone 53.4);
 * - primary palette: seed hue, chroma 70.1 (never below 48); secondary: chroma 16; tertiary: hue + 60, chroma 24;
 *   neutral: chroma 4; neutral variant: chroma 8;
 * - tones as in the Material 3 baseline scheme: light primary 40, container 90; dark primary 80, container 30;
 *   neutral surfaces 98 and 6.
 * The error roles are the published Material baseline values. The values are constants so that the build never
 * depends on a colour library. The contrast of every text pair is checked by ColorSchemesTest.
 */

internal val LightColors: ColorScheme =
    lightColorScheme(
        primary = Color(0xFF0057CF),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFD9E2FF),
        onPrimaryContainer = Color(0xFF001655),
        inversePrimary = Color(0xFFB0C6FF),
        secondary = Color(0xFF575E71),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFDCE2F9),
        onSecondaryContainer = Color(0xFF141B2C),
        tertiary = Color(0xFF725572),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFDD7FA),
        onTertiaryContainer = Color(0xFF2A132C),
        background = Color(0xFFFBF8FD),
        onBackground = Color(0xFF1B1B1F),
        surface = Color(0xFFFBF8FD),
        onSurface = Color(0xFF1B1B1F),
        surfaceVariant = Color(0xFFE1E2EC),
        onSurfaceVariant = Color(0xFF44464F),
        surfaceTint = Color(0xFF0057CF),
        inverseSurface = Color(0xFF303034),
        inverseOnSurface = Color(0xFFF2F0F4),
        error = Color(0xFFBA1A1A),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
        outline = Color(0xFF757780),
        outlineVariant = Color(0xFFC5C6D0),
        scrim = Color(0xFF000000),
        surfaceBright = Color(0xFFFBF8FD),
        surfaceDim = Color(0xFFDBD9DD),
        surfaceContainer = Color(0xFFEFEDF1),
        surfaceContainerHigh = Color(0xFFE9E7EC),
        surfaceContainerHighest = Color(0xFFE3E2E6),
        surfaceContainerLow = Color(0xFFF5F3F7),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        primaryFixed = Color(0xFFD9E2FF),
        primaryFixedDim = Color(0xFFB0C6FF),
        onPrimaryFixed = Color(0xFF001655),
        onPrimaryFixedVariant = Color(0xFF0041A1),
        secondaryFixed = Color(0xFFDCE2F9),
        secondaryFixedDim = Color(0xFFC0C6DC),
        onSecondaryFixed = Color(0xFF141B2C),
        onSecondaryFixedVariant = Color(0xFF404659),
        tertiaryFixed = Color(0xFFFDD7FA),
        tertiaryFixedDim = Color(0xFFE0BBDE),
        onTertiaryFixed = Color(0xFF2A132C),
        onTertiaryFixedVariant = Color(0xFF593D5A),
    )

internal val DarkColors: ColorScheme =
    darkColorScheme(
        primary = Color(0xFFB0C6FF),
        onPrimary = Color(0xFF002B78),
        primaryContainer = Color(0xFF0041A1),
        onPrimaryContainer = Color(0xFFD9E2FF),
        inversePrimary = Color(0xFF0057CF),
        secondary = Color(0xFFC0C6DC),
        onSecondary = Color(0xFF293042),
        secondaryContainer = Color(0xFF404659),
        onSecondaryContainer = Color(0xFFDCE2F9),
        tertiary = Color(0xFFE0BBDE),
        onTertiary = Color(0xFF412742),
        tertiaryContainer = Color(0xFF593D5A),
        onTertiaryContainer = Color(0xFFFDD7FA),
        background = Color(0xFF121316),
        onBackground = Color(0xFFE3E2E6),
        surface = Color(0xFF121316),
        onSurface = Color(0xFFE3E2E6),
        surfaceVariant = Color(0xFF44464F),
        onSurfaceVariant = Color(0xFFC5C6D0),
        surfaceTint = Color(0xFFB0C6FF),
        inverseSurface = Color(0xFFE3E2E6),
        inverseOnSurface = Color(0xFF303034),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        outline = Color(0xFF8F9099),
        outlineVariant = Color(0xFF44464F),
        scrim = Color(0xFF000000),
        surfaceBright = Color(0xFF39393C),
        surfaceDim = Color(0xFF121316),
        surfaceContainer = Color(0xFF1F1F23),
        surfaceContainerHigh = Color(0xFF292A2D),
        surfaceContainerHighest = Color(0xFF343438),
        surfaceContainerLow = Color(0xFF1B1B1F),
        surfaceContainerLowest = Color(0xFF0D0E11),
        primaryFixed = Color(0xFFD9E2FF),
        primaryFixedDim = Color(0xFFB0C6FF),
        onPrimaryFixed = Color(0xFF001655),
        onPrimaryFixedVariant = Color(0xFF0041A1),
        secondaryFixed = Color(0xFFDCE2F9),
        secondaryFixedDim = Color(0xFFC0C6DC),
        onSecondaryFixed = Color(0xFF141B2C),
        onSecondaryFixedVariant = Color(0xFF404659),
        tertiaryFixed = Color(0xFFFDD7FA),
        tertiaryFixedDim = Color(0xFFE0BBDE),
        onTertiaryFixed = Color(0xFF2A132C),
        onTertiaryFixedVariant = Color(0xFF593D5A),
    )
