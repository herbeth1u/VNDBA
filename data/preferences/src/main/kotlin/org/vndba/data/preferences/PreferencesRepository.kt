package org.vndba.data.preferences

import kotlinx.coroutines.flow.Flow
import org.vndba.data.preferences.datastore.PreferenceKeys
import org.vndba.data.preferences.datastore.PreferencesDataStoreDataSource
import org.vndba.data.preferences.datastore.storedValue
import org.vndba.data.preferences.model.Consent
import org.vndba.data.preferences.model.SexualLevel
import org.vndba.data.preferences.model.SpoilerLevel
import org.vndba.data.preferences.model.ThemeMode
import org.vndba.data.preferences.model.TitlesLanguage
import org.vndba.data.preferences.model.UserPreferences
import org.vndba.data.preferences.model.ViolenceLevel
import org.vndba.support.vndbmodel.Language
import org.vndba.support.vndbmodel.Platform

/**
 * The preferences of the user. A setter stores its value even when it equals the default: it is a choice of the user,
 * and a later change of the default does not touch it. A setter throws an `IOException` when the file cannot be
 * written, and the caller shows the failure.
 */
@Suppress("TooManyFunctions") // One setter per preference.
class PreferencesRepository internal constructor(
    private val local: PreferencesDataStoreDataSource,
) {
    /** The stored preferences, or the defaults. It always emits, and a file that cannot be read never makes it fail. */
    val preferences: Flow<UserPreferences> = local.preferences

    suspend fun setThemeMode(value: ThemeMode) = local.save(PreferenceKeys.THEME, value.storedValue)

    suspend fun setDynamicColors(value: Boolean) = local.save(PreferenceKeys.DYNAMIC_COLORS, value)

    suspend fun setTitlesLanguage(value: TitlesLanguage) = local.save(PreferenceKeys.TITLES_LANGUAGE, value.storedValue)

    suspend fun setSpoilerLevel(value: SpoilerLevel) = local.save(PreferenceKeys.SPOILER_LEVEL, value.storedValue)

    suspend fun setSpoilIfFinished(value: Boolean) = local.save(PreferenceKeys.SPOIL_IF_FINISHED, value)

    suspend fun setSexualLevel(value: SexualLevel) = local.save(PreferenceKeys.SEXUAL_LEVEL, value.storedValue)

    suspend fun setViolenceLevel(value: ViolenceLevel) = local.save(PreferenceKeys.VIOLENCE_LEVEL, value.storedValue)

    /** The stored values are the codes of VNDB. */
    suspend fun setDefaultReleaseLanguages(value: Set<Language>) =
        local.save(PreferenceKeys.RELEASE_LANGUAGES, value.map { it.code }.toSet())

    /** The stored values are the codes of VNDB. */
    suspend fun setDefaultReleasePlatforms(value: Set<Platform>) =
        local.save(PreferenceKeys.RELEASE_PLATFORMS, value.map { it.code }.toSet())

    suspend fun setResetFiltersAtStartup(value: Boolean) = local.save(PreferenceKeys.RESET_FILTERS, value)

    suspend fun setCrashReports(value: Consent) = local.save(PreferenceKeys.CRASH_REPORTS, value.storedValue)
}
