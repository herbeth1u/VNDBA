package org.vndba.data.preferences.datastore

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

/** A key and its type never change: they are in the files of the users. */
internal object PreferenceKeys {
    val THEME = stringPreferencesKey("theme")
    val DYNAMIC_COLORS = booleanPreferencesKey("dynamic_colors")
    val TITLES_LANGUAGE = stringPreferencesKey("titles_language")
    val SPOILER_LEVEL = stringPreferencesKey("spoiler_level")
    val SPOIL_IF_FINISHED = booleanPreferencesKey("spoil_if_finished")
    val SEXUAL_LEVEL = stringPreferencesKey("sexual_level")
    val VIOLENCE_LEVEL = stringPreferencesKey("violence_level")
    val RESET_FILTERS = booleanPreferencesKey("reset_filters_at_startup")
    val CRASH_REPORTS = stringPreferencesKey("crash_reports")
}
