package org.vndba.feature.settings

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey

/**
 * The navigation entries of the feature (ARCH-NAV-11). `:app` aggregates them and implements [onOpenLogin] and
 * [onOpenPreferences], which open the Login and the Preferences screens.
 */
fun EntryProviderScope<NavKey>.settingsEntries(
    onOpenLogin: () -> Unit,
    onOpenPreferences: () -> Unit,
) {
    entry<SettingsKey> { SettingsRoute(onOpenLogin = onOpenLogin, onOpenPreferences = onOpenPreferences) }
}
