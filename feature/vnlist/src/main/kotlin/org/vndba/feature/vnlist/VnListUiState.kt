package org.vndba.feature.vnlist

import org.vndba.domain.designsystem.message.UiText

/** What the body of the screen shows. */
enum class VnListScreenStatus { Loading, NotConnected, TokenRejected, FirstSync, FirstSyncFailed, Empty, Content }

/** The failure of the last synchronisation, ready to be shown. */
data class VnListFailureUi(
    val isOffline: Boolean,
    val title: UiText,
    val message: UiText,
)

/** What the Screen shows (ARCH-STATE-7). */
data class VnListUiState(
    val status: VnListScreenStatus,
    val isRefreshing: Boolean = false,
    val showLimitedAccess: Boolean = false,
    val failure: VnListFailureUi? = null,
    /** The number of entries. Not null for [VnListScreenStatus.Content] only. */
    val count: UiText? = null,
    /** The age of the list, or why it is incomplete. Not null for [VnListScreenStatus.Content] only. */
    val detail: UiText? = null,
    /** The page of VNDB that creates a token. */
    val tokenPageUrl: String,
)
