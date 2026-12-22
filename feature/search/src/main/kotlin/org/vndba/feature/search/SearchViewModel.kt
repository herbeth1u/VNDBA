package org.vndba.feature.search

import androidx.compose.foundation.text.input.TextFieldState
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SearchViewModel : ViewModel() {
    /**
     * The state of the search field (`ARCH-STATE-3`, `ARCH-STATE-4`): public, read directly by the Route, edited by the
     * field itself and never a property of [SearchUiState]. Nothing derives data from it yet; lot L11 adds the search
     * and may then feed its text to the `combine` of `uiState` with `snapshotFlow`, for derived data only.
     */
    val query: StateFlow<TextFieldState> = MutableStateFlow(TextFieldState()).asStateFlow()

    // One private MutableStateFlow per datum (ARCH-STATE-5). With a single constant datum there is nothing to
    // `combine`: the `combine` and `stateIn` of ARCH-STATE-6 arrive with the first real source (lot L11).
    private val state = MutableStateFlow(SearchUiState.Empty)

    val uiState: StateFlow<SearchUiState> = state.asStateFlow()
}
