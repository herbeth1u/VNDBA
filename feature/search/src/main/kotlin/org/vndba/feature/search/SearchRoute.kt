package org.vndba.feature.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

/**
 * Gets the ViewModel from Koin, collects the state and passes it down (ARCH-STATE-9). The ViewModel is created in the
 * body: it is never a parameter of a composable (ARCH-STATE-10). The text of the field is read straight from its own
 * `StateFlow`, not from `uiState` (ARCH-STATE-4).
 */
@Composable
fun SearchRoute(modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<SearchViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    SearchScreen(
        uiState = uiState,
        query = query,
        onQueryChange = viewModel::onQueryChange,
        modifier = modifier,
    )
}
