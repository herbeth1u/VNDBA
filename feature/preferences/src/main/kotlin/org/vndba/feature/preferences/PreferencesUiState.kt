package org.vndba.feature.preferences

import org.vndba.data.preferences.model.Consent
import org.vndba.data.preferences.model.SexualLevel
import org.vndba.data.preferences.model.SpoilerLevel
import org.vndba.data.preferences.model.ThemeMode
import org.vndba.data.preferences.model.TitlesLanguage
import org.vndba.data.preferences.model.UserPreferences
import org.vndba.data.preferences.model.ViolenceLevel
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
    val themeMode: ThemeMode,
    val dynamicColors: Boolean,
    val titlesLanguage: TitlesLanguage,
    val spoilerLevel: SpoilerLevel,
    val spoilIfFinished: Boolean,
    val sexualLevel: SexualLevel,
    val violenceLevel: ViolenceLevel,
    val resetFiltersAtStartup: Boolean,
    val sendCrashReports: Boolean,
)

internal fun UserPreferences.toChoices(): PreferencesChoices =
    PreferencesChoices(
        themeMode = themeMode,
        dynamicColors = dynamicColors,
        titlesLanguage = titlesLanguage,
        spoilerLevel = spoilerLevel,
        spoilIfFinished = spoilIfFinished,
        sexualLevel = sexualLevel,
        violenceLevel = violenceLevel,
        resetFiltersAtStartup = resetFiltersAtStartup,
        sendCrashReports = crashReports == Consent.Granted,
    )

/** The one-shot messages of the screen (ARCH-STATE-8). */
sealed interface PreferencesMessageUiState : MessageUiState {
    data object SaveFailed : PreferencesMessageUiState {
        override val text: UiText = UiText.Resource(R.string.preferences_save_failed)
        override val actionLabel: UiText? = null
    }
}

/** One change made by the user. */
sealed interface PreferenceChange {
    data class Theme(
        val mode: ThemeMode,
    ) : PreferenceChange

    data class DynamicColors(
        val enabled: Boolean,
    ) : PreferenceChange

    data class Titles(
        val language: TitlesLanguage,
    ) : PreferenceChange

    data class Spoilers(
        val level: SpoilerLevel,
    ) : PreferenceChange

    data class SpoilIfFinished(
        val enabled: Boolean,
    ) : PreferenceChange

    data class Sexual(
        val level: SexualLevel,
    ) : PreferenceChange

    data class Violence(
        val level: ViolenceLevel,
    ) : PreferenceChange

    data class ResetFilters(
        val enabled: Boolean,
    ) : PreferenceChange

    data class CrashReports(
        val enabled: Boolean,
    ) : PreferenceChange
}
