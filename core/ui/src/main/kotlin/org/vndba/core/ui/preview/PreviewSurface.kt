package org.vndba.core.ui.preview

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * The frame of the previews of this module: the default colours of Material, because the theme of the app is not
 * visible from here, on a surface. The light and dark variants come from `@PreviewLightDark`. The content gets loose
 * constraints (the `Box`), because a `Surface` would force it to fill the screen.
 */
@Composable
internal fun PreviewSurface(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Box { content() }
        }
    }
}
