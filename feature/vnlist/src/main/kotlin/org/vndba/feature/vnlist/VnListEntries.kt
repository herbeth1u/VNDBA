package org.vndba.feature.vnlist

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.vndba.support.vndbmodel.VnId

/**
 * The navigation entries of the feature (ARCH-NAV-11). The list is the list pane of the list-detail scene; from 600 dp
 * the detail pane shows the placeholder until a detail is open (ARCH-NAV-6). `:app` implements [onOpenLogin], which
 * opens the Login screen, and [onOpenDetails], which opens the page of a visual novel.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
fun EntryProviderScope<NavKey>.vnListEntries(
    onOpenLogin: () -> Unit,
    onOpenDetails: (VnId) -> Unit,
) {
    entry<VnListKey>(
        metadata = ListDetailSceneStrategy.listPane(detailPlaceholder = { VnListDetailPlaceholder() }),
    ) {
        VnListRoute(
            onOpenLogin = onOpenLogin,
            onOpenDetails = { id -> VnId.parse(id)?.let(onOpenDetails) },
        )
    }
}
