package org.vndba.domain.vnformatting

import org.junit.Assert.assertEquals
import org.junit.Test
import org.vndba.data.preferences.model.TitlesLanguage
import org.vndba.data.preferences.model.UserPreferences
import org.vndba.domain.designsystem.card.LabelTone
import org.vndba.domain.designsystem.card.VnCardUi
import org.vndba.domain.designsystem.message.UiText
import org.vndba.support.vndbmodel.DisplayTitles
import org.vndba.support.vndbmodel.LabelId
import org.vndba.support.vndbmodel.LengthBand
import org.vndba.support.vndbmodel.Released
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbmodel.VnImage

private val NAMES =
    mapOf(1 to "My playing", 2 to "My finished", 7 to "Voted", 12 to "Favourites").mapKeys { (id, _) -> LabelId.of(id) }

class VnCardsTest {
    @Suppress("LongParameterList") // One parameter per part of the card.
    private fun card(
        released: Released? = null,
        length: LengthBand? = null,
        image: VnImage? = null,
        vote: Int? = null,
        labelIds: List<Int> = emptyList(),
        preferences: UserPreferences = UserPreferences.Default,
        note: UiText? = null,
    ): VnCardUi =
        vnCardUi(
            id = VnId(17),
            titles = DisplayTitles(romanized = "Romanized", original = "Original"),
            released = released,
            lengthBand = length,
            image = image,
            vote = vote,
            labels = labelIds.map(LabelId::of),
            labelNames = NAMES,
            preferences = preferences,
            note = note,
        )

    private fun VnCardUi.infos() = info?.inEnglish() to compactInfo?.inEnglish()

    @Test
    fun theCard() {
        theInformation()
        theChips()
        theImageTheTitleAndTheVote()
    }

    private fun theInformation() {
        val dates =
            mapOf(
                Released.YearOnly(2004) to "2004",
                Released.YearAndMonth(2005, 4) to "2005",
                Released.FullDate(2006, 4, 28) to "2006",
                Released.Tba to "TBA",
                Released.Unrecognised("soon") to null,
                null to null,
            )
        // For each band, the length of the wide card, then the one of the compact card.
        val lengths =
            mapOf(
                LengthBand.VeryShort to (R.string.vnformatting_length_hours_1 to R.string.vnformatting_length_very_short),
                LengthBand.Short to (R.string.vnformatting_length_hours_2 to R.string.vnformatting_length_short),
                LengthBand.Medium to (R.string.vnformatting_length_hours_3 to R.string.vnformatting_length_medium),
                LengthBand.Long to (R.string.vnformatting_length_hours_4 to R.string.vnformatting_length_long),
                LengthBand.VeryLong to (R.string.vnformatting_length_hours_5 to R.string.vnformatting_length_very_long),
            )
        assertEquals(LengthBand.entries.toSet(), lengths.keys)
        val note = UiText.Plain("Unofficial")

        fun line(vararg parts: String?): String? = parts.filterNotNull().joinToString(DOT).ifEmpty { null }
        for ((released, date) in dates) {
            assertEquals("$released", date to date, card(released).infos())
            assertEquals("$released", line(date, "Unofficial") to line(date, "Unofficial"), card(released, note = note).infos())
            for ((band, ids) in lengths) {
                val (wide, compact) = ids.toList().map { UiText.Resource(it).inEnglish() }
                assertEquals("$released, $band", line(date, wide) to line(date, compact), card(released, band).infos())
                assertEquals(
                    "$released, $band, with a note",
                    line(date, wide, "Unofficial") to line(date, compact, "Unofficial"),
                    card(released, band, note = note).infos(),
                )
            }
        }
    }

    private fun theChips() {
        fun VnCardUi.chips() = labels.map { it.text.inEnglish() to it.tone }
        val card = card(labelIds = listOf(12, 7, 2, 0, 5))
        val builtIn = listOf("Finished" to LabelTone.Finished, "Wishlist" to LabelTone.Wishlist)
        assertEquals(builtIn + ("Favourites" to LabelTone.Neutral), card.chips())
        assertEquals(builtIn, card.compactLabels.map { it.text.inEnglish() to it.tone })

        val everyBuiltIn = card(labelIds = listOf(1, 3, 4, 6))
        assertEquals(
            listOf(LabelTone.Playing, LabelTone.Stalled, LabelTone.Dropped, LabelTone.Neutral),
            everyBuiltIn.labels.map { it.tone },
        )
        assertEquals("the blacklist is not a custom label", everyBuiltIn.labels, everyBuiltIn.compactLabels)

        assertEquals("a label without a name", emptyList<Any>(), card(labelIds = listOf(13)).labels)
    }

    private fun theImageTheTitleAndTheVote() {
        val image =
            VnImage(
                id = "cv1",
                url = "full",
                thumbnail = "small",
                size = null,
                thumbnailSize = null,
                sexual = 2.0,
                violence = 0.0,
                votecount = 1,
            )
        val blurred = card(image = image, vote = 87)
        assertEquals("v17", blurred.id)
        assertEquals("Romanized", blurred.title)
        assertEquals("small" to true, blurred.coverUrl to blurred.isCoverBlurred)
        assertEquals("8.7", blurred.vote?.text)
        assertEquals("small" to false, card(image = image.copy(sexual = 0.0)).let { it.coverUrl to it.isCoverBlurred })

        val bare = card(preferences = UserPreferences.Default.copy(titlesLanguage = TitlesLanguage.Original))
        assertEquals("Original", bare.title)
        assertEquals(null to false, bare.coverUrl to bare.isCoverBlurred)
        assertEquals(null, bare.vote)
    }

    private companion object {
        const val DOT = "\u00A0\u2022\u00A0"
    }
}
