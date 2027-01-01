@file:Suppress("TooManyFunctions") // One small function per text of the page.

package org.vndba.feature.vndetails

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet
import org.vndba.core.common.formatInteger
import org.vndba.data.preferences.model.TitlesLanguage
import org.vndba.data.preferences.model.UserPreferences
import org.vndba.data.preferences.model.blursImage
import org.vndba.data.session.model.Session
import org.vndba.data.vndetails.model.DevStatus
import org.vndba.data.vndetails.model.VnDetails
import org.vndba.data.vndetails.model.VnSummary
import org.vndba.data.vnlist.model.VnLabel
import org.vndba.data.vnlist.model.VnListEntry
import org.vndba.data.vnlist.model.VnListStatus
import org.vndba.data.vnlist.model.WishlistGroup
import org.vndba.domain.descriptionparser.DescriptionPart
import org.vndba.domain.descriptionparser.DescriptionStyle
import org.vndba.domain.designsystem.gallery.GalleryImageUi
import org.vndba.domain.designsystem.message.UiText
import org.vndba.domain.designsystem.page.LinkUi
import org.vndba.domain.designsystem.text.FormattedTextUi
import org.vndba.domain.designsystem.text.TextPassageUi
import org.vndba.domain.designsystem.text.TextRunUi
import org.vndba.domain.designsystem.text.TextStyleUi
import org.vndba.domain.designsystem.vote.VoteTone
import org.vndba.domain.vnformatting.nameText
import org.vndba.domain.vnformatting.toUi
import org.vndba.domain.vnformatting.voteTone
import org.vndba.domain.vnformatting.voteUi
import org.vndba.domain.vnformatting.yearText
import org.vndba.support.vndbmodel.ExtLink
import org.vndba.support.vndbmodel.ImageSize
import org.vndba.support.vndbmodel.LabelId
import org.vndba.support.vndbmodel.Released
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbmodel.toRaw
import java.util.Locale
import kotlin.math.roundToInt

private const val MINUTES_PER_HOUR = 60

/** The shown vote has two decimals: VNDB gives a rating from 10 to 100. */
private const val HUNDREDTHS_PER_RATING = 10
private const val HUNDREDTHS_PER_POINT = 100.0
private const val HIGHEST_RATING = 100.0

/** The number of votes for 1 % of popularity (`API-PIT-19`). */
private const val VOTES_PER_PERCENT = 150.0
private const val HIGHEST_PERCENT = 100.0

/** Lower bounds, in percents, of the medium and of the high tone. */
private const val POPULARITY_MEDIUM_FROM = 1
private const val POPULARITY_HIGH_FROM = 10

private const val COVER_RATIO = 2f / 3f
private const val SCREENSHOT_RATIO = 16f / 9f

private const val HIGHEST_VOTE = 10
private const val RAW_PER_POINT = 10

private val WEB_ADDRESS = Regex("https?://(?:[^/?#@]*@)?([^/?#:]*).*", RegexOption.IGNORE_CASE)

/** What the stored details give to the page. */
internal data class PageContent(
    val images: ImmutableList<GalleryImageUi>,
    val summary: VnDetailsSummaryUi,
)

/** [description] is the one of [details], parsed. */
internal fun pageOf(
    id: VnId,
    details: VnDetails,
    description: List<DescriptionPart>,
    preferences: UserPreferences,
): PageContent =
    PageContent(
        images = imagesOf(id, details, preferences),
        summary = summaryOf(details, description, isOriginal = preferences.titlesLanguage == TitlesLanguage.Original),
    )

private fun imagesOf(
    id: VnId,
    details: VnDetails,
    preferences: UserPreferences,
): ImmutableList<GalleryImageUi> {
    val images = mutableListOf<GalleryImageUi>()

    fun add(
        url: String,
        description: UiText,
        aspectRatio: Float,
        isHidden: Boolean,
    ) {
        images += GalleryImageUi(url, "$id-${images.size + 1}.jpg", description, aspectRatio, isHidden)
    }

    details.summary.image?.let { cover ->
        cover.url?.let { url ->
            add(
                url = url,
                description = UiText.Resource(R.string.vndetails_cover),
                aspectRatio = ratioOf(cover.size, default = COVER_RATIO),
                isHidden = preferences.blursImage(cover.sexual, cover.violence),
            )
        }
    }
    details.screenshots.filter { it.url != null }.forEachIndexed { index, screenshot ->
        add(
            url = screenshot.url.orEmpty(),
            description = UiText.Resource(R.string.vndetails_screenshot, persistentListOf(formatInteger(index + 1))),
            aspectRatio = ratioOf(screenshot.size, default = SCREENSHOT_RATIO),
            isHidden = preferences.blursImage(screenshot.sexual, screenshot.violence),
        )
    }
    return images.toImmutableList()
}

private fun ratioOf(
    size: ImageSize?,
    default: Float,
): Float = if (size != null && size.width > 0 && size.height > 0) size.width.toFloat() / size.height else default

private fun summaryOf(
    details: VnDetails,
    description: List<DescriptionPart>,
    isOriginal: Boolean,
): VnDetailsSummaryUi {
    val summary = details.summary
    val titles = summary.displayTitles
    val title = if (isOriginal) titles.original else titles.romanized
    val otherTitle = if (isOriginal) titles.romanized else titles.original
    return VnDetailsSummaryUi(
        title = title,
        otherTitles =
            (listOf(otherTitle) + summary.titles.map { it.title })
                .filter { it != title }
                .distinct()
                .joined(separator = " • "),
        aliases = summary.aliases.joined()?.let { UiText.Resource(R.string.vndetails_aliases, persistentListOf(it)) },
        developers =
            summary.developers
                .map { if (isOriginal) it.original ?: it.name else it.name }
                .joined()
                ?.let { UiText.Resource(R.string.vndetails_developers, persistentListOf(it)) },
        tiles =
            persistentListOf(
                releaseTile(summary),
                lengthTile(summary),
                votesTile(summary),
                popularityTile(summary),
            ),
        description = descriptionUi(description),
        platforms = summary.platforms.map { it.toUi() }.toImmutableList(),
        languages = summary.languages.map { it.toUi() }.toImmutableList(),
        links = linksOf(details.extlinks),
    )
}

/** The texts between two spoilers are one passage, and each spoiler is another one. Null without a part. */
internal fun descriptionUi(parts: List<DescriptionPart>): FormattedTextUi? {
    val passages = mutableListOf<TextPassageUi>()
    val runs = mutableListOf<TextRunUi>()

    fun endPassage() {
        if (runs.isNotEmpty()) passages += TextPassageUi(runs.toImmutableList())
        runs.clear()
    }
    for (part in parts) {
        when (part) {
            is DescriptionPart.Text -> {
                runs += part.toRun()
            }

            is DescriptionPart.Spoiler -> {
                endPassage()
                passages += TextPassageUi(part.texts.map { it.toRun() }.toImmutableList(), isSpoiler = true)
            }
        }
    }
    endPassage()
    return if (passages.isEmpty()) null else FormattedTextUi(passages.toImmutableList())
}

private fun DescriptionPart.Text.toRun() = TextRunUi(text, styles.map { it.toUi() }.toImmutableSet(), link)

private fun DescriptionStyle.toUi(): TextStyleUi =
    when (this) {
        DescriptionStyle.Bold -> TextStyleUi.Bold
        DescriptionStyle.Italic -> TextStyleUi.Italic
        DescriptionStyle.Underline -> TextStyleUi.Underline
        DescriptionStyle.Strikethrough -> TextStyleUi.Strikethrough
        DescriptionStyle.Quote -> TextStyleUi.Quote
        DescriptionStyle.Code -> TextStyleUi.Code
    }

/** Null when nothing is left without the blank texts. */
private fun List<String>.joined(separator: String = ", "): String? =
    filter { it.isNotBlank() }.joinToString(separator).ifEmpty { null }

/** A visual novel that is in development or cancelled says so in place of "Released". */
private fun releaseTile(summary: VnSummary): InfoTileUi {
    val status =
        when (summary.devstatus) {
            DevStatus.Known.InDevelopment -> R.string.vndetails_in_development
            DevStatus.Known.Cancelled -> R.string.vndetails_cancelled
            DevStatus.Known.Finished, is DevStatus.Unrecognised, null -> null
        }
    val noDate = if (status == null) R.string.vndetails_unknown else R.string.vndetails_no_release_date
    return InfoTileUi(
        value = dateText(summary.released) ?: UiText.Resource(noDate),
        label = UiText.Resource(status ?: R.string.vndetails_released),
    )
}

/** Null for a date that is absent or that the app does not understand. */
private fun dateText(released: Released?): UiText? =
    when (released) {
        null, is Released.Unrecognised -> null
        Released.Tba -> released.yearText()
        is Released.YearOnly, is Released.YearAndMonth, is Released.FullDate -> released.toRaw()?.let(UiText::Plain)
    }

private fun lengthTile(summary: VnSummary): InfoTileUi {
    val name = summary.lengthBand?.nameText()
    val time = summary.lengthMinutes?.takeIf { it > 0 }?.let(::timeText)
    val label = UiText.Resource(R.string.vndetails_length)
    return if (time != null) {
        InfoTileUi(value = time, label = name ?: label)
    } else {
        InfoTileUi(value = name ?: UiText.Resource(R.string.vndetails_unknown), label = label)
    }
}

/** 45 gives "45m", 120 gives "2h" and 4,694 gives "78h 14m". */
private fun timeText(totalMinutes: Int): UiText {
    val hours = totalMinutes / MINUTES_PER_HOUR
    val minutes = totalMinutes % MINUTES_PER_HOUR
    return when {
        hours == 0 -> UiText.Resource(R.string.vndetails_minutes, persistentListOf("$minutes"))
        minutes == 0 -> UiText.Resource(R.string.vndetails_hours, persistentListOf("$hours"))
        else -> UiText.Resource(R.string.vndetails_hours_minutes, persistentListOf("$hours", "$minutes"))
    }
}

/** The tone follows the number that is shown: 39.96 is shown "4.00", so it is not low. */
private fun votesTile(summary: VnSummary): InfoTileUi {
    val votes = summary.votecount ?: 0
    val label =
        UiText.Plural(
            R.plurals.vndetails_votes,
            quantity = votes,
            args = persistentListOf(formatInteger(votes)),
        )
    val rating = summary.rating ?: return InfoTileUi(UiText.Resource(R.string.vndetails_no_rating), label)
    val hundredths = (rating * HUNDREDTHS_PER_RATING).roundToInt()
    return InfoTileUi(
        value = UiText.Plain(String.format(Locale.ENGLISH, "%.2f", hundredths / HUNDREDTHS_PER_POINT)),
        label = label,
        level =
            InfoLevelUi(
                fraction = (rating / HIGHEST_RATING).toFloat().coerceIn(0f, 1f),
                tone = voteTone(hundredths / HUNDREDTHS_PER_RATING),
            ),
    )
}

/** The percentage of VNDB, computed from the number of votes (ADR 0036). */
private fun popularityTile(summary: VnSummary): InfoTileUi {
    val percent = minOf(HIGHEST_PERCENT, (summary.votecount ?: 0) / VOTES_PER_PERCENT)
    val isBelowOne = percent > 0 && percent < POPULARITY_MEDIUM_FROM
    val shown = if (isBelowOne) POPULARITY_MEDIUM_FROM else percent.roundToInt()
    val pattern = if (isBelowOne) R.string.vndetails_percent_below else R.string.vndetails_percent
    val tone =
        when {
            percent < POPULARITY_MEDIUM_FROM -> null
            shown < POPULARITY_HIGH_FROM -> VoteTone.Medium
            else -> VoteTone.High
        }
    return InfoTileUi(
        value = UiText.Resource(pattern, persistentListOf("$shown")),
        label = UiText.Resource(R.string.vndetails_popularity),
        level = InfoLevelUi(fraction = (percent / HIGHEST_PERCENT).toFloat(), tone = tone),
    )
}

/** The web links only. A text that comes back gets a number. */
private fun linksOf(links: List<ExtLink>): ImmutableList<LinkUi> {
    val uses = mutableMapOf<String, Int>()
    return links
        .mapNotNull { link ->
            val host = WEB_ADDRESS.matchEntire(link.url)?.groupValues?.get(1)
            val text = if (host == null) null else listOf(link.label, link.name, host).find { !it.isNullOrBlank() }
            text?.let {
                val use = uses.merge(it, 1, Int::plus)
                LinkUi(text = if (use == 1) it else "$it $use", url = link.url)
            }
        }.toImmutableList()
}

/** An expired session keeps the local list, so it is treated as a connected one. */
internal fun panelOf(
    session: Session,
    entry: VnListEntry?,
    labels: List<VnLabel>,
    isDownloaded: Boolean,
): EntryPanelUi {
    if (session == Session.NotConnected) {
        return EntryPanelUi(EntryPanelKind.NotLoggedIn, UiText.Resource(R.string.vndetails_panel_not_logged_in))
    }
    val entryLabels = entry?.labels.orEmpty()
    val kind =
        when {
            entry != null -> EntryPanelKind.Listed
            isDownloaded -> EntryPanelKind.NotListed
            else -> EntryPanelKind.NotDownloaded
        }
    return EntryPanelUi(
        kind = kind,
        summary = panelSummary(kind, entryLabels),
        vote = entry?.vote?.let(::voteUi),
        voteNumbers =
            (1..HIGHEST_VOTE)
                .map { EntryVoteUi("$it", isSelected = entry?.vote == it * RAW_PER_POINT) }
                .toImmutableList(),
        statuses = choicesOf(VnListStatus.entries.map { it.label }, entryLabels),
        wishlists = choicesOf(WishlistGroup.entries.map { it.label }, entryLabels),
        customLabels =
            labels
                .filter { it.id is LabelId.Custom }
                .sortedBy { it.id.id }
                .map { EntryLabelUi(it.id.id, it.label, isSelected = it.id in entryLabels) }
                .toImmutableList(),
        notes = entry?.notes?.takeIf { it.isNotBlank() },
    )
}

private fun panelSummary(
    kind: EntryPanelKind,
    entryLabels: List<LabelId>,
): UiText =
    when (kind) {
        EntryPanelKind.NotLoggedIn -> {
            UiText.Resource(R.string.vndetails_panel_not_logged_in)
        }

        EntryPanelKind.NotDownloaded -> {
            UiText.Resource(R.string.vndetails_panel_not_downloaded)
        }

        EntryPanelKind.NotListed -> {
            UiText.Resource(R.string.vndetails_panel_not_listed)
        }

        EntryPanelKind.Listed -> {
            entryLabels.firstNotNullOfOrNull { it as? LabelId.BuiltIn }?.toUi()?.text
                ?: UiText.Resource(R.string.vndetails_panel_listed)
        }
    }

private fun choicesOf(
    labels: List<LabelId.BuiltIn>,
    entryLabels: List<LabelId>,
): ImmutableList<EntryChoiceUi> =
    labels
        .map {
            EntryChoiceUi(it.toUi(), isSelected = it in entryLabels)
        }.toImmutableList()
