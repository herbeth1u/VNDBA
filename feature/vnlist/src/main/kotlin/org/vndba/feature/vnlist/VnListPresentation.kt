@file:Suppress("TooManyFunctions") // One small pure function per text of the screen.

package org.vndba.feature.vnlist

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet
import org.vndba.data.preferences.model.TitlesLanguage
import org.vndba.data.preferences.model.UserPreferences
import org.vndba.data.preferences.model.blursImage
import org.vndba.data.vnlist.model.TextFilter
import org.vndba.data.vnlist.model.VnLabel
import org.vndba.data.vnlist.model.VnListCard
import org.vndba.data.vnlist.model.VnListCriteria
import org.vndba.data.vnlist.model.VnListSort
import org.vndba.data.vnlist.model.VnListStatus
import org.vndba.data.vnlist.model.VoteSelection
import org.vndba.data.vnlist.model.WishlistGroup
import org.vndba.data.vnlist.model.applyCriteria
import org.vndba.data.vnlist.model.filterByText
import org.vndba.data.vnlist.model.voteChip
import org.vndba.domain.designsystem.card.LabelTone
import org.vndba.domain.designsystem.card.VnCardLabelUi
import org.vndba.domain.designsystem.card.VnCardUi
import org.vndba.domain.designsystem.card.VnCardVoteUi
import org.vndba.domain.designsystem.card.VoteTone
import org.vndba.domain.designsystem.message.UiText
import org.vndba.support.vndbmodel.Released
import org.vndba.support.vndbmodel.VnId
import java.text.NumberFormat
import java.util.Locale

private const val HIGHEST_VOTE = 10

/** The numbers of the vote chips of the panel, in their order. */
internal val VoteChipNumbers: ImmutableList<Int> = (1..HIGHEST_VOTE).toImmutableList()

/** The ids from here are the custom labels of the user (`API-PIT-27`). */
private const val CUSTOM_LABEL_FIRST_ID = 10

/** Lower bounds, in raw votes, of the amber and of the green badge. */
private const val VOTE_MEDIUM_FROM = 40
private const val VOTE_HIGH_FROM = 70

/** A raw vote and a rating of VNDB are ten times what the app shows. */
private const val RAW_PER_POINT = 10

/** A term of VNDB, not translated. */
private const val TO_BE_ANNOUNCED = "TBA"

/** The label of the fast scroller for a card without a value. */
private const val NO_VALUE = "–"

/** The texts of the length bands 1 to 5, for the wide card and for the compact one, without and with a date. */
private val LengthTexts =
    listOf(
        R.string.vnlist_length_1,
        R.string.vnlist_length_2,
        R.string.vnlist_length_3,
        R.string.vnlist_length_4,
        R.string.vnlist_length_5,
    )
private val DateLengthTexts =
    listOf(
        R.string.vnlist_date_length_1,
        R.string.vnlist_date_length_2,
        R.string.vnlist_date_length_3,
        R.string.vnlist_date_length_4,
        R.string.vnlist_date_length_5,
    )
private val LengthNames =
    listOf(
        R.string.vnlist_length_name_1,
        R.string.vnlist_length_name_2,
        R.string.vnlist_length_name_3,
        R.string.vnlist_length_name_4,
        R.string.vnlist_length_name_5,
    )
private val DateLengthNames =
    listOf(
        R.string.vnlist_date_length_name_1,
        R.string.vnlist_date_length_name_2,
        R.string.vnlist_date_length_name_3,
        R.string.vnlist_date_length_name_4,
        R.string.vnlist_date_length_name_5,
    )

/** The bubble of the fast scroller for the length bands 1 to 5. */
private val LengthIndexLabels = listOf("< 2 h", "2 - 10 h", "10 - 30 h", "30 - 50 h", "> 50 h")

/** The labels 1 to 6, which are the same for every user (`API-PIT-26`). */
private val BuiltInLabels: Map<Int, VnCardLabelUi> =
    listOf(
        builtIn(VnListStatus.Playing.labelId, R.string.vnlist_label_playing, LabelTone.Playing),
        builtIn(VnListStatus.Finished.labelId, R.string.vnlist_label_finished, LabelTone.Finished),
        builtIn(VnListStatus.Stalled.labelId, R.string.vnlist_label_stalled, LabelTone.Stalled),
        builtIn(VnListStatus.Dropped.labelId, R.string.vnlist_label_dropped, LabelTone.Dropped),
        builtIn(WishlistGroup.Wishlist.labelId, R.string.vnlist_label_wishlist, LabelTone.Wishlist),
        builtIn(WishlistGroup.Blacklist.labelId, R.string.vnlist_label_blacklist, LabelTone.Neutral),
    ).associateBy { it.id }

private fun builtIn(
    id: Int,
    textId: Int,
    tone: LabelTone,
) = VnCardLabelUi(id, UiText.Resource(textId), tone)

/** The label of a chip of the panel, the same as on a card. */
internal fun VnListStatus.label(): VnCardLabelUi = BuiltInLabels.getValue(labelId)

internal fun WishlistGroup.label(): VnCardLabelUi = BuiltInLabels.getValue(labelId)

/** The cards with their texts, which depend neither on the selection nor on the typed text. */
internal class PreparedList(
    val cards: List<VnListCard>,
    val uiById: Map<VnId, VnCardUi>,
    val customLabels: List<VnLabel>,
    val titlesLanguage: TitlesLanguage,
    val names: Map<Int, String>,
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
    val labels: List<String>,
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
        customLabels = labels.filter { it.id >= CUSTOM_LABEL_FIRST_ID }.sortedBy { it.id },
        titlesLanguage = preferences.titlesLanguage,
        names = names,
    )
}

/** A label that VNDB no longer returns is ignored: it neither filters nor counts. */
internal fun sortList(
    prepared: PreparedList,
    stored: VnListCriteria,
): SortedList {
    val known = prepared.customLabels.mapTo(mutableSetOf()) { it.id }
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
        labels = cards.map { indexLabel(it, sorted.criteria.sort, sorted.prepared.names) },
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
    names: Map<Int, String>,
    preferences: UserPreferences,
): VnCardUi {
    val titles = card.displayTitles
    val date = dateText(card.released)
    val labels = card.labelIds.sorted().mapNotNull { labelUi(it, names) }
    val image = card.image
    return VnCardUi(
        id = card.id.toString(),
        title = if (preferences.titlesLanguage == TitlesLanguage.Original) titles.original else titles.romanized,
        info = infoText(date, card.lengthBand, DateLengthTexts, LengthTexts),
        compactInfo = infoText(date, card.lengthBand, DateLengthNames, LengthNames),
        coverUrl = image?.thumbnail,
        isCoverBlurred = image != null && preferences.blursImage(image.sexual, image.violence),
        vote = card.vote?.let { VnCardVoteUi(voteText(it), voteTone(it)) },
        labels = labels.toImmutableList(),
        compactLabels = labels.filter { it.id < CUSTOM_LABEL_FIRST_ID }.toImmutableList(),
    )
}

/** Null for the labels 0, 7, 8 and 9, which the app does not show, and for a custom label without a name. */
private fun labelUi(
    id: Int,
    names: Map<Int, String>,
): VnCardLabelUi? =
    if (id < CUSTOM_LABEL_FIRST_ID) {
        BuiltInLabels[id]
    } else {
        names[id]?.let { VnCardLabelUi(id, UiText.Plain(it), LabelTone.Neutral) }
    }

/** The year or "TBA", or null when the date is unknown. */
private fun dateText(released: Released?): String? =
    when (released) {
        null, is Released.Unrecognised -> null
        Released.Tba -> TO_BE_ANNOUNCED
        is Released.YearOnly -> released.year.toString()
        is Released.YearAndMonth -> released.year.toString()
        is Released.FullDate -> released.year.toString()
    }

private fun infoText(
    date: String?,
    band: Int?,
    datedTexts: List<Int>,
    texts: List<Int>,
): UiText? {
    val index = band?.minus(1)
    return when {
        index == null -> date?.let(UiText::Plain)
        date == null -> UiText.Resource(texts[index])
        else -> UiText.Resource(datedTexts[index], persistentListOf(date))
    }
}

/** 100 gives "10" and 87 gives "8.7". */
internal fun voteText(raw: Int): String {
    val decimal = raw % RAW_PER_POINT
    return if (decimal == 0) "${raw / RAW_PER_POINT}" else "${raw / RAW_PER_POINT}.$decimal"
}

private fun voteTone(raw: Int): VoteTone =
    when {
        raw < VOTE_MEDIUM_FROM -> VoteTone.Low
        raw < VOTE_HIGH_FROM -> VoteTone.Medium
        else -> VoteTone.High
    }

/** What the bubble of the fast scroller shows for [card] while the list has the order [sort]. */
internal fun indexLabel(
    card: VnListCard,
    sort: VnListSort,
    names: Map<Int, String>,
): String =
    when (sort) {
        VnListSort.Id -> card.id.toString()
        VnListSort.TitleRomanized -> firstCharacter(card.displayTitles.romanized)
        VnListSort.TitleOriginal -> firstCharacter(card.displayTitles.original)
        VnListSort.ReleaseDate -> dateText(card.released)
        VnListSort.Length -> card.lengthBand?.let { LengthIndexLabels[it - 1] }
        VnListSort.Popularity -> card.votecount?.let(::numberText)
        VnListSort.Rating -> card.rating?.let { String.format(Locale.ENGLISH, "%.1f", it / RAW_PER_POINT) }
        VnListSort.Status -> card.statusKey?.let(names::get)
        VnListSort.Vote -> card.vote?.let(::voteText)
    } ?: NO_VALUE

/** The first code point: a character outside the basic plane is two `Char`. */
private fun firstCharacter(title: String): String? =
    title
        .takeIf { it.isNotEmpty() }
        ?.let { it.substring(0, it.offsetByCodePoints(0, 1)).uppercase(Locale.ROOT) }

/** The [leadingItems] above the cards repeat the label of the first card, so that the indices match the list. */
internal fun indexLabels(
    cardLabels: List<String>,
    leadingItems: Int,
): ImmutableList<String> {
    val first = cardLabels.firstOrNull() ?: return persistentListOf()
    return (List(leadingItems) { first } + cardLabels).toImmutableList()
}

private fun numberText(number: Int): String = NumberFormat.getIntegerInstance(Locale.ENGLISH).format(number)

private fun panelUi(
    criteria: VnListCriteria,
    customLabels: List<VnLabel>,
    count: Int,
): VnListPanelUi {
    val countNumber = numberText(count)
    return VnListPanelUi(
        countNumber = countNumber,
        count = UiText.Plural(R.plurals.vnlist_found, quantity = count, args = persistentListOf(countNumber)),
        activeFilters = activeFiltersText(criteria),
        sort = criteria.sort.option(),
        direction = criteria.direction,
        status = criteria.status,
        wishlist = criteria.wishlist,
        isAnyVoteSelected = VoteSelection.AnyVote in criteria.votes,
        isNoVoteSelected = VoteSelection.NoVote in criteria.votes,
        voteNumbers = VoteChipNumbers.filter { voteChip(it) in criteria.votes }.toImmutableSet(),
        customLabels =
            customLabels
                .map { VnListLabelUi(it.id, it.label, isSelected = it.id in criteria.customLabelIds) }
                .toImmutableList(),
    )
}

private fun activeFiltersText(criteria: VnListCriteria): UiText? {
    val count =
        listOfNotNull(criteria.status, criteria.wishlist).size + criteria.votes.size + criteria.customLabelIds.size
    return if (count == 0) {
        null
    } else {
        UiText.Plural(R.plurals.vnlist_active_filters, quantity = count, args = persistentListOf(numberText(count)))
    }
}

private fun VnListSort.option(): VnListSortOption =
    when (this) {
        VnListSort.Id -> VnListSortOption.Id
        VnListSort.TitleRomanized, VnListSort.TitleOriginal -> VnListSortOption.Title
        VnListSort.ReleaseDate -> VnListSortOption.ReleaseDate
        VnListSort.Length -> VnListSortOption.Length
        VnListSort.Popularity -> VnListSortOption.Popularity
        VnListSort.Rating -> VnListSortOption.Rating
        VnListSort.Status -> VnListSortOption.Status
        VnListSort.Vote -> VnListSortOption.Vote
    }

/** The language of the titles is not stored: [sortList] applies the preference. */
private fun VnListSortOption.stored(): VnListSort =
    when (this) {
        VnListSortOption.Id -> VnListSort.Id
        VnListSortOption.Title -> VnListSort.TitleRomanized
        VnListSortOption.ReleaseDate -> VnListSort.ReleaseDate
        VnListSortOption.Length -> VnListSort.Length
        VnListSortOption.Popularity -> VnListSort.Popularity
        VnListSortOption.Rating -> VnListSort.Rating
        VnListSortOption.Status -> VnListSort.Status
        VnListSortOption.Vote -> VnListSort.Vote
    }

/** The criteria to store after [action]. A new sort keeps the direction. */
internal fun VnListCriteria.after(action: VnListPanelAction): VnListCriteria =
    when (action) {
        is VnListPanelAction.SelectSort -> copy(sort = action.sort.stored())
        is VnListPanelAction.SelectDirection -> copy(direction = action.direction)
        is VnListPanelAction.ToggleStatus -> copy(status = action.status.takeIf { it != status })
        is VnListPanelAction.ToggleWishlist -> copy(wishlist = action.wishlist.takeIf { it != wishlist })
        VnListPanelAction.ToggleAnyVote -> copy(votes = votes.toggled(VoteSelection.AnyVote))
        VnListPanelAction.ToggleNoVote -> copy(votes = votes.toggled(VoteSelection.NoVote))
        is VnListPanelAction.ToggleVote -> copy(votes = votes.toggled(voteChip(action.number)))
        is VnListPanelAction.ToggleLabel -> copy(customLabelIds = customLabelIds.toggled(action.id))
        VnListPanelAction.ClearFilters -> withoutFilters()
    }

private fun <T> Set<T>.toggled(value: T): Set<T> = if (value in this) this - value else this + value
