package org.vndba.domain.designsystem.message

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Shows [message] in a snackbar. One helper for every screen, so that no screen writes its own effect
 * (`ARCH-STATE-8`, `ARCH-STATE-16`).
 *
 * - [onMessageShown] is called as soon as the snackbar is about to be shown, not when it is gone: the message counts
 *   as seen once it is displayed, and the ViewModel sets it back to null. The snackbar is launched in a scope of the
 *   composition, so clearing the message does not cancel it.
 * - The snackbar can be dismissed by the user. It has an action only when [MessageUiState.actionLabel] is set; a tap on
 *   it calls [onAction] with the message. It then stays longer, but it goes away by itself too.
 * - A new message replaces the one on screen. Leaving the composition removes the snackbar.
 */
@Composable
fun MessageEffect(
    message: MessageUiState?,
    snackbarHostState: SnackbarHostState,
    onMessageShown: () -> Unit,
    onAction: (MessageUiState) -> Unit = {},
) {
    val text = message?.text?.asString()
    val actionLabel = message?.actionLabel?.asString()
    val scope = rememberCoroutineScope()
    val currentOnMessageShown by rememberUpdatedState(onMessageShown)
    val currentOnAction by rememberUpdatedState(onAction)
    LaunchedEffect(message) {
        if (message != null && text != null) {
            scope.postMessage(snackbarHostState, text, actionLabel, currentOnMessageShown) { currentOnAction(message) }
        }
    }
}

/**
 * Replaces the snackbar on screen by [text], consumes the message with [onMessageShown] before the new snackbar is
 * shown, and calls [onAction] if the user taps the action. Returns the job of the snackbar.
 */
internal fun CoroutineScope.postMessage(
    host: SnackbarHostState,
    text: String,
    actionLabel: String?,
    onMessageShown: () -> Unit,
    onAction: () -> Unit,
): Job {
    host.currentSnackbarData?.dismiss()
    onMessageShown()
    return launch {
        // The default of Material keeps a snackbar with an action until the user removes it.
        val duration = if (actionLabel == null) SnackbarDuration.Short else SnackbarDuration.Long
        val result = host.showSnackbar(text, actionLabel, withDismissAction = true, duration = duration)
        if (result == SnackbarResult.ActionPerformed) onAction()
    }
}
