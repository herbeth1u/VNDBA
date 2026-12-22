package org.vndba.feature.vnlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.plus
import org.vndba.core.common.AppDispatchers
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.logging.errorReportingExceptionHandler
import org.vndba.data.session.SessionRepository
import org.vndba.data.session.model.Session

private const val STOP_TIMEOUT_MS = 5_000L

/** The state of My VN list. The session is its only source, so there is nothing to `combine` yet (lot L7). */
class VnListViewModel(
    sessionRepository: SessionRepository,
    errorReporter: ErrorReporter,
    dispatchers: AppDispatchers,
) : ViewModel() {
    private val exceptionHandler =
        errorReportingExceptionHandler(
            errorReporter = errorReporter,
            reportScope = CoroutineScope(viewModelScope.coroutineContext + dispatchers.io),
        )

    val uiState: StateFlow<VnListUiState> =
        sessionRepository.session
            .map(::toUiState)
            .flowOn(dispatchers.io)
            .stateIn(
                scope = viewModelScope + exceptionHandler,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = VnListUiState.Loading,
            )
}

private fun toUiState(session: Session): VnListUiState =
    when (session) {
        Session.NotConnected -> VnListUiState.NotConnected
        is Session.Connected -> VnListUiState.Empty
        is Session.Expired -> VnListUiState.TokenRejected
    }
