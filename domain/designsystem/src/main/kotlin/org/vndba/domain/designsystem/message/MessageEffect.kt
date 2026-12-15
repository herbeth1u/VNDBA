package org.vndba.domain.designsystem.message

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState

/**
 * Shows [message] in a snackbar and calls [onMessageShown] when the snackbar is gone, which makes the ViewModel set the
 * message back to null (`ARCH-STATE-8`). One helper for every screen, so that no screen writes its own effect.
 *
 * A new message replaces the one on screen. The same message is not shown twice in a row without [onMessageShown] in
 * between, because the effect is keyed on the message.
 */
@Composable
fun MessageEffect(
    message: MessageUiState?,
    snackbarHostState: SnackbarHostState,
    onMessageShown: () -> Unit,
) {
    val text = message?.text?.asString()
    val currentOnMessageShown by rememberUpdatedState(onMessageShown)
    LaunchedEffect(message) {
        if (text != null) snackbarHostState.showMessage(text) { currentOnMessageShown() }
    }
}

/**
 * Suspends while [text] is on screen, then calls [onMessageShown]. If the caller is cancelled first (a newer message
 * replaced this one), [onMessageShown] is not called: the ViewModel has already moved on.
 */
internal suspend fun SnackbarHostState.showMessage(
    text: String,
    onMessageShown: () -> Unit,
) {
    showSnackbar(text)
    onMessageShown()
}
