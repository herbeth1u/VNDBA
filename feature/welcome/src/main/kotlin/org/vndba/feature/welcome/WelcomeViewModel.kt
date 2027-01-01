package org.vndba.feature.welcome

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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.withContext
import org.vndba.core.common.AppDispatchers
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.logging.errorReportingExceptionHandler
import org.vndba.core.logging.orDefaultReporting
import org.vndba.data.config.RemoteConfigRepository
import org.vndba.data.config.model.RemoteConfig
import org.vndba.data.preferences.PreferencesRepository
import org.vndba.data.preferences.model.Consent

private const val STOP_TIMEOUT_MS = 5_000L

/**
 * The state of the Welcome screen. It only stores the choice: `AppViewModel` reacts to the stored value, shows the four
 * destinations, and starts or stops the crash reports.
 */
class WelcomeViewModel(
    private val preferencesRepository: PreferencesRepository,
    remoteConfigRepository: RemoteConfigRepository,
    private val errorReporter: ErrorReporter,
    private val dispatchers: AppDispatchers,
) : ViewModel() {
    private val exceptionHandler =
        errorReportingExceptionHandler(
            errorReporter = errorReporter,
            reportScope = CoroutineScope(viewModelScope.coroutineContext + dispatchers.io),
        )

    private val saving = MutableStateFlow(false)
    private val message = MutableStateFlow<WelcomeMessageUiState?>(null)

    private val config: Flow<RemoteConfig> =
        remoteConfigRepository.config.orDefaultReporting(errorReporter, RemoteConfig.Default)

    val uiState: StateFlow<WelcomeUiState> =
        combine(config, saving, message) { config, saving, message ->
            WelcomeUiState(privacyPolicyUrl = config.privacyPolicyUrl, canChoose = !saving, message = message)
        }.flowOn(dispatchers.io)
            .stateIn(
                scope = viewModelScope + exceptionHandler,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue =
                    WelcomeUiState(RemoteConfig.Default.privacyPolicyUrl, canChoose = true, message = null),
            )

    fun onAccept() = choose(Consent.Granted)

    fun onDecline() = choose(Consent.Denied)

    fun onMessageShown() = message.update { null }

    /** The first of two quick taps wins. A write that has started ends, even when the app is closed. */
    @Suppress("TooGenericExceptionCaught") // Any failure of the write is shown.
    private fun choose(consent: Consent) {
        if (!saving.compareAndSet(expect = false, update = true)) return
        viewModelScope.launch(exceptionHandler + dispatchers.io) {
            try {
                withContext(NonCancellable) { preferencesRepository.setCrashReports(consent) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message.update { WelcomeMessageUiState.SaveFailed }
                errorReporter.capture(e)
            } finally {
                saving.update { false }
            }
        }
    }
}
