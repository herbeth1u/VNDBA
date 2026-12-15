package org.vndba.feature.settings

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey

/** The navigation entries of the feature (ARCH-NAV-11). `:app` aggregates them and implements the callbacks. */
fun EntryProviderScope<NavKey>.settingsEntries() {
    entry<SettingsKey> { SettingsRoute() }
}
