package org.vndba.feature.login

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.withContext
import org.vndba.core.common.AppDispatchers
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.logging.ReadResult
import org.vndba.core.logging.errorReportingExceptionHandler
import org.vndba.core.logging.orDefaultReporting
import org.vndba.core.logging.readReporting
import org.vndba.core.network.NetworkException
import org.vndba.data.config.RemoteConfigRepository
import org.vndba.data.config.model.RemoteConfig
import org.vndba.data.session.SessionRepository
import org.vndba.data.session.model.Account
import org.vndba.data.session.model.Session
import org.vndba.domain.session.LogInUseCase
import org.vndba.domain.session.LogOutUseCase

private const val STOP_TIMEOUT_MS = 5_000L

/** The state of the Login screen. The token is in [token] only: no `SavedStateHandle`, no state, no log (`SEC-2`). */
class LoginViewModel(
    sessionRepository: SessionRepository,
    remoteConfigRepository: RemoteConfigRepository,
    private val logIn: LogInUseCase,
    private val logOut: LogOutUseCase,
    private val errorReporter: ErrorReporter,
    private val dispatchers: AppDispatchers,
) : ViewModel() {
    private val exceptionHandler =
        errorReportingExceptionHandler(
            errorReporter = errorReporter,
            reportScope = CoroutineScope(viewModelScope.coroutineContext + dispatchers.io),
        )

    /**
     * The state of the field (`ARCH-STATE-3`, `ARCH-STATE-4`): public, read by the Route, edited by the field itself.
     * It is never saved and never logged: its `toString` holds the text (`SEC-2`). [uiState] derives `canLogIn` from
     * it and nothing else.
     */
    val token: StateFlow<TextFieldState> = MutableStateFlow(TextFieldState()).asStateFlow()

    private val tokenVisible = MutableStateFlow(false)
    private val operation = MutableStateFlow(LoginOperation.Idle)
    private val failure = MutableStateFlow<LoginFailure?>(null)

    /** Each change reads again a source that has failed (`ARCH-STATE-25`). */
    private val retries = MutableStateFlow(0)

    val uiState: StateFlow<LoginUiState> =
        combine(
            sessionRepository.session.readReporting(errorReporter, retries),
            snapshotFlow { token.value.text.isNotBlank() },
            combine(tokenVisible, operation, failure, ::LoginForm),
            remoteConfigRepository.config.orDefaultReporting(errorReporter, RemoteConfig.Default),
            ::toUiState,
        ).flowOn(dispatchers.io)
            .stateIn(
                scope = viewModelScope + exceptionHandler,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = LoginUiState.loading(RemoteConfig.Default.tokenPageUrl),
            )

    init {
        // The field edits its own state, so there is no callback: a change of the text clears the failure.
        viewModelScope.launch(exceptionHandler + dispatchers.io) {
            snapshotFlow { token.value.text.toString() }.drop(1).collect { failure.update { null } }
        }
    }

    /** The "Retry" buttons of a session that could not be read. */
    fun onRetry() = retries.update { it + 1 }

    fun onToggleTokenVisible() = tokenVisible.update { !it }

    /** The button is disabled for a blank text, but the Done key of the keyboard calls this too. */
    fun onLogIn() {
        val text = token.value.text.toString()
        if (text.isBlank()) return
        runOperation(from = LoginOperation.Idle, to = LoginOperation.Checking, failureOf = ::loginFailureOf) {
            logIn(text)
            clearToken()
            tokenVisible.update { false }
        }
    }

    fun onLogOutRequested() {
        val status = uiState.value.status
        if (status != LoginStatus.Connected && status != LoginStatus.Expired) return
        operation.compareAndSet(LoginOperation.Idle, LoginOperation.ConfirmingLogout)
    }

    fun onLogOutConfirmed() =
        runOperation(
            from = LoginOperation.ConfirmingLogout,
            to = LoginOperation.LoggingOut,
            failureOf = { LoginFailure.LogOutFailed },
        ) { logOut() }

    fun onLogOutDismissed() {
        operation.compareAndSet(LoginOperation.ConfirmingLogout, LoginOperation.Idle)
    }

    /**
     * Runs [block] if the current operation is [from], so one operation runs at a time. A failure becomes UI state, and
     * goes to [ErrorReporter], which ignores an expected one (`ARCH-STATE-20`).
     */
    @Suppress("TooGenericExceptionCaught") // Any failure of a use case is shown: the screen never stays "Checking…".
    private fun runOperation(
        from: LoginOperation,
        to: LoginOperation,
        failureOf: (Exception) -> LoginFailure,
        block: suspend () -> Unit,
    ) {
        if (!operation.compareAndSet(from, to)) return
        failure.update { null }
        viewModelScope.launch(exceptionHandler + dispatchers.io) {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failure.update { failureOf(e) }
                errorReporter.capture(e)
            } finally {
                operation.update { LoginOperation.Idle }
            }
        }
    }

    /**
     * Without the second call, an undo brings the token back in the field. A [TextFieldState] is edited on the main
     * thread only, as the field does.
     */
    private suspend fun clearToken() =
        withContext(Dispatchers.Main) {
            token.value.clearText()
            token.value.undoState.clearHistory()
        }
}

/** What the user did on the screen. One input of `uiState`: `combine` takes five flows at most. */
private data class LoginForm(
    val tokenVisible: Boolean,
    val operation: LoginOperation,
    val failure: LoginFailure?,
)

private fun loginFailureOf(exception: Exception): LoginFailure =
    when (exception) {
        is NetworkException.Unauthorized -> LoginFailure.Rejected
        is NetworkException.Offline -> LoginFailure.Offline
        is NetworkException.RateLimited -> LoginFailure.RateLimited
        is NetworkException.Server -> LoginFailure.Server
        else -> LoginFailure.Unexpected
    }

private fun toUiState(
    session: ReadResult<Session>,
    hasToken: Boolean,
    form: LoginForm,
    config: RemoteConfig,
): LoginUiState {
    val status: LoginStatus
    val account: Account?
    when (val stored = session.value) {
        null -> {
            status = LoginStatus.Unreadable
            account = null
        }

        Session.NotConnected -> {
            status = LoginStatus.NotConnected
            account = null
        }

        is Session.Connected -> {
            status = LoginStatus.Connected
            account = stored.account
        }

        is Session.Expired -> {
            status = LoginStatus.Expired
            account = stored.account
        }
    }
    return LoginUiState(
        status = status,
        username = account?.username.orEmpty(),
        userId = account?.userId.orEmpty(),
        canReadList = account?.permissions?.listRead == true,
        canEditList = account?.permissions?.listWrite == true,
        tokenVisible = form.tokenVisible,
        canLogIn = hasToken && form.operation == LoginOperation.Idle,
        operation = form.operation,
        failure = form.failure,
        tokenPageUrl = config.tokenPageUrl,
        hasReadFailed = session.failure != null,
    )
}
