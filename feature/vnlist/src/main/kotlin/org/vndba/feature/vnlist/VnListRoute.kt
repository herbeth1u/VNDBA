package org.vndba.feature.vnlist

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.vndba.domain.web.TOKEN_PAGE_URL
import org.vndba.domain.web.openCustomTab

/**
 * Gets the ViewModel from Koin, collects the state and passes it down (ARCH-STATE-9). The ViewModel is created in the
 * body: it is never a parameter of a composable (ARCH-STATE-10).
 */
@Composable
fun VnListRoute(
    onOpenLogin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = koinViewModel<VnListViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    VnListScreen(
        uiState = uiState,
        onOpenLogin = onOpenLogin,
        onOpenTokens = { context.openCustomTab(TOKEN_PAGE_URL) },
        onRefresh = viewModel::onRefresh,
        modifier = modifier,
    )
}
