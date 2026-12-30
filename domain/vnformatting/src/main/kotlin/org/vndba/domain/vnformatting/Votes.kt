package org.vndba.domain.vnformatting

import org.vndba.domain.designsystem.vote.VoteTone
import org.vndba.domain.designsystem.vote.VoteUi

/** A raw vote of VNDB is ten times what the app shows. */
private const val RAW_PER_POINT = 10
private const val HIGHEST_RAW_VOTE = 100f

/** Lower bounds, in raw votes, of the medium and of the high tone. */
private const val VOTE_MEDIUM_FROM = 40
private const val VOTE_HIGH_FROM = 70

/** [raw] is a vote of VNDB, from 10 to 100. */
fun voteUi(raw: Int): VoteUi = VoteUi(text = voteText(raw), tone = voteTone(raw), fraction = raw / HIGHEST_RAW_VOTE)

/** 100 gives "10" and 87 gives "8.7". */
fun voteText(raw: Int): String {
    val decimal = raw % RAW_PER_POINT
    return if (decimal == 0) "${raw / RAW_PER_POINT}" else "${raw / RAW_PER_POINT}.$decimal"
}

/** Low below 40, Medium from 40 to 69, High from 70. */
fun voteTone(raw: Int): VoteTone =
    when {
        raw < VOTE_MEDIUM_FROM -> VoteTone.Low
        raw < VOTE_HIGH_FROM -> VoteTone.Medium
        else -> VoteTone.High
    }
