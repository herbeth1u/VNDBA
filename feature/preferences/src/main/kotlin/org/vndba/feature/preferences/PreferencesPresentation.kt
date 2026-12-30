package org.vndba.feature.preferences

import org.vndba.data.preferences.model.Consent
import org.vndba.data.preferences.model.SexualLevel
import org.vndba.data.preferences.model.SpoilerLevel
import org.vndba.data.preferences.model.ThemeMode
import org.vndba.data.preferences.model.TitlesLanguage
import org.vndba.data.preferences.model.UserPreferences
import org.vndba.data.preferences.model.ViolenceLevel

internal fun UserPreferences.toChoices(): PreferencesChoices =
    PreferencesChoices(
        themeMode = themeMode.toUi(),
        dynamicColors = dynamicColors,
        titlesLanguage = titlesLanguage.toUi(),
        spoilerLevel = spoilerLevel.toUi(),
        spoilIfFinished = spoilIfFinished,
        sexualLevel = sexualLevel.toUi(),
        violenceLevel = violenceLevel.toUi(),
        resetFiltersAtStartup = resetFiltersAtStartup,
        sendCrashReports = crashReports == Consent.Granted,
    )

private fun ThemeMode.toUi(): ThemeOption =
    when (this) {
        ThemeMode.System -> ThemeOption.System
        ThemeMode.Light -> ThemeOption.Light
        ThemeMode.Dark -> ThemeOption.Dark
    }

private fun TitlesLanguage.toUi(): TitlesOption =
    when (this) {
        TitlesLanguage.Romanized -> TitlesOption.Romanized
        TitlesLanguage.Original -> TitlesOption.Original
    }

private fun SpoilerLevel.toUi(): SpoilerOption =
    when (this) {
        SpoilerLevel.Hide -> SpoilerOption.Hide
        SpoilerLevel.Minor -> SpoilerOption.Minor
        SpoilerLevel.All -> SpoilerOption.All
    }

private fun SexualLevel.toUi(): SexualOption =
    when (this) {
        SexualLevel.Safe -> SexualOption.Safe
        SexualLevel.Suggestive -> SexualOption.Suggestive
        SexualLevel.Explicit -> SexualOption.Explicit
    }

private fun ViolenceLevel.toUi(): ViolenceOption =
    when (this) {
        ViolenceLevel.Safe -> ViolenceOption.Safe
        ViolenceLevel.Violent -> ViolenceOption.Violent
        ViolenceLevel.Brutal -> ViolenceOption.Brutal
    }
