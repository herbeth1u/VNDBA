package org.vndba.feature.search

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class SearchViewModel : ViewModel() {
    /**
     * The text of the search field (`ARCH-STATE-4`): public, synchronous, read directly by the Route for the field and
     * never a property of [SearchUiState]. Nothing derives data from it yet; lot L11 adds the search and may then feed
     * it to the `combine` of `uiState`, for derived data only.
     */
    val query = MutableStateFlow("")

    // One private MutableStateFlow per datum (ARCH-STATE-5). With a single constant datum there is nothing to
    // `combine`: the `combine` and `stateIn` of ARCH-STATE-6 arrive with the first real source (lot L11).
    private val state = MutableStateFlow(SearchUiState.Empty)

    val uiState: StateFlow<SearchUiState> = state.asStateFlow()

    /** Called straight from the field callback, outside any coroutine, so the field never waits for a hop. */
    fun onQueryChange(value: String) = query.update { value }
}
