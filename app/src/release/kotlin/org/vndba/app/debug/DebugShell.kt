package org.vndba.app.debug

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.vndba.app.navigation.AppNavigator

/** The release build has no debug entry: the sample detail of the debug build is not in the APK. */
@Suppress("UNUSED_PARAMETER")
internal fun EntryProviderScope<NavKey>.debugEntries(navigator: AppNavigator) = Unit

/** The release build draws nothing over the shell. */
@Suppress("UNUSED_PARAMETER")
@Composable
internal fun DebugShellOverlay(
    navigator: AppNavigator,
    modifier: Modifier = Modifier,
) = Unit
