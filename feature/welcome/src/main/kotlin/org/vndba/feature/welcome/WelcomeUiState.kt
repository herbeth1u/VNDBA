package org.vndba.feature.welcome

import org.vndba.domain.designsystem.message.MessageUiState
import org.vndba.domain.designsystem.message.UiText

/** What the Screen shows (ARCH-STATE-7). */
data class WelcomeUiState(
    val privacyPolicyUrl: String,
    /** The two buttons are enabled. */
    val canChoose: Boolean,
    val message: WelcomeMessageUiState?,
)

/** The one-shot messages of the screen (ARCH-STATE-8). */
sealed interface WelcomeMessageUiState : MessageUiState {
    data object SaveFailed : WelcomeMessageUiState {
        override val text: UiText = UiText.Resource(R.string.welcome_save_failed)
        override val actionLabel: UiText? = null
    }
}
