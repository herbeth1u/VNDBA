package org.vndba.feature.search

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * The top-level key of the Search destination (ARCH-NAV-1). It is `@Serializable`, so that the back stack survives a
 * process death.
 */
@Serializable
data object SearchKey : NavKey
