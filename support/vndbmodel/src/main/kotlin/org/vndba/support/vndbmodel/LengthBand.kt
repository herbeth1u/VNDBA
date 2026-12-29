package org.vndba.support.vndbmodel

/** Lower bound, included, of each length band from 2 to 5, in minutes. Project constants: VNDB gives no ranges. */
private const val LENGTH_BAND_2_MINUTES = 120
private const val LENGTH_BAND_3_MINUTES = 600
private const val LENGTH_BAND_4_MINUTES = 1800
private const val LENGTH_BAND_5_MINUTES = 3000
private val LENGTH_BAND_LOWER_BOUNDS =
    intArrayOf(LENGTH_BAND_2_MINUTES, LENGTH_BAND_3_MINUTES, LENGTH_BAND_4_MINUTES, LENGTH_BAND_5_MINUTES)

/**
 * The band 1 to 5 of the length: from the minutes when they are known (the band is 1 plus the number of lower bounds
 * that the minutes reach), otherwise the category itself, otherwise null.
 */
fun lengthBand(
    length: Int?,
    lengthMinutes: Int?,
): Int? = if (lengthMinutes == null) length else 1 + LENGTH_BAND_LOWER_BOUNDS.count { lengthMinutes >= it }
