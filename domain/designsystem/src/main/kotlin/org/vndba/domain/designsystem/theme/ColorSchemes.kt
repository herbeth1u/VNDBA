package org.vndba.domain.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme

/*
 * Tokens derived from the colours of the app icon with the Material 3 tonal palettes, in HCT
 * (docs/product/ui-principles.md):
 * - primary `iris`: the hair and the book, hue 287, chroma 53. Secondary `dusk`: the same hue, chroma 18;
 * - tertiary `lilac`: the bow, hue 311, chroma 50;
 * - light surfaces `cream` and `sand`: the background of the icon, hue 87.5, chroma 6 and 10;
 * - dark surfaces `night` and `ink`: the hue of the primary, chroma 8 and 12. The text of a scheme takes the neutrals
 *   of the other one: navy on cream, cream on navy;
 * - tones as in the Material 3 baseline scheme, except the light primary: tone 30 and not 40, to be near the icon.
 * The error roles are the published Material baseline values. The values are constants so that the build never
 * depends on a colour library. The contrast of every text pair is checked by ColorSchemesTest.
 */

internal val LightColors: ColorScheme =
    lightColorScheme(
        primary = iris700,
        onPrimary = white,
        primaryContainer = iris100,
        onPrimaryContainer = iris900,
        inversePrimary = iris200,
        secondary = dusk600,
        onSecondary = white,
        secondaryContainer = dusk100,
        onSecondaryContainer = dusk900,
        tertiary = lilac600,
        onTertiary = white,
        tertiaryContainer = lilac100,
        onTertiaryContainer = lilac900,
        background = cream20,
        onBackground = night900,
        surface = cream20,
        onSurface = night900,
        surfaceVariant = sand100,
        onSurfaceVariant = ink700,
        surfaceTint = iris700,
        inverseSurface = night800,
        inverseOnSurface = cream50,
        error = red600,
        onError = white,
        errorContainer = red100,
        onErrorContainer = red900,
        outline = ink500,
        outlineVariant = sand200,
        scrim = black,
        surfaceBright = cream20,
        surfaceDim = cream130,
        surfaceContainer = cream60,
        surfaceContainerHigh = cream80,
        surfaceContainerHighest = cream100,
        surfaceContainerLow = cream40,
        surfaceContainerLowest = white,
        primaryFixed = iris100,
        primaryFixedDim = iris200,
        onPrimaryFixed = iris900,
        onPrimaryFixedVariant = iris700,
        secondaryFixed = dusk100,
        secondaryFixedDim = dusk200,
        onSecondaryFixed = dusk900,
        onSecondaryFixedVariant = dusk700,
        tertiaryFixed = lilac100,
        tertiaryFixedDim = lilac200,
        onTertiaryFixed = lilac900,
        onTertiaryFixedVariant = lilac700,
    )

internal val DarkColors: ColorScheme =
    darkColorScheme(
        primary = iris200,
        onPrimary = iris800,
        primaryContainer = iris700,
        onPrimaryContainer = iris100,
        inversePrimary = iris700,
        secondary = dusk200,
        onSecondary = dusk800,
        secondaryContainer = dusk700,
        onSecondaryContainer = dusk100,
        tertiary = lilac200,
        onTertiary = lilac800,
        tertiaryContainer = lilac700,
        onTertiaryContainer = lilac100,
        background = night940,
        onBackground = cream100,
        surface = night940,
        onSurface = cream100,
        surfaceVariant = ink700,
        onSurfaceVariant = sand200,
        surfaceTint = iris200,
        inverseSurface = cream100,
        inverseOnSurface = night800,
        error = red200,
        onError = red800,
        errorContainer = red700,
        onErrorContainer = red100,
        outline = ink400,
        outlineVariant = ink700,
        scrim = black,
        surfaceBright = night760,
        surfaceDim = night940,
        surfaceContainer = night880,
        surfaceContainerHigh = night830,
        surfaceContainerHighest = night780,
        surfaceContainerLow = night900,
        surfaceContainerLowest = night960,
        primaryFixed = iris100,
        primaryFixedDim = iris200,
        onPrimaryFixed = iris900,
        onPrimaryFixedVariant = iris700,
        secondaryFixed = dusk100,
        secondaryFixedDim = dusk200,
        onSecondaryFixed = dusk900,
        onSecondaryFixedVariant = dusk700,
        tertiaryFixed = lilac100,
        tertiaryFixedDim = lilac200,
        onTertiaryFixed = lilac900,
        onTertiaryFixedVariant = lilac700,
    )
