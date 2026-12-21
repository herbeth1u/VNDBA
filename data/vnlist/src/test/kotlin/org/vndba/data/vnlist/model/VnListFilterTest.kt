package org.vndba.data.vnlist.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class VnListFilterTest {
    private val cards = fixtureCards()

    private fun kept(criteria: VnListCriteria) = cards.applyCriteria(criteria).numbers()

    @Test
    fun theFilterCombinationsOfTheFixture() {
        val all = (1..10).toList()
        val table =
            listOf(
                VnListCriteria(status = VnListStatus.Playing) to listOf(2, 8),
                VnListCriteria(status = VnListStatus.Finished) to listOf(1, 4, 5),
                VnListCriteria(status = VnListStatus.Stalled) to listOf(6),
                VnListCriteria(status = VnListStatus.Dropped) to listOf(3),
                VnListCriteria(wishlist = WishlistGroup.Wishlist) to listOf(4, 8),
                VnListCriteria(wishlist = WishlistGroup.Blacklist) to listOf(7),
                VnListCriteria(votes = setOf(VoteSelection.NoVote)) to listOf(2, 7),
                VnListCriteria(votes = setOf(VoteSelection.AnyVote, VoteSelection.NoVote)) to all,
                VnListCriteria(votes = setOf(VoteSelection.Range(80, 89))) to listOf(3, 4, 8, 9),
                VnListCriteria(votes = setOf(VoteSelection.Range(90, 100))) to listOf(1, 5),
                VnListCriteria(votes = setOf(VoteSelection.Range(10, 10))) to listOf(10),
                VnListCriteria(customLabelIds = setOf(10)) to listOf(1, 5, 8),
                VnListCriteria(customLabelIds = setOf(11)) to listOf(2, 3, 5, 10),
                VnListCriteria(customLabelIds = setOf(10, 11)) to listOf(1, 2, 3, 5, 8, 10),
                VnListCriteria(status = VnListStatus.Finished, customLabelIds = setOf(10)) to listOf(1, 5),
                VnListCriteria(status = VnListStatus.Playing, wishlist = WishlistGroup.Wishlist) to listOf(8),
                VnListCriteria() to all,
            )

        for ((criteria, expected) in table) {
            assertEquals(criteria.toString(), expected, kept(criteria))
        }
    }

    @Test
    fun anInvalidVoteRangeIsRejected() {
        assertThrows(IllegalArgumentException::class.java) { VoteSelection.Range(9, 20) }
        assertThrows(IllegalArgumentException::class.java) { VoteSelection.Range(10, 101) }
        assertThrows(IllegalArgumentException::class.java) { VoteSelection.Range(50, 40) }
        VoteSelection.Range(10, 10)
        VoteSelection.Range(100, 100)
    }

    @Test
    fun aCustomLabelIdBelowTenIsRejected() {
        assertThrows(IllegalArgumentException::class.java) { VnListCriteria(customLabelIds = setOf(9)) }
        VnListCriteria(customLabelIds = setOf(10))
    }
}
