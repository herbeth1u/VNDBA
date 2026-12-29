package org.vndba.feature.vnlist

import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Test
import org.vndba.data.preferences.model.UserPreferences
import org.vndba.data.vnlist.model.VnListCard
import org.vndba.data.vnlist.model.VnListSort
import org.vndba.domain.designsystem.card.LabelTone
import org.vndba.domain.designsystem.card.VnCardUi
import org.vndba.domain.designsystem.card.VnCardVoteUi
import org.vndba.domain.designsystem.card.VoteTone
import org.vndba.domain.designsystem.message.UiText
import org.vndba.support.vndbmodel.Released

private val NAMES = mapOf(1 to "Playing", 2 to "Finished", 7 to "Voted", 12 to "Favourites")

class VnListPresentationTest {
    private fun ui(card: VnListCard): VnCardUi = cardUi(card, NAMES, UserPreferences.Default)

    /** The first text has the date, the second is without it. */
    private fun Pair<Int, Int>.text(date: String?): UiText = if (date == null) UiText.Resource(second) else UiText.Resource(first, persistentListOf(date))

    @Test
    fun theInformationOfACard() {
        val dates =
            listOf(
                Released.YearOnly(2004) to "2004",
                Released.YearAndMonth(2005, 4) to "2005",
                Released.FullDate(2006, 4, 28) to "2006",
                Released.Tba to "TBA",
                Released.Unrecognised("soon") to null,
                null to null,
            )
        // For each band, the wide card then the compact card, each with a date and without.
        val texts =
            listOf(
                (R.string.vnlist_date_length_1 to R.string.vnlist_length_1) to (R.string.vnlist_date_length_name_1 to R.string.vnlist_length_name_1),
                (R.string.vnlist_date_length_2 to R.string.vnlist_length_2) to (R.string.vnlist_date_length_name_2 to R.string.vnlist_length_name_2),
                (R.string.vnlist_date_length_3 to R.string.vnlist_length_3) to (R.string.vnlist_date_length_name_3 to R.string.vnlist_length_name_3),
                (R.string.vnlist_date_length_4 to R.string.vnlist_length_4) to (R.string.vnlist_date_length_name_4 to R.string.vnlist_length_name_4),
                (R.string.vnlist_date_length_5 to R.string.vnlist_length_5) to (R.string.vnlist_date_length_name_5 to R.string.vnlist_length_name_5),
            )
        for ((released, date) in dates) {
            val withoutLength = ui(listCard(id = 1, released = released))
            assertEquals("$released", date?.let(UiText::Plain), withoutLength.info)
            assertEquals("$released", date?.let(UiText::Plain), withoutLength.compactInfo)

            for (band in 1..5) {
                val (wideTexts, compactTexts) = texts[band - 1]
                val card = ui(listCard(id = 1, released = released, length = band))
                assertEquals("$released, band $band", wideTexts.text(date), card.info)
                assertEquals("$released, band $band", compactTexts.text(date), card.compactInfo)
            }
        }
    }

    @Test
    fun theVoteAndItsColour() {
        val expected =
            mapOf(
                null to null,
                10 to VnCardVoteUi("1", VoteTone.Low),
                39 to VnCardVoteUi("3.9", VoteTone.Low),
                40 to VnCardVoteUi("4", VoteTone.Medium),
                69 to VnCardVoteUi("6.9", VoteTone.Medium),
                70 to VnCardVoteUi("7", VoteTone.High),
                100 to VnCardVoteUi("10", VoteTone.High),
            )
        for ((vote, badge) in expected) assertEquals("$vote", badge, ui(listCard(id = 1, vote = vote)).vote)
    }

    @Test
    fun theChipsOfACard() {
        val card = ui(listCard(id = 1, labelIds = listOf(12, 7, 2, 0, 5)))
        assertEquals(listOf(2, 5, 12), card.labels.map { it.id })
        assertEquals(listOf(LabelTone.Finished, LabelTone.Wishlist, LabelTone.Neutral), card.labels.map { it.tone })
        assertEquals(
            listOf(
                UiText.Resource(R.string.vnlist_label_finished),
                UiText.Resource(R.string.vnlist_label_wishlist),
                UiText.Plain("Favourites"),
            ),
            card.labels.map { it.text },
        )
        assertEquals(listOf(2, 5), card.compactLabels.map { it.id })

        val everyBuiltIn = ui(listCard(id = 1, labelIds = listOf(6, 4, 3, 1)))
        assertEquals(
            listOf(1 to LabelTone.Playing, 3 to LabelTone.Stalled, 4 to LabelTone.Dropped, 6 to LabelTone.Neutral),
            everyBuiltIn.labels.map { it.id to it.tone },
        )
        assertEquals("the blacklist is not a custom label", everyBuiltIn.labels, everyBuiltIn.compactLabels)

        assertEquals("a label without a name", emptyList<Any>(), ui(listCard(id = 1, labelIds = listOf(13))).labels)
    }

    @Test
    fun theLabelsOfTheFastScroller() {
        val bare = listCard(id = 97)
        val full =
            listCard(
                id = 97,
                title = "élan",
                alttitle = "𠮷野",
                released = Released.FullDate(2004, 4, 28),
                rating = 86.34,
                votecount = 12_345,
                vote = 87,
                labelIds = listOf(2, 1),
            )
        val expected =
            mapOf(
                VnListSort.Id to ("v97" to "v97"),
                VnListSort.TitleRomanized to ("É" to "V"),
                VnListSort.TitleOriginal to ("𠮷" to "V"),
                VnListSort.ReleaseDate to ("2004" to "–"),
                VnListSort.Length to ("–" to "–"),
                VnListSort.Popularity to ("12,345" to "–"),
                VnListSort.Rating to ("8.6" to "–"),
                VnListSort.Status to ("Playing" to "–"),
                VnListSort.Vote to ("8.7" to "–"),
            )
        assertEquals(VnListSort.entries.toSet(), expected.keys)
        for ((sort, labels) in expected) {
            assertEquals("$sort", labels.first, indexLabel(full, sort, NAMES))
            assertEquals("$sort without a value", labels.second, indexLabel(bare, sort, NAMES))
        }
        assertEquals("TBA", indexLabel(listCard(id = 1, released = Released.Tba), VnListSort.ReleaseDate, NAMES))
        assertEquals(
            listOf("< 2 h", "2 - 10 h", "10 - 30 h", "30 - 50 h", "> 50 h"),
            (1..5).map { indexLabel(listCard(id = 1, length = it), VnListSort.Length, NAMES) },
        )

        assertEquals(listOf("A", "A", "A", "B"), indexLabels(listOf("A", "B"), leadingItems = 2))
        assertEquals("without a card", emptyList<String>(), indexLabels(emptyList(), leadingItems = 2))
    }
}
