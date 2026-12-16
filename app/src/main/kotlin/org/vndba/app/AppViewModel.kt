package org.vndba.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.plus
import org.vndba.core.common.AppDispatchers
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.logging.errorReportingExceptionHandler

private const val STOP_TIMEOUT_MS = 5_000L

/**
 * The state of the whole app and the host of the startup reactions (ADR 0020, ARCH-STATE-17).
 *
 * A reaction is a flow of a `:data` module whose effect runs through `onEachReporting`, built here from the repository
 * and the use case that are constructor parameters, and it is an input of the `combine` that builds [uiState]: nothing
 * is collected in a separate coroutine, collecting [uiState] runs the reactions. Lot LA defines no reaction, so the
 * gate has no input yet and [uiState] has no `combine` yet: the first reaction of a later lot adds both.
 *
 * Everything upstream of [uiState] runs on the IO dispatcher (ARCH-STATE-18), so an effect never blocks the main
 * thread, and an exception that nothing caught is reported and does not crash the app (ARCH-STATE-19).
 */
class AppViewModel(
    errorReporter: ErrorReporter,
    dispatchers: AppDispatchers,
) : ViewModel() {
    private val exceptionHandler =
        errorReportingExceptionHandler(
            errorReporter = errorReporter,
            reportScope = CoroutineScope(viewModelScope.coroutineContext + dispatchers.io),
        )

    private val screen: Flow<AppScreen> = flowOf(AppScreen.Main)

    val uiState: StateFlow<AppUiState> =
        screen
            .map { AppUiState(screen = it) }
            .flowOn(dispatchers.io)
            .stateIn(
                scope = viewModelScope + exceptionHandler,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = AppUiState(screen = AppScreen.Loading),
            )
}
