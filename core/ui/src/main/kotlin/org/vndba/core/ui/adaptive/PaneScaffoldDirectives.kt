package org.vndba.core.ui.adaptive

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.PaneScaffoldDirective

/**
 * By default, the scaffold gives the focus to the current pane when it appears, so to its first text field: the
 * keyboard opened by itself after a rotation (`ARCH-NAV-14`). `copy` cannot turn this off, and would turn it on again.
 */
@ExperimentalMaterial3AdaptiveApi
fun PaneScaffoldDirective.withoutAutoFocus(): PaneScaffoldDirective =
    PaneScaffoldDirective(
        maxHorizontalPartitions = maxHorizontalPartitions,
        horizontalPartitionSpacerSize = horizontalPartitionSpacerSize,
        maxVerticalPartitions = maxVerticalPartitions,
        verticalPartitionSpacerSize = verticalPartitionSpacerSize,
        defaultPanePreferredWidth = defaultPanePreferredWidth,
        defaultPanePreferredHeight = defaultPanePreferredHeight,
        excludedBounds = excludedBounds,
        shouldAutoFocusCurrentDestination = false,
    )
