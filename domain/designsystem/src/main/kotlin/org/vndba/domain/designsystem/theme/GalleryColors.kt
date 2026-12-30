package org.vndba.domain.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

/** The colours of the full-screen gallery, the same in both themes. */
@Immutable
data class GalleryColors(
    val background: Color,
    val content: Color,
    val control: Color,
)

@Composable
@ReadOnlyComposable
fun galleryColors(): GalleryColors {
    val colors = LocalExtendedColors.current
    return GalleryColors(
        background = colors.galleryBackground,
        content = colors.onGallery,
        control = colors.galleryControl,
    )
}
