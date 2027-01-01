package org.vndba.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.plus
import org.vndba.core.common.AppDispatchers
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.logging.ReadResult
import org.vndba.core.logging.errorReportingExceptionHandler
import org.vndba.core.logging.readReporting
import org.vndba.data.session.SessionRepository
import org.vndba.data.session.model.Session

private const val STOP_TIMEOUT_MS = 5_000L

/** The state of the Settings hub. The session is its only source, so there is nothing to `combine`. */
class SettingsViewModel(
    sessionRepository: SessionRepository,
    errorReporter: ErrorReporter,
    dispatchers: AppDispatchers,
) : ViewModel() {
    private val exceptionHandler =
        errorReportingExceptionHandler(
            errorReporter = errorReporter,
            reportScope = CoroutineScope(viewModelScope.coroutineContext + dispatchers.io),
        )

    /** Each change reads again a source that has failed (`ARCH-STATE-25`). */
    private val retries = MutableStateFlow(0)

    val uiState: StateFlow<SettingsUiState> =
        sessionRepository.session
            .readReporting(errorReporter, retries)
            .map(::toUiState)
            .flowOn(dispatchers.io)
            .stateIn(
                scope = viewModelScope + exceptionHandler,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = SettingsUiState(AccountRowStatus.Loading, username = ""),
            )

    /** The "Retry" button of a session that could not be read. */
    fun onRetry() = retries.update { it + 1 }
}

private fun toUiState(result: ReadResult<Session>): SettingsUiState {
    val hasReadFailed = result.failure != null
    return when (val session = result.value) {
        null -> {
            SettingsUiState(AccountRowStatus.Unreadable, username = "", hasReadFailed)
        }

        Session.NotConnected -> {
            SettingsUiState(AccountRowStatus.NotConnected, username = "", hasReadFailed)
        }

        is Session.Connected -> {
            val permissions = session.account.permissions
            val status =
                if (permissions.listRead && permissions.listWrite) {
                    AccountRowStatus.Connected
                } else {
                    AccountRowStatus.LimitedAccess
                }
            SettingsUiState(status, session.account.username, hasReadFailed)
        }

        is Session.Expired -> {
            SettingsUiState(AccountRowStatus.Expired, session.account.username, hasReadFailed)
        }
    }
}
