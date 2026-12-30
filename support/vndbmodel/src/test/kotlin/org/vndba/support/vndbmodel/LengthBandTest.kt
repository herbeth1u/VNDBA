package org.vndba.support.vndbmodel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LengthBandTest {
    @Test
    fun theThresholdsBelongToTheHigherBand() {
        val table =
            listOf(
                1 to LengthBand.VeryShort,
                119 to LengthBand.VeryShort,
                120 to LengthBand.Short,
                599 to LengthBand.Short,
                600 to LengthBand.Medium,
                1799 to LengthBand.Medium,
                1800 to LengthBand.Long,
                2999 to LengthBand.Long,
                3000 to LengthBand.VeryLong,
                100_000 to LengthBand.VeryLong,
            )

        for ((minutes, band) in table) {
            assertEquals("$minutes minutes", band, LengthBand.of(length = null, lengthMinutes = minutes))
        }
    }

    @Test
    fun theMinutesWinOverTheCategory() {
        assertEquals(LengthBand.Short, LengthBand.of(length = 5, lengthMinutes = 150))
    }

    @Test
    fun theCategoryIsTheFallback() {
        assertEquals(LengthBand.entries, (1..5).map { LengthBand.of(length = it, lengthMinutes = null) })
        for (length in listOf(0, 6, 7)) assertNull("$length", LengthBand.of(length, lengthMinutes = null))
    }

    @Test
    fun minutesOfZeroOrLessAreNotKnown() {
        for (minutes in listOf(0, -5)) {
            assertEquals("$minutes", LengthBand.Medium, LengthBand.of(length = 3, lengthMinutes = minutes))
            assertNull("$minutes", LengthBand.of(length = null, lengthMinutes = minutes))
        }
    }

    @Test
    fun noValueGivesNoBand() {
        assertNull(LengthBand.of(length = null, lengthMinutes = null))
    }
}
