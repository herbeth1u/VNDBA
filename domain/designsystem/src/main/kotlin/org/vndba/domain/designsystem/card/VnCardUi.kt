package org.vndba.domain.designsystem.card

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import org.vndba.domain.designsystem.message.UiText
import org.vndba.domain.designsystem.vote.VoteUi

/**
 * What a card shows, prepared by a ViewModel (`UI-8`). [id] is the id of VNDB, for example `v4`. Without `@Immutable`,
 * these classes are not `stable` in the module that fills them (`ARCH-STATE-12`).
 */
@Immutable
data class VnCardUi(
    val id: String,
    val title: String,
    val info: UiText?,
    /** The same information for a compact card: the name of the length without its hours. */
    val compactInfo: UiText?,
    val coverUrl: String?,
    val isCoverBlurred: Boolean,
    val vote: VoteUi?,
    val labels: ImmutableList<VnCardLabelUi>,
    /** The labels of a compact card: [labels] without the custom ones. */
    val compactLabels: ImmutableList<VnCardLabelUi>,
)

@Immutable
data class VnCardLabelUi(
    val id: Int,
    val text: UiText,
    val tone: LabelTone,
)

enum class LabelTone { Playing, Finished, Stalled, Dropped, Wishlist, Neutral }
