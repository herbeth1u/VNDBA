package org.vndba.domain.designsystem.card

import androidx.annotation.StringRes
import org.vndba.domain.designsystem.R
import org.vndba.domain.designsystem.message.UiText

@Suppress("MagicNumber") // The ids of VNDB.
private val BuiltInLabels: Map<Int, VnCardLabelUi> =
    listOf(
        label(id = 1, R.string.ds_label_playing, LabelTone.Playing),
        label(id = 2, R.string.ds_label_finished, LabelTone.Finished),
        label(id = 3, R.string.ds_label_stalled, LabelTone.Stalled),
        label(id = 4, R.string.ds_label_dropped, LabelTone.Dropped),
        label(id = 5, R.string.ds_label_wishlist, LabelTone.Wishlist),
        label(id = 6, R.string.ds_label_blacklist, LabelTone.Neutral),
    ).associateBy { it.id }

private fun label(
    id: Int,
    @StringRes textId: Int,
    tone: LabelTone,
) = VnCardLabelUi(id, UiText.Resource(textId), tone)

/** The label 1 to 6, which is the same for every user (`API-PIT-26`). Null for every other id. */
fun builtInLabel(id: Int): VnCardLabelUi? = BuiltInLabels[id]
