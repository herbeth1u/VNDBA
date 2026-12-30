package org.vndba.data.vnlist.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Test
import org.vndba.support.vndbmodel.LabelId
import org.vndba.support.vndbmodel.VnId
import java.time.Instant

class VnListSelectionTest {
    private val cards = fixtureCards()

    private fun order(
        sort: VnListSort,
        direction: SortDirection,
        filter: Int = 0,
    ) = cards.applyCriteria(fixtureCriteria(filter, sort, direction)).numbers()

    @Test
    fun everyOfTheSeventyTwoStatesGivesTheGoldenOrder() {
        var assertions = 0
        for (sort in VnListSort.entries) {
            for (direction in SortDirection.entries) {
                for (filter in 0..3) {
                    val expected = GOLDEN.getValue(sort to direction).filter { it in kept(filter) }
                    assertEquals("$sort $direction F$filter", expected, order(sort, direction, filter))
                    assertions++
                }
            }
        }
        assertEquals(72, assertions)
    }

    @Test
    fun nullKeysAreLastInBothDirections() {
        val expectedLast =
            mapOf(
                VnListSort.ReleaseDate to listOf(5, 10),
                VnListSort.Length to listOf(4),
                VnListSort.Popularity to listOf(7),
                VnListSort.Rating to listOf(3),
                VnListSort.Status to listOf(10, 9, 7),
                VnListSort.Vote to listOf(2, 7),
            )
        for ((sort, last) in expectedLast) {
            for (direction in SortDirection.entries) {
                assertEquals("$sort $direction", last, order(sort, direction).takeLast(last.size))
            }
        }
    }

    @Test
    fun tiesAreBrokenByIdAscending() {
        val ties =
            listOf(
                VnListSort.Popularity to listOf(2, 6, 9),
                VnListSort.Rating to listOf(2, 9, 10),
                VnListSort.Vote to listOf(3, 9),
            )
        for ((sort, tied) in ties) {
            for (direction in SortDirection.entries) {
                assertEquals("$sort $direction", tied, order(sort, direction).filter { it in tied })
            }
        }
    }

    @Test
    fun theStatusTiesGoToTheLastChange() {
        val playing =
            listOf(1 to 10L, 2 to 30L, 4 to 20L, 3 to 20L).map { (id, lastmod) ->
                cards.first().copy(id = VnId(id), lastmod = Instant.ofEpochSecond(lastmod), labels = listOf(LabelId.BuiltIn.Playing))
            }

        for (direction in SortDirection.entries) {
            val sorted = playing.applyCriteria(VnListCriteria(sort = VnListSort.Status, direction = direction))
            assertEquals("$direction", listOf(2, 3, 4, 1), sorted.numbers())
        }
    }

    @Test
    fun releaseDateOrderWithTbaAndNull() {
        assertEquals(listOf(6, 7, 8, 1, 9, 2, 3, 4, 5, 10), order(VnListSort.ReleaseDate, SortDirection.Ascending))
        assertEquals(listOf(4, 3, 2, 1, 9, 8, 7, 6, 5, 10), order(VnListSort.ReleaseDate, SortDirection.Descending))
    }

    @Test
    fun lengthOrderBandThenMinutes() {
        // Band 3: the known minutes (9 has 600, 1 has 700) come before the unknown ones (2 and 10), in both directions.
        val band3 = listOf(9, 1, 2, 10)
        assertEquals(listOf(9, 1, 2, 10), order(VnListSort.Length, SortDirection.Ascending).filter { it in band3 })
        assertEquals(listOf(1, 9, 2, 10), order(VnListSort.Length, SortDirection.Descending).filter { it in band3 })
        val ascending = order(VnListSort.Length, SortDirection.Ascending)
        val descending = order(VnListSort.Length, SortDirection.Descending)
        assertEquals(listOf(8, 3), ascending.filter { it in listOf(8, 3) })
        assertEquals(listOf(3, 8), descending.filter { it in listOf(8, 3) })

        // Card 1 with 0 minutes keeps the band of its category, and comes with the unknown minutes, by id.
        val withZero = cards.map { if (it.id.number == 1) it.copy(lengthMinutes = 0) else it }
        for (direction in SortDirection.entries) {
            val order = withZero.applyCriteria(fixtureCriteria(0, VnListSort.Length, direction)).numbers()
            assertEquals("$direction", listOf(9, 1, 2, 10), order.filter { it in band3 })
        }
    }

    @Test
    fun derivedKeysOfTheFixture() {
        data class Keys(
            val title: String,
            val original: String,
            val released: Long?,
            val band: Int?,
            val status: Int?,
        )

        val expected =
            listOf(
                Keys("eclat", "eclat", 20221231, 3, 2),
                Keys("eclair", "エクレア", 20221299, 3, 1),
                Keys("alpha", "アルファ", 20229999, 2, 4),
                Keys("beta", "beta", 100000000, null, 2),
                Keys("gamma", "ガンマ", null, 5, 2),
                Keys("zeta", "ゼータ", 20190517, 1, 3),
                Keys("delta", "デルタ", 20190599, 4, null),
                Keys("epsilon", "イプシロン", 20199999, 2, 1),
                Keys("eta", "エタ", 20221231, 3, null),
                Keys("theta", "テータ", null, 3, null),
            )

        val actual = cards.map { Keys(it.titleKey, it.originalKey, it.releasedKey, it.lengthBand?.let { band -> band.ordinal + 1 }, it.status?.label?.id) }

        assertEquals(expected, actual)
        assertNull("a blank alternate title has no key", cards.first { it.id.number == 4 }.alternateKey)
    }

    @Test
    fun applyCriteriaDoesNotChangeTheReceiver() {
        val before = cards.toList()

        val result = cards.applyCriteria(VnListCriteria(sort = VnListSort.Rating, direction = SortDirection.Descending))

        assertEquals(before, cards)
        assertNotSame(cards, result)
        assertEquals(emptyList<VnListCard>(), emptyList<VnListCard>().applyCriteria(VnListCriteria()))
        assertEquals(emptyList<VnListCard>(), emptyList<VnListCard>().filterByText(TextFilter.of("a")))
    }
}
