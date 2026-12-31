package org.vndba.feature.vndetails

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.vndba.domain.designsystem.card.VnCardLabelUi
import org.vndba.domain.designsystem.catalog.LanguageUi
import org.vndba.domain.designsystem.catalog.PlatformUi
import org.vndba.domain.designsystem.message.MessageUiState
import org.vndba.domain.designsystem.message.UiText
import org.vndba.domain.designsystem.text.FormattedTextUi
import org.vndba.domain.designsystem.vote.VoteTone
import org.vndba.domain.designsystem.vote.VoteUi

enum class VnDetailsStatus { Loading, Failed, NotFound, Content }

enum class VnDetailsTab { Summary, Tags, Relations, Characters, Releases, Staff }

data class VnDetailsUiState(
    val status: VnDetailsStatus,
    /** The pull gesture, or "Retry" above a content that is shown. */
    val isRefreshing: Boolean = false,
    /** An automatic refresh of a content that is shown. */
    val isUpdating: Boolean = false,
    val failure: VnDetailsFailureUi? = null,
    /** The cover, then the screenshots. Empty when the VN has no image. */
    val images: ImmutableList<VnDetailsImageUi> = persistentListOf(),
    /** Not null exactly when [status] is `Content`. */
    val summary: VnDetailsSummaryUi? = null,
    /** How the spoilers of the texts start. The user can show or hide each one. */
    val areSpoilersShown: Boolean = false,
    /** Null until the session and the list are read. */
    val panel: EntryPanelUi? = null,
    val message: VnDetailsMessageUiState? = null,
    /** The `content` address of an image that waits for the share sheet. */
    val sharedImage: String? = null,
)

data class VnDetailsFailureUi(
    val isOffline: Boolean,
    val title: UiText,
    val message: UiText,
)

/** [aspectRatio] is the width divided by the height. [fileName] is for the saved or shared file. */
data class VnDetailsImageUi(
    val url: String,
    val fileName: String,
    val description: UiText,
    val aspectRatio: Float,
    val isHidden: Boolean,
)

data class VnDetailsSummaryUi(
    val title: String,
    val otherTitles: String?,
    val aliases: UiText?,
    val developers: UiText?,
    /** Four tiles: release date or development status, length, votes, popularity. */
    val tiles: ImmutableList<InfoTileUi>,
    val description: FormattedTextUi?,
    val platforms: ImmutableList<PlatformUi>,
    val languages: ImmutableList<LanguageUi>,
    val links: ImmutableList<LinkUi>,
)

data class InfoTileUi(
    val value: UiText,
    val label: UiText,
    val level: InfoLevelUi? = null,
)

/** Without a [tone], the tile keeps the neutral colours. */
data class InfoLevelUi(
    val fraction: Float,
    val tone: VoteTone?,
)

data class LinkUi(
    val text: String,
    val url: String,
)

enum class EntryPanelKind { NotLoggedIn, NotDownloaded, NotListed, Listed }

data class EntryPanelUi(
    val kind: EntryPanelKind,
    /** The end of the header: the status, or why there is none. */
    val summary: UiText,
    val vote: VoteUi? = null,
    /** The chips 1 to 10. The one of a whole vote is selected. */
    val voteNumbers: ImmutableList<EntryVoteUi> = persistentListOf(),
    val statuses: ImmutableList<EntryChoiceUi> = persistentListOf(),
    val wishlists: ImmutableList<EntryChoiceUi> = persistentListOf(),
    val customLabels: ImmutableList<EntryLabelUi> = persistentListOf(),
    val notes: String? = null,
)

data class EntryVoteUi(
    val text: String,
    val isSelected: Boolean,
)

/** A label 1 to 6. */
data class EntryChoiceUi(
    val label: VnCardLabelUi,
    val isSelected: Boolean,
)

data class EntryLabelUi(
    val id: Int,
    val name: String,
    val isSelected: Boolean,
)

/** The one-shot messages of the page and of the gallery (`ARCH-STATE-8`). */
sealed interface VnDetailsMessageUiState : MessageUiState {
    /** [address] is the document that holds the image: the action opens it. */
    data class ImageSaved(
        val address: String,
    ) : VnDetailsMessageUiState {
        override val text: UiText = UiText.Resource(R.string.vndetails_image_saved)
        override val actionLabel: UiText = UiText.Resource(R.string.vndetails_open_saved_image)
    }

    data object SaveFailed : VnDetailsMessageUiState {
        override val text: UiText = UiText.Resource(R.string.vndetails_save_failed)
        override val actionLabel: UiText? = null
    }

    data object ShareFailed : VnDetailsMessageUiState {
        override val text: UiText = UiText.Resource(R.string.vndetails_share_failed)
        override val actionLabel: UiText? = null
    }

    /** No app can show the saved image. */
    data object OpenFailed : VnDetailsMessageUiState {
        override val text: UiText = UiText.Resource(R.string.vndetails_open_failed)
        override val actionLabel: UiText? = null
    }
}
