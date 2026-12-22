package org.vndba.feature.settings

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

/** The state of the Settings hub. The session is its only source, so there is nothing to `combine` yet (lot L6). */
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

    val uiState: StateFlow<SettingsUiState> =
        sessionRepository.session
            .map(::toUiState)
            .flowOn(dispatchers.io)
            .stateIn(
                scope = viewModelScope + exceptionHandler,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = SettingsUiState(AccountRowStatus.Loading, username = ""),
            )
}

private fun toUiState(session: Session): SettingsUiState =
    when (session) {
        Session.NotConnected -> {
            SettingsUiState(AccountRowStatus.NotConnected, username = "")
        }

        is Session.Connected -> {
            val permissions = session.account.permissions
            val status =
                if (permissions.listRead && permissions.listWrite) {
                    AccountRowStatus.Connected
                } else {
                    AccountRowStatus.LimitedAccess
                }
            SettingsUiState(status, session.account.username)
        }

        is Session.Expired -> {
            SettingsUiState(AccountRowStatus.Expired, session.account.username)
        }
    }
