package org.vndba.feature.settings

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsViewModel : ViewModel() {
    // One private MutableStateFlow per datum (ARCH-STATE-5). With a single constant datum there is nothing to
    // `combine`: the `combine` and `stateIn` of ARCH-STATE-6 arrive with the first real source (lot L6).
    private val state = MutableStateFlow(SettingsUiState.Empty)

    val uiState: StateFlow<SettingsUiState> = state.asStateFlow()
}
