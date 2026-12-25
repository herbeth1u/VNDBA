package org.vndba.feature.preferences

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey

/** The navigation entry of the feature (ARCH-NAV-11). `:app` implements [onBack], the callback of the up arrow. */
fun EntryProviderScope<NavKey>.preferencesEntries(onBack: () -> Unit) {
    entry<PreferencesKey> { PreferencesRoute(onBack = onBack) }
}
