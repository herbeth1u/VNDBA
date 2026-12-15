package org.vndba.feature.settings

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * The top-level key of the Settings destination (ARCH-NAV-1). It is `@Serializable`, so that the back stack survives a
 * process death.
 */
@Serializable
data object SettingsKey : NavKey
