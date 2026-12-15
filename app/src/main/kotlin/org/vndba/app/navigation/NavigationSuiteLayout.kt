package org.vndba.app.navigation

import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.window.core.layout.WindowSizeClass

/**
 * The navigation component of the shell: a rail from 600 dp of width, a bottom bar below (`ARCH-NAV-8`, `UI-2`).
 *
 * The width alone decides. The default of `NavigationSuiteScaffold` also switches to a bottom bar when the height is
 * compact (below 480 dp, a phone in landscape), which would add a third case and hide the rail on a 915 by 412 dp
 * window.
 */
internal fun navigationSuiteLayoutFor(windowSizeClass: WindowSizeClass): NavigationSuiteType =
    if (windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)) {
        NavigationSuiteType.NavigationRail
    } else {
        NavigationSuiteType.NavigationBar
    }
