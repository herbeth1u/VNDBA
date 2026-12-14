package org.vndba.feature.vnlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import org.vndba.data.vnlist.VnListRepository

private const val STOP_TIMEOUT_MILLIS = 5_000L

class VnListViewModel(
    private val key: VnListKey,
    repository: VnListRepository,
) : ViewModel() {
    // One private MutableStateFlow per individually updated datum, written with `update { value }` (ARCH-STATE-5).
    private val sortDescending = MutableStateFlow(false)

    // One `uiState`, built with `combine` then `stateIn` (ARCH-STATE-6).
    val uiState: StateFlow<VnListUiState> =
        combine(repository.observeTitles(), sortDescending) { titles, descending ->
            VnListUiState(
                heading = key.heading,
                titles = (if (descending) titles.sortedDescending() else titles.sorted()).toImmutableList(),
                sortDescending = descending,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), VnListUiState(key.heading))

    fun onToggleSort() = sortDescending.update { !it }
}
