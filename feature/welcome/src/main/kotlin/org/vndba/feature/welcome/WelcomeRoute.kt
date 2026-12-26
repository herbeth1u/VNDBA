package org.vndba.feature.welcome

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.vndba.domain.web.openCustomTab

/**
 * Gets the ViewModel from Koin, collects the state and passes it down (ARCH-STATE-9, ARCH-STATE-10). The screen is a
 * root state of the app and not a destination, so it has no navigation key. `:app` owns the two layers of the icon.
 */
@Composable
fun WelcomeRoute(
    @DrawableRes iconBackground: Int,
    @DrawableRes iconForeground: Int,
    modifier: Modifier = Modifier,
) {
    val viewModel = koinViewModel<WelcomeViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    WelcomeScreen(
        uiState = uiState,
        iconBackground = iconBackground,
        iconForeground = iconForeground,
        onAccept = viewModel::onAccept,
        onDecline = viewModel::onDecline,
        onOpenPrivacyPolicy = { context.openCustomTab(uiState.privacyPolicyUrl) },
        onMessageShown = viewModel::onMessageShown,
        modifier = modifier,
    )
}
