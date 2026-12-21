package org.vndba.support.vndbmodel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReleasedRawTest {
    @Test
    fun theCanonicalTextOfEachState() {
        assertEquals("TBA", Released.Tba.toRaw())
        assertEquals("0999", Released.YearOnly(999).toRaw())
        assertEquals("2022", Released.YearOnly(2022).toRaw())
        assertEquals("2022-12", Released.YearAndMonth(2022, 12).toRaw())
        assertEquals("2022-05-07", Released.FullDate(2022, 5, 7).toRaw())
        assertEquals("2022-12-31", Released.FullDate(2022, 12, 31).toRaw())
        assertEquals("unknown-date", Released.Unrecognised("unknown-date").toRaw())
        assertNull((null as Released?).toRaw())
    }

    @Test
    fun parsingTheCanonicalTextGivesTheSameValue() {
        val states =
            listOf(
                Released.Tba,
                Released.YearOnly(999),
                Released.YearOnly(2022),
                Released.YearAndMonth(2022, 12),
                Released.FullDate(2022, 12, 31),
                Released.Unrecognised("2022-13"),
                Released.Unrecognised("soon"),
            )

        for (state in states) {
            assertEquals(state, Released.parse(state.toRaw()))
        }
        assertNull(Released.parse((null as Released?).toRaw()))
    }
}
