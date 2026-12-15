package org.vndba.domain.designsystem.message

import androidx.compose.runtime.Immutable

/**
 * The type of the `message` field of a `uiState` (`ARCH-STATE-8`). A screen declares its own `XxxMessageUiState` (for
 * example a sealed interface with one object per message) that implements it, so that a ViewModel test can assert the
 * kind of message and the UI shows its [text].
 */
@Immutable
interface MessageUiState {
    val text: UiText
}
