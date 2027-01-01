package org.vndba.domain.designsystem.preview

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.vndba.domain.designsystem.theme.VndbaTheme

/** The dark theme of a preview that `@PreviewLightDark` cannot describe. */
internal const val PREVIEW_NIGHT = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL

/**
 * The frame of the previews of this module: the theme without dynamic colours (a preview must not depend on the
 * wallpaper) on a surface. The light and dark variants come from `@PreviewLightDark`. The content gets loose
 * constraints (the `Box`), because a `Surface` would force it to fill the screen.
 */
@Composable
internal fun PreviewSurface(content: @Composable () -> Unit) {
    VndbaTheme(dynamicColor = false) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Box { content() }
        }
    }
}
