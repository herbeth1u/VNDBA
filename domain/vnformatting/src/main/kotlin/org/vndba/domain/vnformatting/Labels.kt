package org.vndba.domain.vnformatting

import org.vndba.domain.designsystem.card.LabelTone
import org.vndba.domain.designsystem.card.VnCardLabelUi
import org.vndba.domain.designsystem.message.UiText
import org.vndba.support.vndbmodel.LabelId

fun LabelId.BuiltIn.toUi(): VnCardLabelUi =
    when (this) {
        LabelId.BuiltIn.Playing -> label(R.string.vnformatting_label_playing, LabelTone.Playing)
        LabelId.BuiltIn.Finished -> label(R.string.vnformatting_label_finished, LabelTone.Finished)
        LabelId.BuiltIn.Stalled -> label(R.string.vnformatting_label_stalled, LabelTone.Stalled)
        LabelId.BuiltIn.Dropped -> label(R.string.vnformatting_label_dropped, LabelTone.Dropped)
        LabelId.BuiltIn.Wishlist -> label(R.string.vnformatting_label_wishlist, LabelTone.Wishlist)
        LabelId.BuiltIn.Blacklist -> label(R.string.vnformatting_label_blacklist, LabelTone.Neutral)
    }

private fun label(
    textId: Int,
    tone: LabelTone,
) = VnCardLabelUi(UiText.Resource(textId), tone)
