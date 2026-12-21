package org.vndba.data.vnlist.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class TextFilterTest {
    private val cards = fixtureCards()

    private fun kept(text: String) = cards.filterByText(TextFilter.of(text)).numbers()

    @Test
    fun theQueriesOfTheFixture() {
        val table =
            listOf(
                "ECLA" to listOf(1, 2),
                "É" to listOf(1, 2, 4, 6, 7, 8, 9, 10),
                "エ" to listOf(2, 9),
                "ルタ" to listOf(7),
                "ガ" to listOf(5),
                "カ" to emptyList(),
                "etaエ" to emptyList(),
                "  Alpha  " to listOf(3),
                "zzz" to emptyList(),
            )

        for ((text, expected) in table) {
            assertEquals("'$text'", expected, kept(text))
        }
    }

    @Test
    fun aBlankQueryReturnsTheReceiverItself() {
        val filter = TextFilter.of("   ")

        assertSame(cards, cards.filterByText(filter))
        assertEquals((1..10).toList(), cards.filterByText(filter).numbers())
        assertEquals(true, filter.isEmpty)
    }

    @Test
    fun theOrderOfTheReceiverIsKept() {
        val reversed = cards.reversed()

        assertEquals(listOf(2, 1), reversed.filterByText(TextFilter.of("ecla")).numbers())
    }
}
