package org.vndba.data.vnlist.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LengthBandTest {
    @Test
    fun theThresholdsBelongToTheHigherBand() {
        val table =
            listOf(
                0 to 1,
                119 to 1,
                120 to 2,
                599 to 2,
                600 to 3,
                1799 to 3,
                1800 to 4,
                2999 to 4,
                3000 to 5,
                100_000 to 5,
                -5 to 1,
            )

        for ((minutes, band) in table) {
            assertEquals("$minutes minutes", band, lengthBand(length = null, lengthMinutes = minutes))
        }
    }

    @Test
    fun theMinutesWinOverTheCategory() {
        assertEquals(2, lengthBand(length = 5, lengthMinutes = 150))
    }

    @Test
    fun theCategoryIsTheFallback() {
        assertEquals(3, lengthBand(length = 3, lengthMinutes = null))
        assertEquals(7, lengthBand(length = 7, lengthMinutes = null))
    }

    @Test
    fun noValueGivesNoBand() {
        assertNull(lengthBand(length = null, lengthMinutes = null))
    }
}
