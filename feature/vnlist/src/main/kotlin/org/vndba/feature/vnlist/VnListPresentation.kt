@file:Suppress("TooManyFunctions") // One small pure function per text of the screen.

package org.vndba.feature.vnlist

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.vndba.core.common.formatInteger
import org.vndba.data.preferences.model.TitlesLanguage
import org.vndba.data.preferences.model.UserPreferences
import org.vndba.data.preferences.model.blursImage
import org.vndba.data.vnlist.model.TextFilter
import org.vndba.data.vnlist.model.VnLabel
import org.vndba.data.vnlist.model.VnListCard
import org.vndba.data.vnlist.model.VnListCriteria
import org.vndba.data.vnlist.model.VnListSort
import org.vndba.data.vnlist.model.applyCriteria
import org.vndba.data.vnlist.model.filterByText
import org.vndba.domain.designsystem.card.LabelTone
import org.vndba.domain.designsystem.card.VnCardLabelUi
import org.vndba.domain.designsystem.card.VnCardUi
import org.vndba.domain.designsystem.message.UiText
import org.vndba.domain.vnformatting.nameText
import org.vndba.domain.vnformatting.toUi
import org.vndba.domain.vnformatting.voteText
import org.vndba.domain.vnformatting.voteUi
import org.vndba.domain.vnformatting.yearText
import org.vndba.support.vndbmodel.LabelId
import org.vndba.support.vndbmodel.LengthBand
import org.vndba.support.vndbmodel.VnId
import java.util.Locale

/** A rating of VNDB is ten times what the app shows. */
private const val RAW_PER_POINT = 10

/** The cards with their texts, which depend neither on the selection nor on the typed text. */
internal class PreparedList(
    val cards: List<VnListCard>,
    val uiById: Map<VnId, VnCardUi>,
    val customLabels: List<VnLabel>,
    val titlesLanguage: TitlesLanguage,
)

/** The cards that the filters keep, in the order of the sort. [criteria] holds only what applies to this list. */
internal class SortedList(
    val prepared: PreparedList,
    val criteria: VnListCriteria,
    val cards: List<VnListCard>,
)

/** What the list and its panel show. [total] is the number of entries before the filters and the text. */
internal class ShownList(
    val total: Int,
    val cards: ImmutableList<VnCardUi>,
    val labels: List<UiText>,
    val selectionKey: String,
    val panel: VnListPanelUi,
)

internal fun prepareList(
    cards: List<VnListCard>,
    labels: List<VnLabel>,
    preferences: UserPreferences,
): PreparedList {
    val names = labels.associate { it.id to it.label }
    return PreparedList(
        cards = cards,
        uiById = cards.associate { it.id to cardUi(it, names, preferences) },
        customLabels = labels.filter { it.id is LabelId.Custom }.sortedBy { it.id.id },
        titlesLanguage = preferences.titlesLanguage,
    )
}

/** A label that VNDB no longer returns is ignored: it neither filters nor counts. */
internal fun sortList(
    prepared: PreparedList,
    stored: VnListCriteria,
): SortedList {
    val known = prepared.customLabels.mapTo(mutableSetOf()) { it.id.id }
    val criteria =
        stored.copy(
            sort = stored.sort.inLanguage(prepared.titlesLanguage),
            customLabelIds = stored.customLabelIds intersect known,
        )
    return SortedList(prepared, criteria, prepared.cards.applyCriteria(criteria))
}

internal fun showList(
    sorted: SortedList,
    text: String,
): ShownList {
    val cards = sorted.cards.filterByText(TextFilter.of(text))
    return ShownList(
        total = sorted.prepared.cards.size,
        cards = cards.map { sorted.prepared.uiById.getValue(it.id) }.toImmutableList(),
        labels = cards.map { indexLabel(it, sorted.criteria.sort) },
        selectionKey = "${sorted.criteria}|${text.trim()}",
        panel = panelUi(sorted.criteria, sorted.prepared.customLabels, count = cards.size),
    )
}

private fun VnListSort.inLanguage(language: TitlesLanguage): VnListSort =
    when (this) {
        VnListSort.TitleRomanized, VnListSort.TitleOriginal -> {
            if (language == TitlesLanguage.Original) VnListSort.TitleOriginal else VnListSort.TitleRomanized
        }

        else -> {
            this
        }
    }

internal fun cardUi(
    card: VnListCard,
    names: Map<LabelId, String>,
    preferences: UserPreferences,
): VnCardUi {
    val titles = card.displayTitles
    val date = card.released?.yearText()
    val builtInLabels = card.labels.filterIsInstance<LabelId.BuiltIn>().map { it.toUi() }
    val customLabels = card.labels.filterIsInstance<LabelId.Custom>().mapNotNull { customLabelUi(names[it]) }
    val image = card.image
    return VnCardUi(
        id = card.id.toString(),
        title = if (preferences.titlesLanguage == TitlesLanguage.Original) titles.original else titles.romanized,
        info = infoText(date, card.lengthBand?.nameAndHoursText()),
        compactInfo = infoText(date, card.lengthBand?.nameText()),
        coverUrl = image?.thumbnail,
        isCoverBlurred = image != null && preferences.blursImage(image.sexual, image.violence),
        vote = card.vote?.let(::voteUi),
        labels = (builtInLabels + customLabels).toImmutableList(),
        compactLabels = builtInLabels.toImmutableList(),
    )
}

/** Null for a label that VNDB no longer returns. */
private fun customLabelUi(name: String?): VnCardLabelUi? =
    name?.let { VnCardLabelUi(UiText.Plain(it), LabelTone.Neutral) }

private fun infoText(
    date: UiText?,
    length: UiText?,
): UiText? =
    if (date == null || length == null) {
        date ?: length
    } else {
        UiText.Composed(R.string.vnlist_date_and_length, persistentListOf(date, length))
    }

private fun LengthBand.nameAndHoursText(): UiText =
    UiText.Resource(
        when (this) {
            LengthBand.VeryShort -> R.string.vnlist_length_1
            LengthBand.Short -> R.string.vnlist_length_2
            LengthBand.Medium -> R.string.vnlist_length_3
            LengthBand.Long -> R.string.vnlist_length_4
            LengthBand.VeryLong -> R.string.vnlist_length_5
        },
    )

private fun LengthBand.hoursText(): UiText =
    UiText.Resource(
        when (this) {
            LengthBand.VeryShort -> R.string.vnlist_index_length_1
            LengthBand.Short -> R.string.vnlist_index_length_2
            LengthBand.Medium -> R.string.vnlist_index_length_3
            LengthBand.Long -> R.string.vnlist_index_length_4
            LengthBand.VeryLong -> R.string.vnlist_index_length_5
        },
    )

/** What the bubble of the fast scroller shows for [card] while the list has the order [sort]. */
internal fun indexLabel(
    card: VnListCard,
    sort: VnListSort,
): UiText =
    when (sort) {
        VnListSort.Id -> {
            UiText.Plain(card.id.toString())
        }

        VnListSort.TitleRomanized -> {
            firstCharacter(card.displayTitles.romanized)
        }

        VnListSort.TitleOriginal -> {
            firstCharacter(card.displayTitles.original)
        }

        VnListSort.ReleaseDate -> {
            card.released?.yearText()
        }

        VnListSort.Length -> {
            card.lengthBand?.hoursText()
        }

        VnListSort.Popularity -> {
            card.votecount?.let { UiText.Plain(formatInteger(it)) }
        }

        VnListSort.Rating -> {
            card.rating?.let { UiText.Plain(ratingText(it)) }
        }

        VnListSort.Status -> {
            card.status
                ?.label
                ?.toUi()
                ?.text
        }

        VnListSort.Vote -> {
            card.vote?.let { UiText.Plain(voteText(it)) }
        }
    } ?: UiText.Resource(R.string.vnlist_index_no_value)

private fun ratingText(rating: Double): String = String.format(Locale.ENGLISH, "%.1f", rating / RAW_PER_POINT)

/** The first code point: a character outside the basic plane is two `Char`. */
private fun firstCharacter(title: String): UiText? =
    title
        .takeIf { it.isNotEmpty() }
        ?.let { UiText.Plain(it.substring(0, it.offsetByCodePoints(0, 1)).uppercase(Locale.ROOT)) }

/** The [leadingItems] above the cards repeat the label of the first card, so that the indices match the list. */
internal fun indexLabels(
    cardLabels: List<UiText>,
    leadingItems: Int,
): ImmutableList<UiText> {
    val first = cardLabels.firstOrNull() ?: return persistentListOf()
    return (List(leadingItems) { first } + cardLabels).toImmutableList()
}
