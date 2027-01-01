package org.vndba.domain.designsystem.state

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.vndba.domain.designsystem.R
import org.vndba.domain.designsystem.components.StatusBanner
import org.vndba.domain.designsystem.components.StatusBannerTone
import org.vndba.domain.designsystem.icons.AppIcon
import org.vndba.domain.designsystem.theme.VndbaTheme

/** The data of the device could not be read and there is nothing to show (ARCH-STATE-25). */
@Composable
fun ReadFailedState(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ErrorState(
        title = stringResource(R.string.ds_read_failed_title),
        message = stringResource(R.string.ds_read_failed_message),
        action = StateAction(stringResource(R.string.ds_retry), onRetry),
        modifier = modifier,
    )
}

/** The same failure above a content that stays on the screen (ARCH-STATE-25). */
@Composable
fun ReadFailedBanner(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StatusBanner(
        title = stringResource(R.string.ds_read_failed_title),
        message = stringResource(R.string.ds_read_failed_stale_message),
        modifier = modifier,
        tone = StatusBannerTone.Error,
        icon = AppIcon.Error,
        action = StateAction(stringResource(R.string.ds_retry), onRetry),
    )
}

@PreviewLightDark
@Composable
private fun ReadFailedStatePreview() {
    VndbaTheme(dynamicColor = false) { ReadFailedState(onRetry = {}) }
}

@PreviewLightDark
@Composable
private fun ReadFailedBannerPreview() {
    VndbaTheme(dynamicColor = false) { ReadFailedBanner(onRetry = {}) }
}
