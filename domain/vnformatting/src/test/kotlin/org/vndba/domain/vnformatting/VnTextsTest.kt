package org.vndba.domain.vnformatting

import org.junit.Assert.assertEquals
import org.junit.Test
import org.vndba.domain.designsystem.card.LabelTone
import org.vndba.support.vndbmodel.LabelId
import org.vndba.support.vndbmodel.LengthBand
import org.vndba.support.vndbmodel.Released

class VnTextsTest {
    @Test
    fun theSixLabelsHaveATextAndATone() {
        val labels =
            listOf(
                "Playing" to LabelTone.Playing,
                "Finished" to LabelTone.Finished,
                "Stalled" to LabelTone.Stalled,
                "Dropped" to LabelTone.Dropped,
                "Wishlist" to LabelTone.Wishlist,
                "Blacklist" to LabelTone.Neutral,
            )
        assertEquals(
            labels,
            LabelId.BuiltIn.entries
                .map { it.toUi() }
                .map { it.text.inEnglish() to it.tone },
        )
    }

    @Test
    fun theFiveBandsHaveAName() {
        val names = listOf("Very\u00A0short", "Short", "Medium", "Long", "Very\u00A0long")
        assertEquals(names, LengthBand.entries.map { it.nameText().inEnglish() })
    }

    @Test
    fun aReleaseDateShowsItsYear() {
        val dates =
            mapOf(
                Released.YearOnly(2004) to "2004",
                Released.YearAndMonth(2005, 4) to "2005",
                Released.FullDate(2006, 4, 28) to "2006",
                Released.Tba to "TBA",
                Released.Unrecognised("soon") to null,
            )
        for ((released, text) in dates) assertEquals("$released", text, released.yearText()?.inEnglish())
    }
}
