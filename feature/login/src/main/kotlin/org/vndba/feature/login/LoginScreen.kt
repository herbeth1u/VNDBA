@file:Suppress("TooManyFunctions") // One function per block of the screen, and its previews.

package org.vndba.feature.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.editableText
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import org.vndba.core.ui.components.LoadingBar
import org.vndba.domain.designsystem.components.AppTopBar
import org.vndba.domain.designsystem.icons.AppIcon
import org.vndba.domain.designsystem.state.ReadFailedBanner
import org.vndba.domain.designsystem.state.ReadFailedState
import org.vndba.domain.designsystem.theme.VndbaTheme

/** Text screens cap their content width (`UI-7`). The cap includes the padding. */
private val ContentMaxWidth = 640.dp

/**
 * The Login screen. It has a Scaffold and no ViewModel (ARCH-STATE-9). The Scaffold applies the system bar insets and
 * the content moves above the keyboard (UI-1).
 *
 * [token] is the state of the field and comes from its own `StateFlow`, not from [uiState] (ARCH-STATE-4). The field
 * never asks for focus, so the keyboard does not open by itself.
 */
@Suppress("LongParameterList") // One callback per action of the screen, as the specification of lot L4 lists them.
@Composable
fun LoginScreen(
    uiState: LoginUiState,
    token: TextFieldState,
    onRetry: () -> Unit,
    onToggleTokenVisible: () -> Unit,
    onLogIn: () -> Unit,
    onCreateToken: () -> Unit,
    onLogOutRequested: () -> Unit,
    onLogOutConfirmed: () -> Unit,
    onLogOutDismissed: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { AppTopBar(title = stringResource(R.string.login_title), onBack = onBack) },
    ) { innerPadding ->
        if (uiState.status == LoginStatus.Loading) {
            LoadingBar(modifier = Modifier.padding(innerPadding))
        } else if (uiState.status == LoginStatus.Unreadable) {
            ReadFailedState(onRetry = onRetry, modifier = Modifier.padding(innerPadding))
        } else {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                        .imePadding()
                        .wrapContentWidth(Alignment.CenterHorizontally)
                        .widthIn(max = ContentMaxWidth)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (uiState.hasReadFailed) ReadFailedBanner(onRetry = onRetry)
                StatusBlock(uiState)
                if (uiState.status == LoginStatus.Connected) {
                    PermissionsBlock(canReadList = uiState.canReadList, canEditList = uiState.canEditList)
                    WarningCards(canReadList = uiState.canReadList, canEditList = uiState.canEditList)
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FormTitle(uiState.status)
                    TokenField(uiState, token, onToggleTokenVisible, onLogIn)
                    FormButtons(uiState, onLogIn, onCreateToken)
                }
                if (uiState.status != LoginStatus.NotConnected) {
                    OutlinedButton(onClick = onLogOutRequested, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.login_button_log_out))
                    }
                }
            }
        }
    }
    if (uiState.operation == LoginOperation.ConfirmingLogout || uiState.operation == LoginOperation.LoggingOut) {
        LogOutDialog(
            working = uiState.operation == LoginOperation.LoggingOut,
            onConfirm = onLogOutConfirmed,
            onDismiss = onLogOutDismissed,
        )
    }
}

@Composable
private fun StatusBlock(uiState: LoginUiState) {
    if (uiState.status == LoginStatus.Expired) {
        MessageCard(
            title = stringResource(R.string.login_expired_title),
            message = stringResource(R.string.login_expired_message),
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        )
    }
    val connected = uiState.status != LoginStatus.NotConnected
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text =
                if (connected) {
                    stringResource(R.string.login_status_connected, uiState.username)
                } else {
                    stringResource(R.string.login_status_not_connected_title)
                },
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            text =
                if (connected) {
                    stringResource(R.string.login_status_user_id, uiState.userId)
                } else {
                    stringResource(R.string.login_status_not_connected_message)
                },
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun PermissionsBlock(
    canReadList: Boolean,
    canEditList: Boolean,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.login_permissions_title),
            style = MaterialTheme.typography.titleMedium,
        )
        PermissionRow(label = stringResource(R.string.login_permission_read), allowed = canReadList)
        PermissionRow(label = stringResource(R.string.login_permission_edit), allowed = canEditList)
    }
}

@Composable
private fun PermissionRow(
    label: String,
    allowed: Boolean,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(text = label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Text(
            text =
                stringResource(
                    if (allowed) R.string.login_permission_allowed else R.string.login_permission_denied,
                ),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

/** One card per missing permission, the reading of the list first. */
@Composable
private fun WarningCards(
    canReadList: Boolean,
    canEditList: Boolean,
) {
    if (!canReadList) {
        MessageCard(
            title = stringResource(R.string.login_warning_read_title),
            message = stringResource(R.string.login_warning_read_message),
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        )
    }
    if (!canEditList) {
        MessageCard(
            title = stringResource(R.string.login_warning_write_title),
            message = stringResource(R.string.login_warning_write_message),
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        )
    }
}

@Composable
private fun MessageCard(
    title: String,
    message: String,
    containerColor: Color,
    contentColor: Color,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor, contentColor = contentColor),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(text = message, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun FormTitle(status: LoginStatus) {
    Text(
        text =
            stringResource(
                when (status) {
                    LoginStatus.Connected -> R.string.login_form_title_connected

                    LoginStatus.Expired -> R.string.login_form_title_expired

                    LoginStatus.Loading, LoginStatus.Unreadable, LoginStatus.NotConnected,
                    -> R.string.login_form_title_not_connected
                },
            ),
        style = MaterialTheme.typography.titleMedium,
    )
}

/** The field is disabled while an operation runs, so the text cannot change under it. */
@Composable
private fun TokenField(
    uiState: LoginUiState,
    token: TextFieldState,
    onToggleTokenVisible: () -> Unit,
    onLogIn: () -> Unit,
) {
    OutlinedSecureTextField(
        state = token,
        modifier = Modifier.fillMaxWidth().then(if (uiState.tokenVisible) Modifier else Modifier.maskedText(token)),
        enabled = uiState.operation == LoginOperation.Idle,
        label = { Text(stringResource(R.string.login_token_label)) },
        trailingIcon = { TokenVisibilityButton(visible = uiState.tokenVisible, onClick = onToggleTokenVisible) },
        supportingText = {
            Text(
                text = stringResource(uiState.failure?.textRes() ?: R.string.login_token_hint),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        isError = uiState.failure != null,
        // `Hidden`, not the default: the default can show the last character typed.
        textObfuscationMode = if (uiState.tokenVisible) TextObfuscationMode.Visible else TextObfuscationMode.Hidden,
        // The password type keeps the keyboard from learning the token (SEC-2).
        keyboardOptions =
            KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
            ),
        onKeyboardAction = { onLogIn() },
    )
}

/** A masked secure field still gives its clear text to the accessibility services: this gives them the mask (SEC-2). */
private fun Modifier.maskedText(state: TextFieldState): Modifier =
    semantics { editableText = AnnotatedString("•".repeat(state.text.length)) }

@Composable
private fun TokenVisibilityButton(
    visible: Boolean,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick) {
        Icon(
            painter = (if (visible) AppIcon.VisibilityOff else AppIcon.Visibility).painter(),
            contentDescription =
                stringResource(if (visible) R.string.login_token_hide else R.string.login_token_show),
        )
    }
}

@Composable
private fun FormButtons(
    uiState: LoginUiState,
    onLogIn: () -> Unit,
    onCreateToken: () -> Unit,
) {
    Button(onClick = onLogIn, modifier = Modifier.fillMaxWidth(), enabled = uiState.canLogIn) {
        Text(
            stringResource(
                if (uiState.operation == LoginOperation.Checking) {
                    R.string.login_button_checking
                } else {
                    R.string.login_button_log_in
                },
            ),
        )
    }
    TextButton(onClick = onCreateToken, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.login_button_create_token))
    }
}

@Composable
private fun LogOutDialog(
    working: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.login_logout_dialog_title)) },
        text = {
            Text(
                text = stringResource(R.string.login_logout_dialog_message),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !working) {
                Text(
                    stringResource(
                        if (working) R.string.login_logout_dialog_working else R.string.login_logout_dialog_confirm,
                    ),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !working) {
                Text(stringResource(R.string.login_logout_dialog_cancel))
            }
        },
    )
}

private fun LoginFailure.textRes(): Int =
    when (this) {
        LoginFailure.Rejected -> R.string.login_failure_rejected
        LoginFailure.Offline -> R.string.login_failure_offline
        LoginFailure.RateLimited -> R.string.login_failure_rate_limited
        LoginFailure.Server -> R.string.login_failure_server
        LoginFailure.Unexpected -> R.string.login_failure_unexpected
        LoginFailure.LogOutFailed -> R.string.login_failure_log_out
    }

private val PreviewNotConnected = LoginUiState.loading(tokenPageUrl = "").copy(status = LoginStatus.NotConnected)

private val PreviewConnected =
    LoginUiState.loading(tokenPageUrl = "").copy(
        status = LoginStatus.Connected,
        username = "alice",
        userId = "u1",
        canReadList = true,
        canEditList = true,
    )

@Composable
private fun LoginScreenPreview(uiState: LoginUiState) {
    VndbaTheme(dynamicColor = false) {
        LoginScreen(
            uiState = uiState,
            token = TextFieldState(),
            onRetry = {},
            onToggleTokenVisible = {},
            onLogIn = {},
            onCreateToken = {},
            onLogOutRequested = {},
            onLogOutConfirmed = {},
            onLogOutDismissed = {},
            onBack = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun LoginScreenNotConnected() = LoginScreenPreview(PreviewNotConnected)

@PreviewLightDark
@Composable
private fun LoginScreenConnected() = LoginScreenPreview(PreviewConnected)

@PreviewLightDark
@Composable
private fun LoginScreenWithoutRead() = LoginScreenPreview(PreviewConnected.copy(canReadList = false))

@PreviewLightDark
@Composable
private fun LoginScreenWithoutWrite() = LoginScreenPreview(PreviewConnected.copy(canEditList = false))

@PreviewLightDark
@Composable
private fun LoginScreenWithoutAny() =
    LoginScreenPreview(PreviewConnected.copy(canReadList = false, canEditList = false))

@PreviewLightDark
@Composable
private fun LoginScreenExpired() = LoginScreenPreview(PreviewConnected.copy(status = LoginStatus.Expired))

@PreviewLightDark
@Composable
private fun LoginScreenUnreadable() =
    LoginScreenPreview(PreviewNotConnected.copy(status = LoginStatus.Unreadable, hasReadFailed = true))

@PreviewLightDark
@Composable
private fun LoginScreenWithReadFailure() = LoginScreenPreview(PreviewConnected.copy(hasReadFailed = true))

@PreviewLightDark
@Composable
private fun LoginScreenConfirmLogout() =
    LoginScreenPreview(PreviewConnected.copy(operation = LoginOperation.ConfirmingLogout))
