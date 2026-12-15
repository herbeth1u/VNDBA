package org.vndba.app.navigation

import androidx.annotation.StringRes
import androidx.navigation3.runtime.NavKey
import org.vndba.app.R
import org.vndba.domain.designsystem.icons.AppIcon
import org.vndba.feature.explore.ExploreKey
import org.vndba.feature.search.SearchKey
import org.vndba.feature.settings.SettingsKey
import org.vndba.feature.vnlist.VnListKey

/** A top-level destination: its key, the label of its navigation item and its icon. */
internal data class TopLevelDestination(
    val key: NavKey,
    @param:StringRes val label: Int,
    val icon: AppIcon,
)

/** The four destinations, in the order of ARCH-NAV-2. My VN list is the start destination. */
internal val TopLevelDestinations =
    listOf(
        TopLevelDestination(VnListKey, R.string.nav_vnlist, AppIcon.MyVnList),
        TopLevelDestination(SearchKey, R.string.nav_search, AppIcon.Search),
        TopLevelDestination(ExploreKey, R.string.nav_explore, AppIcon.Explore),
        TopLevelDestination(SettingsKey, R.string.nav_settings, AppIcon.Settings),
    )

internal val TopLevelKeys: List<NavKey> = TopLevelDestinations.map { it.key }

internal val StartKey: NavKey = VnListKey
