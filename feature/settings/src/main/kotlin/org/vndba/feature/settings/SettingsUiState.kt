package org.vndba.feature.settings

/** What the second line of the account row says. [LimitedAccess] is a token without `listread` or `listwrite`. */
enum class AccountRowStatus { Loading, NotConnected, Connected, LimitedAccess, Expired }

/** What the Screen shows (ARCH-STATE-7). [username] is empty when no account is known. */
data class SettingsUiState(
    val accountStatus: AccountRowStatus,
    val username: String,
)
