package org.vndba.domain.vnformatting

import kotlinx.collections.immutable.toImmutableList
import org.vndba.data.preferences.model.TitlesLanguage
import org.vndba.data.preferences.model.UserPreferences
import org.vndba.data.preferences.model.blursImage
import org.vndba.domain.designsystem.card.LabelTone
import org.vndba.domain.designsystem.card.VnCardLabelUi
import org.vndba.domain.designsystem.card.VnCardUi
import org.vndba.domain.designsystem.message.UiText
import org.vndba.support.vndbmodel.DisplayTitles
import org.vndba.support.vndbmodel.LabelId
import org.vndba.support.vndbmodel.LengthBand
import org.vndba.support.vndbmodel.Released
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbmodel.VnImage

/**
 * The card of a visual novel, the same on every screen. [vote] and [labels] are those of the entry of the user, null
 * and empty when the visual novel is not in the list. [note] ends the information line.
 */
@Suppress("LongParameterList") // The contract of lot L9, block 10.
fun vnCardUi(
    id: VnId,
    titles: DisplayTitles,
    released: Released?,
    lengthBand: LengthBand?,
    image: VnImage?,
    vote: Int?,
    labels: List<LabelId>,
    labelNames: Map<LabelId, String>,
    preferences: UserPreferences,
    note: UiText? = null,
): VnCardUi {
    val date = released?.yearText()
    val builtInLabels = labels.filterIsInstance<LabelId.BuiltIn>().map { it.toUi() }
    val customLabels = labels.filterIsInstance<LabelId.Custom>().mapNotNull { customLabelUi(labelNames[it]) }
    return VnCardUi(
        id = id.toString(),
        title = if (preferences.titlesLanguage == TitlesLanguage.Original) titles.original else titles.romanized,
        info = dotted(listOfNotNull(date, lengthBand?.nameAndHoursText(), note)),
        compactInfo = dotted(listOfNotNull(date, lengthBand?.nameText(), note)),
        coverUrl = image?.thumbnail,
        isCoverBlurred = image != null && preferences.blursImage(image.sexual, image.violence),
        vote = vote?.let(::voteUi),
        labels = (builtInLabels + customLabels).toImmutableList(),
        compactLabels = builtInLabels.toImmutableList(),
    )
}

/** Null for a label that VNDB no longer returns. */
private fun customLabelUi(name: String?): VnCardLabelUi? =
    name?.let { VnCardLabelUi(UiText.Plain(it), LabelTone.Neutral) }

private fun LengthBand.nameAndHoursText(): UiText =
    UiText.Resource(
        when (this) {
            LengthBand.VeryShort -> R.string.vnformatting_length_hours_1
            LengthBand.Short -> R.string.vnformatting_length_hours_2
            LengthBand.Medium -> R.string.vnformatting_length_hours_3
            LengthBand.Long -> R.string.vnformatting_length_hours_4
            LengthBand.VeryLong -> R.string.vnformatting_length_hours_5
        },
    )
