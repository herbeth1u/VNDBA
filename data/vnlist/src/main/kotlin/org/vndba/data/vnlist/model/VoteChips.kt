package org.vndba.data.vnlist.model

private const val FIRST_CHIP = 1
private const val LAST_CHIP = 10

/** The numbers of the ten vote chips. */
internal val VOTE_CHIP_NUMBERS: IntRange = FIRST_CHIP..LAST_CHIP

/** The raw votes of one first number: 8 is 80 to 89. */
private const val RAW_VOTES_PER_NUMBER = 10

/** The votes that the chip [number], 1 to 10, selects: the raw votes with the same first number, 10 being 100 only. */
fun voteChip(number: Int): VoteSelection.Range {
    require(number in VOTE_CHIP_NUMBERS) { "A vote chip is within $VOTE_CHIP_NUMBERS, was $number" }
    val min = number * RAW_VOTES_PER_NUMBER
    return VoteSelection.Range(min = min, max = if (number == LAST_CHIP) min else min + RAW_VOTES_PER_NUMBER - 1)
}
