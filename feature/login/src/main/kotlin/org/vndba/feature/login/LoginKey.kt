package org.vndba.feature.login

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * The key of the Login screen. It is not a top-level destination: it is pushed on the stack of the destination that
 * opened it. It is `@Serializable`, so that the back stack survives a process death.
 */
@Serializable
data object LoginKey : NavKey
