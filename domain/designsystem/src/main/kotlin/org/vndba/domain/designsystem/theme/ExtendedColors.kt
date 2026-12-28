package org.vndba.domain.designsystem.theme

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * The colour tokens that the scheme of Material 3 does not have (`UI-12`). They do not follow the dynamic colours: the
 * colour of a label or of a vote has a meaning.
 */
internal data class ExtendedColors(
    val labelPlaying: Color,
    val labelFinished: Color,
    val labelStalled: Color,
    val labelDropped: Color,
    val labelWishlist: Color,
    val voteLow: Color,
    val voteMedium: Color,
    val voteHigh: Color,
    /** The text on the three colours of a vote. */
    val onVote: Color,
)

internal val LightExtendedColors: ExtendedColors =
    ExtendedColors(
        labelPlaying = green600,
        labelFinished = blue600,
        labelStalled = amber600,
        labelDropped = coral600,
        labelWishlist = green600,
        voteLow = red360,
        voteMedium = amber180,
        voteHigh = green220,
        onVote = grey900,
    )

internal val DarkExtendedColors: ExtendedColors =
    ExtendedColors(
        labelPlaying = green220,
        labelFinished = blue270,
        labelStalled = amber180,
        labelDropped = coral300,
        labelWishlist = green220,
        voteLow = red360,
        voteMedium = amber180,
        voteHigh = green220,
        onVote = grey900,
    )

/** Given by [VndbaTheme]. The default is for a composition without the theme, as the one of `MaterialTheme`. */
internal val LocalExtendedColors: ProvidableCompositionLocal<ExtendedColors> =
    staticCompositionLocalOf { LightExtendedColors }
