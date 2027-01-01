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
import org.vndba.domain.designsystem.gallery.JPEG

/** Gets the ViewModel of [key] from Koin, collects the state and passes it down (`ARCH-STATE-9`). */
@Composable
fun VnDetailsRoute(
    key: VnDetailsKey,
    onBack: () -> Unit,
    onOpenLogin: () -> Unit,
    onOpenLink: (String) -> Unit,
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
        onOpenLink = onOpenLink,
        onRefresh = viewModel::onRefresh,
        onSaveImage = viewModel::onSaveImage,
        onOpenSavedImage = { if (!context.openImage(it, JPEG)) viewModel.onOpenImageFailed() },
        onShareImage = viewModel::onShareImage,
        onMessageShown = viewModel::onMessageShown,
        modifier = modifier,
    )
}
