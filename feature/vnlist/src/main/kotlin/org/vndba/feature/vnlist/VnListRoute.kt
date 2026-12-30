package org.vndba.feature.vnlist

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.vndba.domain.web.openCustomTab

/**
 * Gets the ViewModel from Koin, collects the state and passes it down (ARCH-STATE-9). The ViewModel is created in the
 * body: it is never a parameter of a composable (ARCH-STATE-10).
 */
@Composable
fun VnListRoute(
    onOpenLogin: () -> Unit,
    onOpenDetails: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = koinViewModel<VnListViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val context = LocalContext.current
    VnListScreen(
        uiState = uiState,
        query = query,
        onOpenLogin = onOpenLogin,
        onOpenDetails = onOpenDetails,
        onOpenTokens = { context.openCustomTab(uiState.tokenPageUrl) },
        onRefresh = viewModel::onRefresh,
        onPanelAction = viewModel::onPanelAction,
        onClearTextAndFilters = viewModel::onClearTextAndFilters,
        modifier = modifier,
    )
}
