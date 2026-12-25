package org.vndba.feature.preferences

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * The key of the Preferences screen, pushed on the stack of Settings. It is `@Serializable`, so that the back stack
 * survives a process death.
 */
@Serializable
data object PreferencesKey : NavKey
