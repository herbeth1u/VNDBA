package org.vndba.support.vndbmodel

/** Lower bound, included, of each length band from 2 to 5, in minutes. Project constants: VNDB gives no ranges. */
private const val LENGTH_BAND_2_MINUTES = 120
private const val LENGTH_BAND_3_MINUTES = 600
private const val LENGTH_BAND_4_MINUTES = 1800
private const val LENGTH_BAND_5_MINUTES = 3000
private val LENGTH_BAND_LOWER_BOUNDS =
    intArrayOf(LENGTH_BAND_2_MINUTES, LENGTH_BAND_3_MINUTES, LENGTH_BAND_4_MINUTES, LENGTH_BAND_5_MINUTES)

/** The length of a VN, from the shortest to the longest. */
enum class LengthBand {
    VeryShort,
    Short,
    Medium,
    Long,
    VeryLong,
    ;

    companion object {
        /**
         * The band of the minutes when they are known, otherwise the one of the category [length] of the API, from 1 to
         * 5. Minutes of 0 or less are not known. Null without a value, and for another category.
         */
        fun of(
            length: Int?,
            lengthMinutes: Int?,
        ): LengthBand? =
            when {
                lengthMinutes != null && lengthMinutes > 0 -> {
                    entries[
                        LENGTH_BAND_LOWER_BOUNDS.count {
                            lengthMinutes >=
                                it
                        },
                    ]
                }

                length != null -> {
                    entries.getOrNull(length - 1)
                }

                else -> {
                    null
                }
            }
    }
}
