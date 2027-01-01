package org.vndba.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import org.vndba.domain.designsystem.components.AppTopBar
import org.vndba.domain.designsystem.state.ReadFailedBanner
import org.vndba.domain.designsystem.theme.VndbaTheme

/** Text screens cap their content width (`UI-7`). */
private val ContentMaxWidth = 640.dp

/**
 * The Settings hub: the VNDB account, then the Preferences. It has a Scaffold and no ViewModel (ARCH-STATE-9); the
 * Scaffold applies the insets (UI-1).
 */
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onRetry: () -> Unit,
    onOpenLogin: () -> Unit,
    onOpenPreferences: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { AppTopBar(title = stringResource(R.string.settings_title)) },
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .padding(innerPadding)
                    .fillMaxWidth()
                    .wrapContentWidth(Alignment.CenterHorizontally)
                    .widthIn(max = ContentMaxWidth),
        ) {
            if (uiState.hasReadFailed) ReadFailedBanner(onRetry, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            AccountRow(uiState = uiState, onClick = onOpenLogin)
            PreferencesRow(onClick = onOpenPreferences)
        }
    }
}

@Composable
private fun AccountRow(
    uiState: SettingsUiState,
    onClick: () -> Unit,
) {
    val status = accountStatusText(uiState)
    ListItem(
        onClick = onClick,
        supportingContent = status?.let { { Text(it) } },
    ) {
        Text(stringResource(R.string.settings_account_title))
    }
}

@Composable
private fun PreferencesRow(onClick: () -> Unit) {
    ListItem(
        onClick = onClick,
        supportingContent = { Text(stringResource(R.string.settings_preferences_description)) },
    ) {
        Text(stringResource(R.string.settings_preferences_title))
    }
}

/** Null while the session is not known yet: the row then has no second line. */
@Composable
private fun accountStatusText(uiState: SettingsUiState): String? =
    when (uiState.accountStatus) {
        AccountRowStatus.Loading -> null
        AccountRowStatus.Unreadable -> stringResource(R.string.settings_account_unreadable)
        AccountRowStatus.NotConnected -> stringResource(R.string.settings_account_not_connected)
        AccountRowStatus.Connected -> stringResource(R.string.settings_account_connected, uiState.username)
        AccountRowStatus.LimitedAccess -> stringResource(R.string.settings_account_limited, uiState.username)
        AccountRowStatus.Expired -> stringResource(R.string.settings_account_expired)
    }

@PreviewLightDark
@Composable
private fun SettingsScreenNotConnected() = PreviewOf(AccountRowStatus.NotConnected)

@PreviewLightDark
@Composable
private fun SettingsScreenConnected() = PreviewOf(AccountRowStatus.Connected)

@PreviewLightDark
@Composable
private fun SettingsScreenLimitedAccess() = PreviewOf(AccountRowStatus.LimitedAccess)

@PreviewLightDark
@Composable
private fun SettingsScreenExpired() = PreviewOf(AccountRowStatus.Expired)

@PreviewLightDark
@Composable
private fun SettingsScreenUnreadable() = PreviewOf(AccountRowStatus.Unreadable, hasReadFailed = true)

@Composable
private fun PreviewOf(
    status: AccountRowStatus,
    hasReadFailed: Boolean = false,
) {
    VndbaTheme(dynamicColor = false) {
        SettingsScreen(
            uiState = SettingsUiState(status, username = "alice", hasReadFailed),
            onRetry = {},
            onOpenLogin = {},
            onOpenPreferences = {},
        )
    }
}
