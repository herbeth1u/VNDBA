package org.vndba.domain.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** The strong accent of the app, and the colour of what is written on it. */
@Immutable
internal data class AccentColors(
    val container: Color,
    val content: Color,
)

/** The seed `#2979FF` with white: the accent of the two static schemes. */
internal val SeedAccentColors: AccentColors = AccentColors(container = Color(color = 0xFF2979FF), content = Color.White)

/** `primary` and `onPrimary` of [scheme] when it is dynamic, otherwise [SeedAccentColors]. */
internal fun accentColors(
    scheme: ColorScheme,
    isDynamic: Boolean,
): AccentColors =
    if (isDynamic) AccentColors(container = scheme.primary, content = scheme.onPrimary) else SeedAccentColors

/** Given by [VndbaTheme]. The default is for a composition without the theme. */
internal val LocalAccentColors: ProvidableCompositionLocal<AccentColors> =
    staticCompositionLocalOf { SeedAccentColors }
