package org.vndba.domain.designsystem.gallery

import androidx.compose.runtime.Immutable
import org.vndba.domain.designsystem.R
import org.vndba.domain.designsystem.message.MessageUiState
import org.vndba.domain.designsystem.message.UiText

/** The one-shot messages of the page and of the gallery (`ARCH-STATE-8`). */
@Immutable
sealed interface GalleryMessageUiState : MessageUiState {
    /** [address] is the document that holds the image: the action opens it. */
    data class ImageSaved(
        val address: String,
    ) : GalleryMessageUiState {
        override val text: UiText = UiText.Resource(R.string.ds_image_saved)
        override val actionLabel: UiText = UiText.Resource(R.string.ds_open_saved_image)
    }

    data object SaveFailed : GalleryMessageUiState {
        override val text: UiText = UiText.Resource(R.string.ds_save_failed)
        override val actionLabel: UiText? = null
    }

    data object ShareFailed : GalleryMessageUiState {
        override val text: UiText = UiText.Resource(R.string.ds_share_failed)
        override val actionLabel: UiText? = null
    }

    /** No app can show the saved image. */
    data object OpenFailed : GalleryMessageUiState {
        override val text: UiText = UiText.Resource(R.string.ds_open_failed)
        override val actionLabel: UiText? = null
    }
}
