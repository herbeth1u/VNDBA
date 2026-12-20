package org.vndba.support.vndbmodel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.fail
import org.junit.Test

class ReleasedFilterValueTest {
    @Test
    fun ofDateAcceptsYearYearMonthAndFullDate() {
        listOf("2020", "2020-05", "2020-05-17").forEach { text ->
            assertEquals(text, ReleasedFilterValue.OfDate(text).value)
        }
    }

    @Test
    fun ofDateRejectsTbaBlankAndUnrecognisedText() {
        listOf("TBA", "", "  ", "2020-13", "soon", "2020-02-30").forEach { text ->
            try {
                ReleasedFilterValue.OfDate(text)
                fail("'$text' must be rejected")
            } catch (expected: IllegalArgumentException) {
                // expected
            }
        }
    }

    @Test
    fun todayAndUnknownAreSingletons() {
        assertSame(ReleasedFilterValue.Today, ReleasedFilterValue.Today)
        assertSame(ReleasedFilterValue.Unknown, ReleasedFilterValue.Unknown)
    }
}
