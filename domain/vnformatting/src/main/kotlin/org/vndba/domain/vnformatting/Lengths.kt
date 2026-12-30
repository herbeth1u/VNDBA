package org.vndba.domain.vnformatting

import org.vndba.domain.designsystem.message.UiText
import org.vndba.support.vndbmodel.LengthBand

/** "Very short" to "Very long", without the hours. */
fun LengthBand.nameText(): UiText =
    UiText.Resource(
        when (this) {
            LengthBand.VeryShort -> R.string.vnformatting_length_very_short
            LengthBand.Short -> R.string.vnformatting_length_short
            LengthBand.Medium -> R.string.vnformatting_length_medium
            LengthBand.Long -> R.string.vnformatting_length_long
            LengthBand.VeryLong -> R.string.vnformatting_length_very_long
        },
    )
