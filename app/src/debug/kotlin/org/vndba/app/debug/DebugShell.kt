package org.vndba.app.debug

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import org.vndba.app.navigation.AppNavigator

/**
 * Debug only (never in the release APK): a sample detail so that the back sequences of lot L1 can be checked before the
 * real details exist (lot L8). It is a detail pane of the list-detail scene, and its id is the depth it was opened at.
 */
@Serializable
internal data class SampleDetailKey(
    val id: Int,
) : NavKey

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
internal fun EntryProviderScope<NavKey>.debugEntries(navigator: AppNavigator) {
    entry<SampleDetailKey>(metadata = ListDetailSceneStrategy.detailPane()) { key ->
        SampleDetailScreen(id = key.id, onOpenRelated = { navigator.navigate(SampleDetailKey(key.id + 1)) })
    }
}

/**
 * A button over the shell that opens the first sample detail on the current stack. It stays above the header of the panel
 * of My VN list.
 */
@Composable
internal fun DebugShellOverlay(
    navigator: AppNavigator,
    modifier: Modifier = Modifier,
) {
    ExtendedFloatingActionButton(
        onClick = { navigator.navigate(SampleDetailKey(1)) },
        modifier = modifier.padding(end = 16.dp, bottom = 88.dp),
    ) {
        Text("Open sample detail")
    }
}

@Composable
internal fun SampleDetailScreen(
    id: Int,
    onOpenRelated: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier.padding(innerPadding).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Sample detail $id")
            Button(onClick = onOpenRelated) { Text("Open related") }
        }
    }
}
