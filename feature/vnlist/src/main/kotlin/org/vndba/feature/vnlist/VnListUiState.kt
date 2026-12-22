package org.vndba.feature.vnlist

/** What the Screen shows (ARCH-STATE-7). [Empty] is the state of a connected user until lot L7 brings the real list. */
enum class VnListUiState { Loading, NotConnected, TokenRejected, Empty }
