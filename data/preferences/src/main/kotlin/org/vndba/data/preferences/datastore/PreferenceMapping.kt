package org.vndba.data.preferences.datastore

import androidx.datastore.preferences.core.Preferences
import org.vndba.data.preferences.model.Consent
import org.vndba.data.preferences.model.SexualLevel
import org.vndba.data.preferences.model.SpoilerLevel
import org.vndba.data.preferences.model.ThemeMode
import org.vndba.data.preferences.model.TitlesLanguage
import org.vndba.data.preferences.model.UserPreferences
import org.vndba.data.preferences.model.ViolenceLevel
import org.vndba.support.vndbmodel.Language
import org.vndba.support.vndbmodel.Platform

// A stored value never changes, and it is never the name of the entry: a rename in Kotlin does not change the file.

internal val ThemeMode.storedValue: String
    get() =
        when (this) {
            ThemeMode.System -> "system"
            ThemeMode.Light -> "light"
            ThemeMode.Dark -> "dark"
        }

internal val TitlesLanguage.storedValue: String
    get() =
        when (this) {
            TitlesLanguage.Romanized -> "romanized"
            TitlesLanguage.Original -> "original"
        }

internal val SpoilerLevel.storedValue: String
    get() =
        when (this) {
            SpoilerLevel.Hide -> "hide"
            SpoilerLevel.Minor -> "minor"
            SpoilerLevel.All -> "all"
        }

internal val SexualLevel.storedValue: String
    get() =
        when (this) {
            SexualLevel.Safe -> "safe"
            SexualLevel.Suggestive -> "suggestive"
            SexualLevel.Explicit -> "explicit"
        }

internal val ViolenceLevel.storedValue: String
    get() =
        when (this) {
            ViolenceLevel.Safe -> "safe"
            ViolenceLevel.Violent -> "violent"
            ViolenceLevel.Brutal -> "brutal"
        }

internal val Consent.storedValue: String
    get() =
        when (this) {
            Consent.Unknown -> "unknown"
            Consent.Granted -> "granted"
            Consent.Denied -> "denied"
        }

/** An absent key, or a text that is the `storedValue` of no entry, reads as the default of its preference (PREF-6). */
internal fun Preferences.toUserPreferences(): UserPreferences {
    val default = UserPreferences.Default
    return UserPreferences(
        themeMode = ThemeMode.entries.find { it.storedValue == this[PreferenceKeys.THEME] } ?: default.themeMode,
        dynamicColors = this[PreferenceKeys.DYNAMIC_COLORS] ?: default.dynamicColors,
        titlesLanguage =
            TitlesLanguage.entries.find { it.storedValue == this[PreferenceKeys.TITLES_LANGUAGE] }
                ?: default.titlesLanguage,
        spoilerLevel =
            SpoilerLevel.entries.find { it.storedValue == this[PreferenceKeys.SPOILER_LEVEL] }
                ?: default.spoilerLevel,
        spoilIfFinished = this[PreferenceKeys.SPOIL_IF_FINISHED] ?: default.spoilIfFinished,
        sexualLevel =
            SexualLevel.entries.find { it.storedValue == this[PreferenceKeys.SEXUAL_LEVEL] }
                ?: default.sexualLevel,
        violenceLevel =
            ViolenceLevel.entries.find { it.storedValue == this[PreferenceKeys.VIOLENCE_LEVEL] }
                ?: default.violenceLevel,
        // A code that the app does not know is kept: it filters, and the user can remove it.
        defaultReleaseLanguages =
            this[PreferenceKeys.RELEASE_LANGUAGES]?.map(Language::of)?.toSet() ?: default.defaultReleaseLanguages,
        defaultReleasePlatforms =
            this[PreferenceKeys.RELEASE_PLATFORMS]?.map(Platform::of)?.toSet() ?: default.defaultReleasePlatforms,
        resetFiltersAtStartup = this[PreferenceKeys.RESET_FILTERS] ?: default.resetFiltersAtStartup,
        crashReports =
            Consent.entries.find { it.storedValue == this[PreferenceKeys.CRASH_REPORTS] }
                ?: default.crashReports,
    )
}
