package org.vndba.feature.vndetails

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey

/**
 * The detail pane of the list-detail scene (`ARCH-NAV-6`, `ARCH-NAV-11`). [onOpenPage] receives a whole address and
 * returns true when the app has opened its own page for it, and false when nothing happened (`ARCH-NAV-15`).
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
fun EntryProviderScope<NavKey>.vnDetailsEntries(
    onBack: () -> Unit,
    onOpenLogin: () -> Unit,
    onOpenPage: (String) -> Boolean,
) {
    entry<VnDetailsKey>(metadata = ListDetailSceneStrategy.detailPane()) { key ->
        VnDetailsRoute(key = key, onBack = onBack, onOpenLogin = onOpenLogin, onOpenPage = onOpenPage)
    }
}
