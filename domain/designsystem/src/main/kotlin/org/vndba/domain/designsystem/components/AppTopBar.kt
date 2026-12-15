package org.vndba.domain.designsystem.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.vndba.domain.designsystem.R
import org.vndba.domain.designsystem.icons.AppIcon
import org.vndba.domain.designsystem.preview.PreviewSurface

/**
 * The top bar of a screen. [title] is prepared by the caller. A back button is shown when [onBack] is set. The bar
 * draws under the status bar and pads itself by the status bar inset, so a screen only has to place it first (`UI-1`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    TopAppBar(
        title = { Text(text = title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        modifier = modifier,
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(
                        painter = AppIcon.Back.painter(),
                        contentDescription = stringResource(R.string.ds_navigate_back),
                    )
                }
            }
        },
        actions = actions,
    )
}

@PreviewLightDark
@Composable
private fun AppTopBarPreview() {
    PreviewSurface {
        AppTopBar(
            title = "Visual novel",
            onBack = {},
            actions = {
                IconButton(onClick = {}) { Icon(painter = AppIcon.Search.painter(), contentDescription = "Search") }
            },
        )
    }
}
