package org.vndba.domain.designsystem.theme

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * The colour tokens that the scheme of Material 3 does not have (`UI-12`). They do not follow the dynamic colours:
 * the colour of a label has a meaning. A vote has the colours of the labels Dropped, Stalled and Playing.
 * A composable reads them with `VndbaTheme.colors`.
 */
data class ExtendedColors(
    val labelPlaying: Color,
    val labelFinished: Color,
    val labelStalled: Color,
    val labelDropped: Color,
    val labelWishlist: Color,
    val platformWindows: Color,
    val platformApple: Color,
    val platformAndroid: Color,
    val platformSony: Color,
    val platformNintendo: Color,
    val platformMicrosoft: Color,
    val platformOther: Color,
    /** How well a tag describes a visual novel, from the best rating to the worst. */
    val accuracyHighest: Color,
    val accuracyHigh: Color,
    val accuracyMedium: Color,
    val accuracyLow: Color,
    val accuracyLowest: Color,
    /** The full-screen gallery has the same colours in both themes. */
    val galleryBackground: Color,
    val onGallery: Color,
    val galleryControl: Color,
    /** The edge of a glass element. */
    val glassRim: Color,
)

internal val LightExtendedColors: ExtendedColors =
    ExtendedColors(
        labelPlaying = green600,
        labelFinished = blue600,
        labelStalled = amber600,
        labelDropped = coral600,
        labelWishlist = green600,
        platformWindows = blue600,
        platformApple = slate600,
        platformAndroid = green600,
        platformSony = indigo610,
        platformNintendo = coral600,
        platformMicrosoft = lime590,
        platformOther = blueGrey700,
        accuracyHighest = green600,
        accuracyHigh = lime590,
        accuracyMedium = amber600,
        accuracyLow = orange600,
        accuracyLowest = crimson600,
        galleryBackground = black,
        onGallery = white,
        galleryControl = grey830,
        glassRim = white,
    )

internal val DarkExtendedColors: ExtendedColors =
    ExtendedColors(
        labelPlaying = green220,
        labelFinished = blue270,
        labelStalled = amber180,
        labelDropped = coral300,
        labelWishlist = green220,
        platformWindows = blue270,
        platformApple = slate200,
        platformAndroid = green220,
        platformSony = indigo200,
        platformNintendo = coral300,
        platformMicrosoft = lime200,
        platformOther = blueGrey200,
        accuracyHighest = green220,
        accuracyHigh = lime200,
        accuracyMedium = amber180,
        accuracyLow = orange240,
        accuracyLowest = crimson320,
        galleryBackground = black,
        onGallery = white,
        galleryControl = grey830,
        glassRim = white,
    )

/** Given by [VndbaTheme]. The default is for a composition without the theme, as the one of `MaterialTheme`. */
internal val LocalExtendedColors: ProvidableCompositionLocal<ExtendedColors> =
    staticCompositionLocalOf { LightExtendedColors }
