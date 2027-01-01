package org.vndba.feature.preferences

import androidx.annotation.StringRes
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.vndba.data.preferences.model.Consent
import org.vndba.data.preferences.model.SexualLevel
import org.vndba.data.preferences.model.SpoilerLevel
import org.vndba.data.preferences.model.ThemeMode
import org.vndba.data.preferences.model.TitlesLanguage
import org.vndba.data.preferences.model.UserPreferences
import org.vndba.data.preferences.model.ViolenceLevel
import org.vndba.domain.designsystem.message.UiText
import org.vndba.domain.vnformatting.languagesByName
import org.vndba.domain.vnformatting.listed
import org.vndba.domain.vnformatting.toUi
import org.vndba.support.vndbmodel.Language
import org.vndba.support.vndbmodel.Platform

internal fun UserPreferences.toChoices(): PreferencesChoices =
    PreferencesChoices(
        themeMode = themeMode.toUi(),
        dynamicColors = dynamicColors,
        titlesLanguage = titlesLanguage.toUi(),
        spoilerLevel = spoilerLevel.toUi(),
        spoilIfFinished = spoilIfFinished,
        sexualLevel = sexualLevel.toUi(),
        violenceLevel = violenceLevel.toUi(),
        releaseLanguages = languagesUi(defaultReleaseLanguages),
        releasePlatforms = platformsUi(defaultReleasePlatforms),
        resetFiltersAtStartup = resetFiltersAtStartup,
        sendCrashReports = crashReports == Consent.Granted,
    )

private fun languagesUi(selected: Set<Language>): MultiChoiceUi =
    choiceUi(
        values = languagesByName + selected.filterIsInstance<Language.Unrecognised>().sortedBy { it.code },
        selected = selected,
        noneId = R.string.preferences_all_languages,
        nameOf = { it.toUi().name },
    ) { language ->
        val ui = language.toUi()
        val text =
            ui.flag?.let {
                UiText.Composed(R.string.preferences_flag_and_name, persistentListOf(UiText.Plain(it), ui.name))
            }
        ChoiceOptionUi(language.code, text ?: ui.name, language in selected)
    }

private fun platformsUi(selected: Set<Platform>): MultiChoiceUi =
    choiceUi(
        values = Platform.Known.entries + selected.filterIsInstance<Platform.Unrecognised>().sortedBy { it.code },
        selected = selected,
        noneId = R.string.preferences_all_platforms,
        nameOf = { it.toUi().name },
    ) { ChoiceOptionUi(it.code, it.toUi().name, it in selected) }

/** [values] are in the order of the sheet, with the selected ones that the app does not know: they can be removed. */
private fun <T> choiceUi(
    values: List<T>,
    selected: Set<T>,
    @StringRes noneId: Int,
    nameOf: (T) -> UiText,
    optionOf: (T) -> ChoiceOptionUi,
): MultiChoiceUi =
    MultiChoiceUi(
        summary = listed(values.filter { it in selected }.map(nameOf)) ?: UiText.Resource(noneId),
        options = values.map(optionOf).toImmutableList(),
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
