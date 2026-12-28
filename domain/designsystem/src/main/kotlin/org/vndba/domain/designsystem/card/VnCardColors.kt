package org.vndba.domain.designsystem.card

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/** A surface below this luminance is the one of a dark scheme. */
private const val DARK_SURFACE_LUMINANCE = 0.5f

/** The part of the colour of a label that fills its chip on a card. */
internal const val LABEL_CHIP_ALPHA: Float = 0.16f

/** The text of the vote badge, the same on its three colours and in both themes. */
internal val VoteBadgeTextColor: Color = Color(color = 0xFF1B1B1F)

/** The colour of a label, the same on a card and in a panel. */
@Composable
@ReadOnlyComposable
fun LabelTone.color(): Color {
    val scheme = MaterialTheme.colorScheme
    // The scheme and not the system decides: the user can choose a theme in the app.
    return color(isDark = scheme.surface.luminance() < DARK_SURFACE_LUMINANCE, neutral = scheme.onSurfaceVariant)
}

/** The colour of a label in a dark or a light scheme, whose `onSurfaceVariant` is [neutral]. */
internal fun LabelTone.color(
    isDark: Boolean,
    neutral: Color,
): Color =
    when (this) {
        LabelTone.Playing, LabelTone.Wishlist -> if (isDark) Color(color = 0xFF4CD97B) else Color(color = 0xFF006D2F)
        LabelTone.Finished -> if (isDark) Color(color = 0xFF8FB4FF) else Color(color = 0xFF0057CF)
        LabelTone.Stalled -> if (isDark) Color(color = 0xFFFFC400) else Color(color = 0xFF745B00)
        LabelTone.Dropped -> if (isDark) Color(color = 0xFFFF8A65) else Color(color = 0xFFB3261E)
        LabelTone.Neutral -> neutral
    }

/** The background of the vote badge, the same in both themes. */
internal fun VoteTone.color(): Color =
    when (this) {
        VoteTone.Low -> Color(color = 0xFFFF6B5E)
        VoteTone.Medium -> Color(color = 0xFFFFC400)
        VoteTone.High -> Color(color = 0xFF4CD97B)
    }
