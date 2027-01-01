package org.vndba.feature.vnlist

import org.junit.Assert.assertEquals
import org.junit.Test
import org.vndba.data.vnlist.model.VnListSort
import org.vndba.domain.designsystem.message.UiText
import org.vndba.support.vndbmodel.Released
import org.vndba.domain.vnformatting.R as FormattingR

class VnListPresentationTest {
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
