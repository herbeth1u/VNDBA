package org.vndba.feature.preferences

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.vndba.core.common.AppDispatchers
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.logging.ExpectedFailure
import org.vndba.core.logging.errorReportingExceptionHandler
import org.vndba.data.preferences.PreferencesRepository

private const val STOP_TIMEOUT_MS = 5_000L

/** The state of the Preferences screen. A control shows the stored value, so a failed write leaves it where it was. */
class PreferencesViewModel(
    private val repository: PreferencesRepository,
    private val errorReporter: ErrorReporter,
    private val dispatchers: AppDispatchers,
) : ViewModel() {
    private val exceptionHandler =
        errorReportingExceptionHandler(
            errorReporter = errorReporter,
            reportScope = CoroutineScope(viewModelScope.coroutineContext + dispatchers.io),
        )

    /** Its waiters are served in the order of their calls. */
    private val writes = Mutex()

    private val message = MutableStateFlow<PreferencesMessageUiState?>(null)

    private val choices: Flow<PreferencesChoices> = repository.preferences.map { it.toChoices() }

    val uiState: StateFlow<PreferencesUiState> =
        combine(choices, message, ::PreferencesUiState)
            .flowOn(dispatchers.io)
            .stateIn(
                scope = viewModelScope + exceptionHandler,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = PreferencesUiState(choices = null, message = null),
            )

    /**
     * Saves [change] at once. The lock is asked on the main dispatcher, before the change of dispatcher: asked on the
     * IO one, two quick taps ask for it from two threads and can be saved in the wrong order (an exception to
     * `ARCH-STATE-18`, ADR 0031). A write that has started ends, even when the screen is closed.
     */
    fun onChange(change: PreferenceChange) {
        viewModelScope.launch(exceptionHandler) {
            writes.withLock {
                withContext(NonCancellable + dispatchers.io) { save(change) }
            }
        }
    }

    fun onMessageShown() = message.update { null }

    @Suppress("TooGenericExceptionCaught") // Any failure of a write is shown.
    private suspend fun save(change: PreferenceChange) {
        try {
            store(change)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            message.update { PreferencesMessageUiState.SaveFailed }
            reportUnexpected(e)
        }
    }

    private suspend fun reportUnexpected(exception: Exception) {
        if (exception !is ExpectedFailure) errorReporter.capture(exception)
    }

    private suspend fun store(change: PreferenceChange) =
        when (change) {
            is PreferenceChange.Theme -> repository.setThemeMode(change.mode)
            is PreferenceChange.DynamicColors -> repository.setDynamicColors(change.enabled)
            is PreferenceChange.Titles -> repository.setTitlesLanguage(change.language)
            is PreferenceChange.Spoilers -> repository.setSpoilerLevel(change.level)
            is PreferenceChange.SpoilIfFinished -> repository.setSpoilIfFinished(change.enabled)
            is PreferenceChange.Sexual -> repository.setSexualLevel(change.level)
            is PreferenceChange.Violence -> repository.setViolenceLevel(change.level)
            is PreferenceChange.ResetFilters -> repository.setResetFiltersAtStartup(change.enabled)
        }
}
