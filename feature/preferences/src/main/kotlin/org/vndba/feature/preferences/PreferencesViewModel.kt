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
import org.vndba.core.logging.ReadResult
import org.vndba.core.logging.errorReportingExceptionHandler
import org.vndba.core.logging.orDefaultReporting
import org.vndba.core.logging.readReporting
import org.vndba.data.config.RemoteConfigRepository
import org.vndba.data.config.model.RemoteConfig
import org.vndba.data.preferences.PreferencesRepository
import org.vndba.data.preferences.model.Consent
import org.vndba.support.vndbmodel.Language
import org.vndba.support.vndbmodel.Platform

private const val STOP_TIMEOUT_MS = 5_000L

/** The state of the Preferences screen. A control shows the stored value, so a failed write leaves it where it was. */
class PreferencesViewModel(
    private val repository: PreferencesRepository,
    remoteConfigRepository: RemoteConfigRepository,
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

    /** Each change reads again a source that has failed (`ARCH-STATE-25`). */
    private val retries = MutableStateFlow(0)

    private val choices: Flow<ReadResult<PreferencesChoices>> =
        repository.preferences.map { it.toChoices() }.readReporting(errorReporter, retries)

    private val privacyPolicyUrl: Flow<String> =
        remoteConfigRepository.config
            .orDefaultReporting(
                errorReporter,
                RemoteConfig.Default,
            ).map { it.privacyPolicyUrl }

    val uiState: StateFlow<PreferencesUiState> =
        combine(choices, privacyPolicyUrl, message) { choices, privacyPolicyUrl, message ->
            PreferencesUiState(choices.value, privacyPolicyUrl, message, hasReadFailed = choices.failure != null)
        }.flowOn(dispatchers.io)
            .stateIn(
                scope = viewModelScope + exceptionHandler,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue =
                    PreferencesUiState(
                        choices = null,
                        privacyPolicyUrl = RemoteConfig.Default.privacyPolicyUrl,
                        message = null,
                    ),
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

    /** The "Retry" buttons of preferences that could not be read. */
    fun onRetry() = retries.update { it + 1 }

    fun onMessageShown() = message.update { null }

    @Suppress("TooGenericExceptionCaught") // Any failure of a write is shown.
    private suspend fun save(change: PreferenceChange) {
        try {
            store(change)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            message.update { PreferencesMessageUiState.SaveFailed }
            errorReporter.capture(e)
        }
    }

    private suspend fun store(change: PreferenceChange) =
        when (change) {
            is PreferenceChange.Theme -> {
                repository.setThemeMode(change.mode.toData())
            }

            is PreferenceChange.DynamicColors -> {
                repository.setDynamicColors(change.enabled)
            }

            is PreferenceChange.Titles -> {
                repository.setTitlesLanguage(change.language.toData())
            }

            is PreferenceChange.Spoilers -> {
                repository.setSpoilerLevel(change.level.toData())
            }

            is PreferenceChange.SpoilIfFinished -> {
                repository.setSpoilIfFinished(change.enabled)
            }

            is PreferenceChange.Sexual -> {
                repository.setSexualLevel(change.level.toData())
            }

            is PreferenceChange.Violence -> {
                repository.setViolenceLevel(change.level.toData())
            }

            is PreferenceChange.ReleaseLanguages -> {
                repository.setDefaultReleaseLanguages(
                    change.codes.map(Language::of).toSet(),
                )
            }

            is PreferenceChange.ReleasePlatforms -> {
                repository.setDefaultReleasePlatforms(
                    change.codes.map(Platform::of).toSet(),
                )
            }

            is PreferenceChange.ResetFilters -> {
                repository.setResetFiltersAtStartup(change.enabled)
            }

            is PreferenceChange.CrashReports -> {
                repository.setCrashReports(consentOf(change.enabled))
            }
        }

    private fun consentOf(enabled: Boolean): Consent = if (enabled) Consent.Granted else Consent.Denied
}
