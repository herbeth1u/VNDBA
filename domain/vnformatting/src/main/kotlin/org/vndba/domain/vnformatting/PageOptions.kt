package org.vndba.domain.vnformatting

import androidx.annotation.PluralsRes
import kotlinx.collections.immutable.persistentListOf
import org.vndba.core.common.formatInteger
import org.vndba.data.preferences.model.SexualLevel
import org.vndba.data.preferences.model.SpoilerLevel
import org.vndba.data.preferences.model.UserPreferences
import org.vndba.data.preferences.model.ViolenceLevel
import org.vndba.data.preferences.model.spoilerLevelFor
import org.vndba.domain.designsystem.message.UiText
import org.vndba.domain.designsystem.page.HiddenLineUi
import org.vndba.domain.designsystem.page.PageOptionsUi
import org.vndba.domain.designsystem.page.SexualChoice
import org.vndba.domain.designsystem.page.SpoilerChoice
import org.vndba.domain.designsystem.page.ViolenceChoice
import org.vndba.support.vndbmodel.Spoiler

/** The three levels of a page that opens, from the preferences. */
fun pageOptionsUi(
    preferences: UserPreferences,
    isFinished: Boolean,
): PageOptionsUi =
    PageOptionsUi(
        spoilers =
            when (preferences.spoilerLevelFor(isFinished)) {
                SpoilerLevel.Hide -> SpoilerChoice.Hide
                SpoilerLevel.Minor -> SpoilerChoice.Minor
                SpoilerLevel.All -> SpoilerChoice.All
            },
        sexual =
            when (preferences.sexualLevel) {
                SexualLevel.Safe -> SexualChoice.Safe
                SexualLevel.Suggestive -> SexualChoice.Suggestive
                SexualLevel.Explicit -> SexualChoice.Explicit
            },
        violence =
            when (preferences.violenceLevel) {
                ViolenceLevel.Safe -> ViolenceChoice.Safe
                ViolenceLevel.Violent -> ViolenceChoice.Violent
                ViolenceLevel.Brutal -> ViolenceChoice.Brutal
            },
    )

/** The preferences with the two image levels of the page, for `vnCardUi` and `blursImage`. */
fun UserPreferences.with(options: PageOptionsUi): UserPreferences =
    copy(
        sexualLevel =
            when (options.sexual) {
                SexualChoice.Safe -> SexualLevel.Safe
                SexualChoice.Suggestive -> SexualLevel.Suggestive
                SexualChoice.Explicit -> SexualLevel.Explicit
            },
        violenceLevel =
            when (options.violence) {
                ViolenceChoice.Safe -> ViolenceLevel.Safe
                ViolenceChoice.Violent -> ViolenceLevel.Violent
                ViolenceChoice.Brutal -> ViolenceLevel.Brutal
            },
    )

/** An element without a level is not a spoiler. A level that the app does not know is shown with "Spoil me!" only. */
fun Spoiler?.isShown(choice: SpoilerChoice): Boolean =
    when (this) {
        null, Spoiler.Known.None -> true
        Spoiler.Known.Minor -> choice != SpoilerChoice.Hide
        Spoiler.Known.Major, is Spoiler.Unrecognised -> choice == SpoilerChoice.All
    }

/** The line of a list. Null when the list holds neither a spoiler nor a sexual element. */
fun hiddenLineUi(
    hiddenSpoilers: Int,
    hiddenSexual: Int,
    hasSpoilers: Boolean,
    hasSexual: Boolean,
    areTraits: Boolean = false,
): HiddenLineUi? {
    val sexualId = if (areTraits) R.plurals.vnformatting_sexual_traits else R.plurals.vnformatting_sexual_tags
    val hidden =
        listOfNotNull(
            countText(R.plurals.vnformatting_spoilers, hiddenSpoilers),
            countText(sexualId, hiddenSexual),
        )
    return when {
        hidden.size == 2 -> {
            val (spoilers, sexual) = hidden
            HiddenLineUi(
                text = UiText.Composed(R.string.vnformatting_hidden_both, persistentListOf(spoilers, sexual)),
                areAllShown = false,
            )
        }

        hidden.size == 1 -> {
            HiddenLineUi(
                text = UiText.Composed(R.string.vnformatting_hidden, persistentListOf(hidden.single())),
                areAllShown = false,
            )
        }

        hasSpoilers || hasSexual -> {
            HiddenLineUi(UiText.Resource(shownTextId(hasSpoilers, hasSexual, areTraits)), areAllShown = true)
        }

        else -> {
            null
        }
    }
}

private fun countText(
    @PluralsRes id: Int,
    count: Int,
): UiText? = if (count > 0) UiText.Plural(id, count, persistentListOf(formatInteger(count))) else null

private fun shownTextId(
    hasSpoilers: Boolean,
    hasSexual: Boolean,
    areTraits: Boolean,
): Int =
    when {
        !hasSexual -> R.string.vnformatting_spoilers_shown
        hasSpoilers && areTraits -> R.string.vnformatting_both_traits_shown
        hasSpoilers -> R.string.vnformatting_both_tags_shown
        areTraits -> R.string.vnformatting_sexual_traits_shown
        else -> R.string.vnformatting_sexual_tags_shown
    }
