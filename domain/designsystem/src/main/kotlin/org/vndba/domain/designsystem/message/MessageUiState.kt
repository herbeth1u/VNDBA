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

    /**
     * The label of the snackbar action, or null for no action. Plain data like [text]: every message states it (an
     * `override val actionLabel = null` for a message without action). The callback is not part of the state: the
     * screen gives it to `MessageEffect`, which calls it with this message when the user taps the action.
     */
    val actionLabel: UiText?
}
