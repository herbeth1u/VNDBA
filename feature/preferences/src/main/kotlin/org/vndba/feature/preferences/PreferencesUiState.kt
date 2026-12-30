package org.vndba.feature.preferences

import org.vndba.domain.designsystem.message.MessageUiState
import org.vndba.domain.designsystem.message.UiText

/** What the Screen shows (ARCH-STATE-7). [choices] is null until the store has answered. */
data class PreferencesUiState(
    val choices: PreferencesChoices?,
    val privacyPolicyUrl: String,
    val message: PreferencesMessageUiState?,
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
    val resetFiltersAtStartup: Boolean,
    val sendCrashReports: Boolean,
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

    data class ResetFilters(
        val enabled: Boolean,
    ) : PreferenceChange

    data class CrashReports(
        val enabled: Boolean,
    ) : PreferenceChange
}
