package org.vndba.domain.designsystem.card

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.vndba.domain.designsystem.message.UiText
import org.vndba.domain.designsystem.preview.PreviewSurface
import org.vndba.domain.designsystem.vote.VoteTone
import org.vndba.domain.designsystem.vote.VoteUi

private val OfficialLabels =
    persistentListOf(
        VnCardLabelUi(UiText.Plain("Finished"), LabelTone.Finished),
        VnCardLabelUi(UiText.Plain("Stalled"), LabelTone.Stalled),
        VnCardLabelUi(UiText.Plain("Wishlist"), LabelTone.Wishlist),
    )

private val CustomLabel = VnCardLabelUi(UiText.Plain("Favourites"), LabelTone.Neutral)

private val PreviewCard =
    VnCardUi(
        id = "v4",
        title = "CLANNAD",
        info = UiText.Plain("2004 • Very long (> 50 hours)"),
        compactInfo = UiText.Plain("2004 • Very long"),
        coverUrl = null,
        isCoverBlurred = false,
        vote = VoteUi(text = "8.7", tone = VoteTone.High, fraction = 0.87f),
        labels = (OfficialLabels + CustomLabel).toImmutableList(),
        compactLabels = OfficialLabels,
    )

@Composable
private fun PreviewFrame(
    card: VnCardUi,
    isCompact: Boolean,
) {
    PreviewSurface {
        VnCard(card, isCompact, Modifier.padding(12.dp).width(if (isCompact) 274.dp else 387.dp))
    }
}

@PreviewLightDark
@Composable
private fun VnCardPreview() {
    PreviewFrame(PreviewCard, isCompact = false)
}

@PreviewLightDark
@Composable
private fun VnCardCompactPreview() {
    PreviewFrame(PreviewCard, isCompact = true)
}

@PreviewLightDark
@Composable
private fun VnCardCompactCustomPreview() {
    val customOnly =
        PreviewCard.copy(
            vote = VoteUi(text = "5", tone = VoteTone.Medium, fraction = 0.5f),
            labels = persistentListOf(CustomLabel),
            compactLabels = persistentListOf(),
        )
    PreviewFrame(customOnly, isCompact = true)
}

@PreviewLightDark
@Composable
private fun VnCardLongTitlePreview() {
    val title = "Imouto Watashi, Donna Koto Datte Dekiru yo, with a title that goes on after its second line"
    val vote = VoteUi(text = "3.5", tone = VoteTone.Low, fraction = 0.35f)
    PreviewFrame(PreviewCard.copy(title = title, vote = vote), isCompact = false)
}

@PreviewLightDark
@Composable
private fun VnCardBarePreview() {
    val bare =
        PreviewCard.copy(
            info = null,
            compactInfo = null,
            vote = null,
            labels = persistentListOf(),
            compactLabels = persistentListOf(),
        )
    PreviewFrame(bare, isCompact = false)
}
