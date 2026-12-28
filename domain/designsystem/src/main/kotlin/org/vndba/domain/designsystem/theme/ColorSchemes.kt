package org.vndba.domain.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme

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
        primary = blue600,
        onPrimary = white,
        primaryContainer = blue100,
        onPrimaryContainer = blue900,
        inversePrimary = blue200,
        secondary = slate600,
        onSecondary = white,
        secondaryContainer = slate100,
        onSecondaryContainer = slate900,
        tertiary = mauve600,
        onTertiary = white,
        tertiaryContainer = mauve100,
        onTertiaryContainer = mauve900,
        background = grey20,
        onBackground = grey900,
        surface = grey20,
        onSurface = grey900,
        surfaceVariant = blueGrey100,
        onSurfaceVariant = blueGrey700,
        surfaceTint = blue600,
        inverseSurface = grey800,
        inverseOnSurface = grey50,
        error = red600,
        onError = white,
        errorContainer = red100,
        onErrorContainer = red900,
        outline = blueGrey500,
        outlineVariant = blueGrey200,
        scrim = black,
        surfaceBright = grey20,
        surfaceDim = grey130,
        surfaceContainer = grey60,
        surfaceContainerHigh = grey80,
        surfaceContainerHighest = grey100,
        surfaceContainerLow = grey40,
        surfaceContainerLowest = white,
        primaryFixed = blue100,
        primaryFixedDim = blue200,
        onPrimaryFixed = blue900,
        onPrimaryFixedVariant = blue700,
        secondaryFixed = slate100,
        secondaryFixedDim = slate200,
        onSecondaryFixed = slate900,
        onSecondaryFixedVariant = slate700,
        tertiaryFixed = mauve100,
        tertiaryFixedDim = mauve200,
        onTertiaryFixed = mauve900,
        onTertiaryFixedVariant = mauve700,
    )

internal val DarkColors: ColorScheme =
    darkColorScheme(
        primary = blue200,
        onPrimary = blue800,
        primaryContainer = blue700,
        onPrimaryContainer = blue100,
        inversePrimary = blue600,
        secondary = slate200,
        onSecondary = slate800,
        secondaryContainer = slate700,
        onSecondaryContainer = slate100,
        tertiary = mauve200,
        onTertiary = mauve800,
        tertiaryContainer = mauve700,
        onTertiaryContainer = mauve100,
        background = grey940,
        onBackground = grey100,
        surface = grey940,
        onSurface = grey100,
        surfaceVariant = blueGrey700,
        onSurfaceVariant = blueGrey200,
        surfaceTint = blue200,
        inverseSurface = grey100,
        inverseOnSurface = grey800,
        error = red200,
        onError = red800,
        errorContainer = red700,
        onErrorContainer = red100,
        outline = blueGrey400,
        outlineVariant = blueGrey700,
        scrim = black,
        surfaceBright = grey760,
        surfaceDim = grey940,
        surfaceContainer = grey880,
        surfaceContainerHigh = grey830,
        surfaceContainerHighest = grey780,
        surfaceContainerLow = grey900,
        surfaceContainerLowest = grey960,
        primaryFixed = blue100,
        primaryFixedDim = blue200,
        onPrimaryFixed = blue900,
        onPrimaryFixedVariant = blue700,
        secondaryFixed = slate100,
        secondaryFixedDim = slate200,
        onSecondaryFixed = slate900,
        onSecondaryFixedVariant = slate700,
        tertiaryFixed = mauve100,
        tertiaryFixedDim = mauve200,
        onTertiaryFixed = mauve900,
        onTertiaryFixedVariant = mauve700,
    )
