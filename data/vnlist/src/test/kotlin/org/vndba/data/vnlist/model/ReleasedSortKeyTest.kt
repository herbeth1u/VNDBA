package org.vndba.data.vnlist.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.support.vndbmodel.Released

class ReleasedSortKeyTest {
    @Test
    fun theKeyOfEachState() {
        assertEquals(20221231L, releasedSortKey(Released.FullDate(2022, 12, 31)))
        assertEquals(20221299L, releasedSortKey(Released.YearAndMonth(2022, 12)))
        assertEquals(20229999L, releasedSortKey(Released.YearOnly(2022)))
        assertEquals(100_000_000L, releasedSortKey(Released.Tba))
    }

    @Test
    fun noDateAndAnUnrecognisedDateHaveNoKey() {
        assertNull(releasedSortKey(Released.Unrecognised("unknown-date")))
        assertNull(releasedSortKey(Released.parse("2022-13")))
        assertNull(releasedSortKey(null))
        assertNull(releasedSortKey(Released.parse(null)))
        assertNull(releasedSortKey(Released.parse("  ")))
    }

    @Test
    fun aPartialDateComesAfterTheCompleteDatesOfItsPeriod() {
        val keys =
            listOf(Released.FullDate(2022, 12, 31), Released.YearAndMonth(2022, 12), Released.YearOnly(2022), Released.Tba)
                .map { releasedSortKey(it)!! }

        assertEquals(keys.sorted(), keys)
    }

    @Test
    fun tbaIsLargerThanTheLargestDatedKey() {
        assertTrue(releasedSortKey(Released.Tba)!! > releasedSortKey(Released.YearOnly(9999))!!)
    }
}
