package org.vndba.domain.designsystem.gallery

import androidx.compose.runtime.Immutable
import org.vndba.domain.designsystem.message.UiText

/** [aspectRatio] is the width divided by the height. [fileName] is for the saved or shared file. */
@Immutable
data class GalleryImageUi(
    val url: String,
    val fileName: String,
    val description: UiText,
    val aspectRatio: Float,
    val isHidden: Boolean,
)
