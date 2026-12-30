package org.vndba.domain.designsystem.card

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.vndba.domain.designsystem.R
import org.vndba.domain.designsystem.message.UiText

class VnLabelsTest {
    @Test
    fun theSixLabelsHaveATextAndATone() {
        val labels =
            listOf(
                VnCardLabelUi(1, UiText.Resource(R.string.ds_label_playing), LabelTone.Playing),
                VnCardLabelUi(2, UiText.Resource(R.string.ds_label_finished), LabelTone.Finished),
                VnCardLabelUi(3, UiText.Resource(R.string.ds_label_stalled), LabelTone.Stalled),
                VnCardLabelUi(4, UiText.Resource(R.string.ds_label_dropped), LabelTone.Dropped),
                VnCardLabelUi(5, UiText.Resource(R.string.ds_label_wishlist), LabelTone.Wishlist),
                VnCardLabelUi(6, UiText.Resource(R.string.ds_label_blacklist), LabelTone.Neutral),
            )
        assertEquals(labels, (1..6).map(::builtInLabel))
        for (id in listOf(0, 7, 8, 9, 10, -1)) assertNull("$id", builtInLabel(id))
    }

    @Test
    fun theFiveBandsHaveAName() {
        val names =
            listOf(
                R.string.ds_length_name_1,
                R.string.ds_length_name_2,
                R.string.ds_length_name_3,
                R.string.ds_length_name_4,
                R.string.ds_length_name_5,
            )
        assertEquals(names.map { UiText.Resource(it) }, (1..5).map(::lengthName))
        for (band in listOf(null, 0, 6)) assertNull("$band", lengthName(band))
    }
}
