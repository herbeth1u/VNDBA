package org.vndba.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import org.vndba.core.common.AppDispatchers
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.logging.errorReportingExceptionHandler
import org.vndba.core.logging.onEachReporting
import org.vndba.data.session.SessionRepository
import org.vndba.data.session.model.Session
import org.vndba.data.vnlist.model.VnListSyncTrigger
import org.vndba.domain.vnlist.SyncVnListUseCase

private const val STOP_TIMEOUT_MS = 5_000L

/**
 * The state of the whole app and the host of the startup reactions (ADR 0020, ARCH-STATE-17).
 *
 * A reaction is a flow of a `:data` module whose effect runs through `onEachReporting`, built here from the repository
 * and the use case that are constructor parameters, and it is an input of the `combine` that builds [uiState]: nothing
 * is collected in a separate coroutine, collecting [uiState] runs the reactions. The one reaction synchronises the list
 * of a connected session (ADR 0027): at the start of the app, after a login, and at a return to the foreground, when
 * [uiState] is collected again.
 *
 * Everything upstream of [uiState] runs on the IO dispatcher (ARCH-STATE-18), so an effect never blocks the main
 * thread, and an exception that nothing caught is reported and does not crash the app (ARCH-STATE-19).
 */
class AppViewModel(
    sessionRepository: SessionRepository,
    private val syncVnList: SyncVnListUseCase,
    errorReporter: ErrorReporter,
    private val dispatchers: AppDispatchers,
) : ViewModel() {
    private val exceptionHandler =
        errorReportingExceptionHandler(
            errorReporter = errorReporter,
            reportScope = CoroutineScope(viewModelScope.coroutineContext + dispatchers.io),
        )

    private val screen: Flow<AppScreen> = flowOf(AppScreen.Main)

    /** The effect only starts the synchronisation, so the gate never waits for the network (ARCH-STATE-17). */
    private val sessionReaction: Flow<Session> =
        sessionRepository.session.onEachReporting(errorReporter) { session ->
            if (session is Session.Connected) {
                viewModelScope.launch(exceptionHandler + dispatchers.io) { syncVnList(VnListSyncTrigger.Automatic) }
            }
        }

    val uiState: StateFlow<AppUiState> =
        combine(screen, sessionReaction) { screen, _ -> AppUiState(screen = screen) }
            .flowOn(dispatchers.io)
            .stateIn(
                scope = viewModelScope + exceptionHandler,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = AppUiState(screen = AppScreen.Loading),
            )
}
