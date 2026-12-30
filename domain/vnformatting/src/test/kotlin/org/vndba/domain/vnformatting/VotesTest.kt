package org.vndba.domain.vnformatting

import org.junit.Assert.assertEquals
import org.junit.Test
import org.vndba.domain.designsystem.vote.VoteTone
import org.vndba.domain.designsystem.vote.VoteUi

class VotesTest {
    @Test
    fun theVoteAndItsTone() {
        val expected =
            mapOf(
                10 to VoteUi("1", VoteTone.Low, 0.1f),
                39 to VoteUi("3.9", VoteTone.Low, 0.39f),
                40 to VoteUi("4", VoteTone.Medium, 0.4f),
                69 to VoteUi("6.9", VoteTone.Medium, 0.69f),
                70 to VoteUi("7", VoteTone.High, 0.7f),
                87 to VoteUi("8.7", VoteTone.High, 0.87f),
                100 to VoteUi("10", VoteTone.High, 1f),
            )
        for ((raw, vote) in expected) assertEquals("$raw", vote, voteUi(raw))
    }
}
