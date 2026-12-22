package org.vndba.feature.login

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.vndba.domain.web.openCustomTab

/**
 * The page of VNDB that creates a token. To migrate to the remote configuration in telemetry lot T5, with this value as
 * the default (docs/telemetry/lot-5.md, "Open points").
 */
internal const val TOKEN_PAGE_URL: String = "https://vndb.org/u/tokens"

/**
 * Gets the ViewModel from Koin, collects the state and passes it down (ARCH-STATE-9, ARCH-STATE-10). The text of the
 * field is read straight from its own `StateFlow`, not from `uiState` (ARCH-STATE-4).
 */
@Composable
fun LoginRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = koinViewModel<LoginViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val token by viewModel.token.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LoginScreen(
        uiState = uiState,
        token = token,
        onTokenChange = viewModel::onTokenChange,
        onToggleTokenVisible = viewModel::onToggleTokenVisible,
        onLogIn = viewModel::onLogIn,
        onCreateToken = { context.openCustomTab(TOKEN_PAGE_URL) },
        onLogOutRequested = viewModel::onLogOutRequested,
        onLogOutConfirmed = viewModel::onLogOutConfirmed,
        onLogOutDismissed = viewModel::onLogOutDismissed,
        onBack = onBack,
        modifier = modifier,
    )
}
