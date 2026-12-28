package org.vndba.data.vnlist.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class VoteChipTest {
    @Test
    fun eachChipSelectsTheVotesOfItsFirstNumber() {
        assertEquals(VoteSelection.Range(10, 19), voteChip(1))
        assertEquals(VoteSelection.Range(80, 89), voteChip(8))
        assertEquals(VoteSelection.Range(90, 99), voteChip(9))
        assertEquals(VoteSelection.Range(100, 100), voteChip(10))

        val selected = (1..10).map(::voteChip).flatMap { it.min..it.max }
        assertEquals("every raw vote once", (10..100).toList(), selected)

        listOf(0, 11).forEach { number ->
            assertThrows("$number", IllegalArgumentException::class.java) { voteChip(number) }
        }
    }
}
