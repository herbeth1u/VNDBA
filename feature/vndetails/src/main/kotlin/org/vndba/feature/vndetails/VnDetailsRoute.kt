package org.vndba.feature.vndetails

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.vndba.core.ui.image.ShareImageEffect
import org.vndba.core.ui.image.openImage
import org.vndba.domain.web.openCustomTab

/**
 * Gets the ViewModel of [key] from Koin, collects the state and passes it down (`ARCH-STATE-9`). A link that
 * [onOpenPage] does not open in the app opens in a custom tab (`ARCH-NAV-15`, `SEC-12`).
 */
@Composable
fun VnDetailsRoute(
    key: VnDetailsKey,
    onBack: () -> Unit,
    onOpenLogin: () -> Unit,
    onOpenPage: (String) -> Boolean,
    modifier: Modifier = Modifier,
) {
    val viewModel = koinViewModel<VnDetailsViewModel> { parametersOf(key) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    ShareImageEffect(address = uiState.sharedImage, mimeType = JPEG, onImageShared = viewModel::onImageShared)
    VnDetailsScreen(
        uiState = uiState,
        onBack = onBack,
        onOpenLogin = onOpenLogin,
        onOpenLink = { if (!onOpenPage(it)) context.openCustomTab(it) },
        onRefresh = viewModel::onRefresh,
        onSaveImage = viewModel::onSaveImage,
        onOpenSavedImage = { if (!context.openImage(it, JPEG)) viewModel.onOpenImageFailed() },
        onShareImage = viewModel::onShareImage,
        onMessageShown = viewModel::onMessageShown,
        modifier = modifier,
    )
}
