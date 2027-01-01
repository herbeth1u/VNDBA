package org.vndba.domain.designsystem.page

import androidx.compose.runtime.Immutable
import org.vndba.domain.designsystem.message.UiText

enum class PageStatus { Loading, Failed, NotFound, Content }

@Immutable
data class PageFailureUi(
    val isOffline: Boolean,
    val title: UiText,
    val message: UiText,
)

/** What the options of the page hold back in a list. */
@Immutable
data class HiddenLineUi(
    val text: UiText,
    val areAllShown: Boolean,
)

@Immutable
data class FactUi(
    val label: UiText,
    val value: UiText,
)

@Immutable
data class LinkUi(
    val text: String,
    val url: String,
)

/** [aspectRatio] is the width divided by the height. */
@Immutable
data class PortraitUi(
    val url: String,
    val isHidden: Boolean,
    val aspectRatio: Float,
)
