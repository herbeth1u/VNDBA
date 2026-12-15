package org.vndba.feature.search

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SearchViewModel : ViewModel() {
    // One private MutableStateFlow per datum (ARCH-STATE-5). With a single constant datum there is nothing to
    // `combine`: the `combine` and `stateIn` of ARCH-STATE-6 arrive with the first real source (lot L11).
    private val state = MutableStateFlow(SearchUiState.Empty)

    val uiState: StateFlow<SearchUiState> = state.asStateFlow()
}
