package org.vndba.feature.login

/** [Unreadable]: the session could not be read, and nothing was on the screen (ARCH-STATE-25). */
enum class LoginStatus { Loading, Unreadable, NotConnected, Connected, Expired }

enum class LoginOperation { Idle, Checking, ConfirmingLogout, LoggingOut }

enum class LoginFailure { Rejected, Offline, RateLimited, Server, Unexpected, LogOutFailed }

/** What the Screen shows (ARCH-STATE-7). The token is never a property of this class (`ARCH-STATE-4`). */
data class LoginUiState(
    val status: LoginStatus,
    val username: String,
    val userId: String,
    val canReadList: Boolean,
    val canEditList: Boolean,
    val tokenVisible: Boolean,
    /** The field is not blank and no operation runs. */
    val canLogIn: Boolean,
    val operation: LoginOperation,
    val failure: LoginFailure?,
    /** The page of VNDB that creates a token. */
    val tokenPageUrl: String,
    /** The session could not be read again. The screen keeps what it shows, under a banner. */
    val hasReadFailed: Boolean,
) {
    companion object {
        /** The state before the session is read. */
        fun loading(tokenPageUrl: String): LoginUiState =
            LoginUiState(
                status = LoginStatus.Loading,
                username = "",
                userId = "",
                canReadList = false,
                canEditList = false,
                tokenVisible = false,
                canLogIn = false,
                operation = LoginOperation.Idle,
                failure = null,
                tokenPageUrl = tokenPageUrl,
                hasReadFailed = false,
            )
    }
}
