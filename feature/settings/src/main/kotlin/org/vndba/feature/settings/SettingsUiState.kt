package org.vndba.feature.settings

/**
 * What the second line of the account row says. [LimitedAccess] is a token without `listread` or `listwrite`, and
 * [Unreadable] a session that was never read (ARCH-STATE-25).
 */
enum class AccountRowStatus { Loading, Unreadable, NotConnected, Connected, LimitedAccess, Expired }

/** What the Screen shows (ARCH-STATE-7). [username] is empty when no account is known. */
data class SettingsUiState(
    val accountStatus: AccountRowStatus,
    val username: String,
    /** The session could not be read: a banner above the rows, which stay. */
    val hasReadFailed: Boolean = false,
)
