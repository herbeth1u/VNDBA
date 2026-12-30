package org.vndba.domain.designsystem.card

import org.vndba.domain.designsystem.R
import org.vndba.domain.designsystem.message.UiText

private val LengthNames =
    listOf(
        R.string.ds_length_name_1,
        R.string.ds_length_name_2,
        R.string.ds_length_name_3,
        R.string.ds_length_name_4,
        R.string.ds_length_name_5,
    )

/** "Very short" for the band 1 to "Very long" for the band 5. Null for null and for every other number. */
fun lengthName(band: Int?): UiText? = band?.let { LengthNames.getOrNull(it - 1) }?.let { UiText.Resource(it) }
