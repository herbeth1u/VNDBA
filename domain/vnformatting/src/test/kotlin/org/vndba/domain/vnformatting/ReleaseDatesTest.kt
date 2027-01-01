package org.vndba.domain.vnformatting

import org.junit.Assert.assertEquals
import org.junit.Test
import org.vndba.support.vndbmodel.Released

class ReleaseDatesTest {
    @Test
    fun theDateTexts() {
        val dates =
            mapOf(
                Released.FullDate(2004, 4, 28) to "28 April 2004",
                Released.FullDate(2004, 8, 6) to "6 August 2004",
                Released.YearAndMonth(2004, 4) to "April 2004",
                Released.YearOnly(2004) to "2004",
                Released.Tba to "TBA",
                Released.Unrecognised("soon") to null,
            )
        for ((released, text) in dates) assertEquals("$released", text, released.dateText()?.inEnglish())

        assertEquals("13 May", dayMonthText(5, 13)?.inEnglish())
        assertEquals("May", dayMonthText(5, null)?.inEnglish())
        for (day in listOf(0, 32)) assertEquals("the day $day", "May", dayMonthText(5, day)?.inEnglish())
        for (month in listOf(0, 13)) assertEquals("the month $month", null, dayMonthText(month, 13))
        assertEquals(
            "January February March April May June July August September October November December",
            (1..12).joinToString(" ") { dayMonthText(it, null)?.inEnglish().orEmpty() },
        )
    }
}
