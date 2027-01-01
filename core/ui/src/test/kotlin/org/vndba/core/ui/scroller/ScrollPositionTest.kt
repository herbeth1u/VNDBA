package org.vndba.core.ui.scroller

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ScrollPositionTest {
    private fun fraction(
        position: ListPosition,
        atStart: Boolean = false,
        atEnd: Boolean = false,
    ) = ScrollPosition.fraction(position, atStart, atEnd)

    @Test
    fun isZeroAtTheStartAndOneAtTheEnd() {
        assertEquals(0f, fraction(ListPosition(0, 0, 100, 3_000), atStart = true), 0f)
        assertEquals(1f, fraction(ListPosition(2_990, 40, 100, 3_000), atEnd = true), 0f)
    }

    @Test
    fun isZeroWhenTheListFitsOnTheScreen() {
        assertEquals(0f, fraction(ListPosition(0, 0, 100, 5), atStart = true, atEnd = true), 0f)
    }

    @Test
    fun isZeroForAnEmptyOrSingleItemList() {
        assertEquals(0f, fraction(ListPosition(0, 0, 0, 0)), 0f)
        assertEquals(0f, fraction(ListPosition(0, 10, 100, 1), atEnd = true), 0f)
    }

    @Test
    fun addsTheScrolledPartOfTheFirstItemToItsIndex() {
        // Item 10 of 101 is half scrolled away: (10 + 0.5) / 100.
        assertEquals(0.105f, fraction(ListPosition(10, 50, 100, 101)), 1e-6f)
    }

    @Test
    fun ignoresAnItemWithNoHeightAndAnOffsetBeyondTheItem() {
        assertEquals(0.1f, fraction(ListPosition(10, 5, 0, 101)), 1e-6f)
        assertEquals(0.11f, fraction(ListPosition(10, 500, 100, 101)), 1e-6f)
    }

    @Test
    fun indexAtCoversBothEndsAndRounds() {
        assertEquals(0, ScrollPosition.indexAt(0f, 3_000))
        assertEquals(2_999, ScrollPosition.indexAt(1f, 3_000))
        assertEquals(1_500, ScrollPosition.indexAt(0.5f, 3_001))
        assertEquals(2, ScrollPosition.indexAt(0.26f, 9))
        assertEquals(0, ScrollPosition.indexAt(-1f, 3_000))
        assertEquals(2_999, ScrollPosition.indexAt(2f, 3_000))
    }

    @Test
    fun indexAtIsZeroWhenThereIsNothingToPointAt() {
        assertEquals(0, ScrollPosition.indexAt(0.7f, 0))
        assertEquals(0, ScrollPosition.indexAt(0.7f, 1))
    }

    @Test
    fun everyIndexComesBackFromItsOwnFraction() {
        val total = 3_000
        for (index in 0 until total) {
            val fraction = fraction(ListPosition(index, 0, 100, total), atStart = index == 0)
            assertEquals("index $index", index, ScrollPosition.indexAt(fraction, total))
        }
    }

    /**
     * H1 on the JVM: a list of 3,000 items of very different heights is scrolled one pixel at a time, the way a lazy
     * list reports it (first visible item, pixels scrolled out of it, its height, whether it can scroll on). The value
     * never moves backwards, and it reaches both ends.
     */
    @Test
    fun neverMovesBackwardsWhileAListOfVariableHeightsScrollsForward() {
        val heights = IntArray(TOTAL) { 40 + Random(it).nextInt(0, 360) }
        val starts = IntArray(TOTAL + 1)
        for (i in 0 until TOTAL) starts[i + 1] = starts[i] + heights[i]
        val maxScroll = starts[TOTAL] - VIEWPORT
        var previous = -1f
        var first = 0
        for (scroll in 0..maxScroll) {
            while (starts[first + 1] <= scroll) first++
            val value =
                fraction(
                    ListPosition(first, scroll - starts[first], heights[first], TOTAL),
                    atStart = scroll == 0,
                    atEnd = scroll == maxScroll,
                )
            assertTrue("moved backwards at $scroll px: $value after $previous", value >= previous)
            previous = value
        }
        assertEquals(1f, previous, 0f)
    }

    /**
     * A grid whose first item is a header on the full width, scrolled one pixel at a time: the value never moves
     * backwards, and it reaches both ends.
     */
    @Test
    fun thePositionInAGrid() {
        assertEquals(0f, fraction(ListPosition(0, 0, 0, 0, itemsInRow = 2)), 0f)
        // The row of the items 11 and 12 of 101 is half scrolled away: (11 + 0.5 * 2) / 100.
        assertEquals(0.12f, fraction(ListPosition(11, 50, 100, 101, itemsInRow = 2)), 1e-6f)
        for (columns in listOf(1, 2, 4)) {
            val rows = listOf(listOf(0)) + (1 until GRID_TOTAL).chunked(columns)
            val heights = rows.indices.map { 40 + Random(it).nextInt(0, 360) }
            val starts = heights.runningFold(0, Int::plus)
            val maxScroll = starts.last() - VIEWPORT
            var previous = -1f
            var row = 0
            for (scroll in 0..maxScroll) {
                while (starts[row + 1] <= scroll) row++
                val value =
                    fraction(
                        ListPosition(rows[row].first(), scroll - starts[row], heights[row], GRID_TOTAL, rows[row].size),
                        atStart = scroll == 0,
                        atEnd = scroll == maxScroll,
                    )
                if (scroll == 0) assertEquals(0f, value, 0f)
                assertTrue("$columns columns, backwards at $scroll px: $value after $previous", value >= previous)
                previous = value
            }
            assertEquals(1f, previous, 0f)
        }
    }

    /** In a staggered grid, the position is that of the visible item with the lowest index, alone. */
    @Test
    fun thePositionInAStaggeredGrid() {
        assertEquals(0f, fraction(ListPosition(0, 0, 0, 0)), 0f)
        assertEquals(0f, fraction(ListPosition(0, 0, 250, 41), atStart = true), 0f)
        assertEquals(0.2625f, fraction(ListPosition(10, 125, 250, 41)), 1e-6f)
        assertEquals(1f, fraction(ListPosition(36, 20, 250, 41), atEnd = true), 0f)
    }

    private companion object {
        const val GRID_TOTAL = 400
        const val TOTAL = 3_000
        const val VIEWPORT = 2_000
    }
}
