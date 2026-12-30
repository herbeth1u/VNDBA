package org.vndba.feature.vnlist

import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Test
import org.vndba.data.preferences.model.UserPreferences
import org.vndba.data.vnlist.model.VnListCard
import org.vndba.data.vnlist.model.VnListSort
import org.vndba.domain.designsystem.card.LabelTone
import org.vndba.domain.designsystem.card.VnCardLabelUi
import org.vndba.domain.designsystem.card.VnCardUi
import org.vndba.domain.designsystem.message.UiText
import org.vndba.support.vndbmodel.LabelId
import org.vndba.support.vndbmodel.Released
import org.vndba.domain.vnformatting.R as FormattingR

private val NAMES = mapOf(1 to "My playing", 2 to "My finished", 7 to "Voted", 12 to "Favourites").mapKeys { (id, _) -> LabelId.of(id) }

class VnListPresentationTest {
    private fun ui(card: VnListCard): VnCardUi = cardUi(card, NAMES, UserPreferences.Default)

    private fun text(
        date: UiText?,
        length: Int,
    ): UiText = UiText.Resource(length).let { if (date == null) it else UiText.Composed(R.string.vnlist_date_and_length, persistentListOf(date, it)) }

    @Test
    fun theInformationOfACard() {
        val dates =
            listOf(
                Released.YearOnly(2004) to UiText.Plain("2004"),
                Released.YearAndMonth(2005, 4) to UiText.Plain("2005"),
                Released.FullDate(2006, 4, 28) to UiText.Plain("2006"),
                Released.Tba to UiText.Resource(FormattingR.string.vnformatting_release_tba),
                Released.Unrecognised("soon") to null,
                null to null,
            )
        // For each band, the length of the wide card, then the one of the compact card.
        val texts =
            listOf(
                R.string.vnlist_length_1 to FormattingR.string.vnformatting_length_very_short,
                R.string.vnlist_length_2 to FormattingR.string.vnformatting_length_short,
                R.string.vnlist_length_3 to FormattingR.string.vnformatting_length_medium,
                R.string.vnlist_length_4 to FormattingR.string.vnformatting_length_long,
                R.string.vnlist_length_5 to FormattingR.string.vnformatting_length_very_long,
            )
        for ((released, date) in dates) {
            val withoutLength = ui(listCard(id = 1, released = released))
            assertEquals("$released", date, withoutLength.info)
            assertEquals("$released", date, withoutLength.compactInfo)

            for (band in 1..5) {
                val (wide, compact) = texts[band - 1]
                val card = ui(listCard(id = 1, released = released, length = band))
                assertEquals("$released, band $band", text(date, wide), card.info)
                assertEquals("$released, band $band", text(date, compact), card.compactInfo)
            }
        }
    }

    @Test
    fun theChipsOfACard() {
        val finished = VnCardLabelUi(UiText.Resource(FormattingR.string.vnformatting_label_finished), LabelTone.Finished)
        val wishlist = VnCardLabelUi(UiText.Resource(FormattingR.string.vnformatting_label_wishlist), LabelTone.Wishlist)
        val card = ui(listCard(id = 1, labelIds = listOf(12, 7, 2, 0, 5)))
        assertEquals(listOf(finished, wishlist, VnCardLabelUi(UiText.Plain("Favourites"), LabelTone.Neutral)), card.labels)
        assertEquals(listOf(finished, wishlist), card.compactLabels)

        val everyBuiltIn = ui(listCard(id = 1, labelIds = listOf(6, 4, 3, 1)))
        assertEquals(
            listOf(LabelTone.Playing, LabelTone.Stalled, LabelTone.Dropped, LabelTone.Neutral),
            everyBuiltIn.labels.map { it.tone },
        )
        assertEquals("the blacklist is not a custom label", everyBuiltIn.labels, everyBuiltIn.compactLabels)

        assertEquals("a label without a name", emptyList<Any>(), ui(listCard(id = 1, labelIds = listOf(13))).labels)
    }

    @Test
    fun theLabelsOfTheFastScroller() {
        val noValue = UiText.Resource(R.string.vnlist_index_no_value)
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
                VnListSort.Id to (UiText.Plain("v97") to UiText.Plain("v97")),
                VnListSort.TitleRomanized to (UiText.Plain("É") to UiText.Plain("V")),
                VnListSort.TitleOriginal to (UiText.Plain("𠮷") to UiText.Plain("V")),
                VnListSort.ReleaseDate to (UiText.Plain("2004") to noValue),
                VnListSort.Length to (noValue to noValue),
                VnListSort.Popularity to (UiText.Plain("12,345") to noValue),
                VnListSort.Rating to (UiText.Plain("8.6") to noValue),
                VnListSort.Status to (UiText.Resource(FormattingR.string.vnformatting_label_playing) to noValue),
                VnListSort.Vote to (UiText.Plain("8.7") to noValue),
            )
        assertEquals(VnListSort.entries.toSet(), expected.keys)
        for ((sort, labels) in expected) {
            assertEquals("$sort", labels.first, indexLabel(full, sort))
            assertEquals("$sort without a value", labels.second, indexLabel(bare, sort))
        }
        assertEquals(
            UiText.Resource(FormattingR.string.vnformatting_release_tba),
            indexLabel(listCard(id = 1, released = Released.Tba), VnListSort.ReleaseDate),
        )
        assertEquals(
            listOf(
                R.string.vnlist_index_length_1,
                R.string.vnlist_index_length_2,
                R.string.vnlist_index_length_3,
                R.string.vnlist_index_length_4,
                R.string.vnlist_index_length_5,
            ).map { UiText.Resource(it) },
            (1..5).map { indexLabel(listCard(id = 1, length = it), VnListSort.Length) },
        )

        val (a, b) = listOf(UiText.Plain("A"), UiText.Plain("B"))
        assertEquals(listOf(a, a, a, b), indexLabels(listOf(a, b), leadingItems = 2))
        assertEquals("without a card", emptyList<UiText>(), indexLabels(emptyList(), leadingItems = 2))
    }
}
