package org.vndba.support.vndbmodel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReleasedParseTest {
    @Test
    fun nullAndBlankGiveNull() {
        assertNull(Released.parse(null))
        assertNull(Released.parse(""))
        assertNull(Released.parse("   "))
    }

    @Test
    fun tbaIsExactAndCaseSensitive() {
        assertEquals(Released.Tba, Released.parse("TBA"))
        assertEquals(Released.Unrecognised("tba"), Released.parse("tba"))
        assertEquals(Released.Unrecognised("Tba"), Released.parse("Tba"))
    }

    @Test
    fun yearOnly() {
        assertEquals(Released.YearOnly(2020), Released.parse("2020"))
    }

    @Test
    fun yearAndMonth() {
        assertEquals(Released.YearAndMonth(2020, 5), Released.parse("2020-05"))
        assertEquals(Released.YearAndMonth(2020, 12), Released.parse("2020-12"))
    }

    @Test
    fun fullDate() {
        assertEquals(Released.FullDate(2020, 5, 17), Released.parse("2020-05-17"))
    }

    @Test
    fun invalidCalendarDatesAreUnrecognised() {
        listOf("2024-02-30", "2023-02-29", "2024-13", "2024-00", "2024-01-32", "2024-01-00", "0000").forEach { raw ->
            assertEquals("'$raw'", Released.Unrecognised(raw), Released.parse(raw))
        }
    }

    @Test
    fun leapDayIsAccepted() {
        assertEquals(Released.FullDate(2024, 2, 29), Released.parse("2024-02-29"))
    }

    @Test
    fun otherShapesAreUnrecognised() {
        listOf(" 2024", "2024 ", "2024-1", "2024/01/01", "TBA ", "２０２４", "2024-01-1", "20240101", "soon").forEach { raw ->
            assertEquals("'$raw'", Released.Unrecognised(raw), Released.parse(raw))
        }
    }

    @Test
    fun neverThrows() {
        listOf("\u0000", "-", "----", "9999999999", "2024-99-99", "😀").forEach { raw ->
            Released.parse(raw)
        }
    }
}
