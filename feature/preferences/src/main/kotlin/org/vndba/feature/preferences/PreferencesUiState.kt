package org.vndba.feature.preferences

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.toImmutableSet
import org.vndba.domain.designsystem.message.MessageUiState
import org.vndba.domain.designsystem.message.UiText

/** What the Screen shows (ARCH-STATE-7). [choices] is null until the store has given them. */
data class PreferencesUiState(
    val choices: PreferencesChoices?,
    val privacyPolicyUrl: String,
    val message: PreferencesMessageUiState?,
    /** The store could not be read: an error screen without [choices], a banner above them (ARCH-STATE-25). */
    val hasReadFailed: Boolean = false,
)

/** The stored value of each control. */
data class PreferencesChoices(
    val themeMode: ThemeOption,
    val dynamicColors: Boolean,
    val titlesLanguage: TitlesOption,
    val spoilerLevel: SpoilerOption,
    val spoilIfFinished: Boolean,
    val sexualLevel: SexualOption,
    val violenceLevel: ViolenceOption,
    val releaseLanguages: MultiChoiceUi,
    val releasePlatforms: MultiChoiceUi,
    val resetFiltersAtStartup: Boolean,
    val sendCrashReports: Boolean,
)

/** [summary] is the line of the row. [options] are in the order of the sheet. */
data class MultiChoiceUi(
    val summary: UiText,
    val options: ImmutableList<ChoiceOptionUi>,
) {
    val hasSelection: Boolean = options.any { it.isSelected }

    /** Every selected code after a tap on [code]. */
    fun codesAfterTap(code: String): ImmutableSet<String> =
        options.filter { it.isSelected != (it.code == code) }.map { it.code }.toImmutableSet()
}

data class ChoiceOptionUi(
    val code: String,
    val text: UiText,
    val isSelected: Boolean,
)

/** The one-shot messages of the screen (ARCH-STATE-8). */
sealed interface PreferencesMessageUiState : MessageUiState {
    data object SaveFailed : PreferencesMessageUiState {
        override val text: UiText = UiText.Resource(R.string.preferences_save_failed)
        override val actionLabel: UiText? = null
    }
}

// The entries of each enum are in the order of the labels of its control.

enum class ThemeOption { System, Light, Dark }

enum class TitlesOption { Romanized, Original }

enum class SpoilerOption { Hide, Minor, All }

enum class SexualOption { Safe, Suggestive, Explicit }

enum class ViolenceOption { Safe, Violent, Brutal }

/** One change made by the user. */
sealed interface PreferenceChange {
    data class Theme(
        val mode: ThemeOption,
    ) : PreferenceChange

    data class DynamicColors(
        val enabled: Boolean,
    ) : PreferenceChange

    data class Titles(
        val language: TitlesOption,
    ) : PreferenceChange

    data class Spoilers(
        val level: SpoilerOption,
    ) : PreferenceChange

    data class SpoilIfFinished(
        val enabled: Boolean,
    ) : PreferenceChange

    data class Sexual(
        val level: SexualOption,
    ) : PreferenceChange

    data class Violence(
        val level: ViolenceOption,
    ) : PreferenceChange

    /** Every selected value, not only the one of the tap. */
    data class ReleaseLanguages(
        val codes: ImmutableSet<String>,
    ) : PreferenceChange

    data class ReleasePlatforms(
        val codes: ImmutableSet<String>,
    ) : PreferenceChange

    data class ResetFilters(
        val enabled: Boolean,
    ) : PreferenceChange

    data class CrashReports(
        val enabled: Boolean,
    ) : PreferenceChange
}
