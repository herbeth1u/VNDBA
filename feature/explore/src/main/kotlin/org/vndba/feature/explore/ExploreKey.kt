package org.vndba.feature.explore

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * The top-level key of the Explore destination (ARCH-NAV-1). It is `@Serializable`, so that the back stack survives a
 * process death.
 */
@Serializable
data object ExploreKey : NavKey
