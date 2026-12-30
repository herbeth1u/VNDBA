@file:Suppress("TooManyFunctions") // One function per group of the panel, and its previews.

package org.vndba.feature.vndetails

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.Wallpapers
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.vndba.core.ui.panel.FloatingPanel
import org.vndba.core.ui.panel.FloatingPanelState
import org.vndba.core.ui.panel.rememberFloatingPanelState
import org.vndba.domain.designsystem.card.LabelTone
import org.vndba.domain.designsystem.card.VnCardLabelUi
import org.vndba.domain.designsystem.card.color
import org.vndba.domain.designsystem.icons.AppIcon
import org.vndba.domain.designsystem.message.UiText
import org.vndba.domain.designsystem.message.asString
import org.vndba.domain.designsystem.panel.ChoiceChip
import org.vndba.domain.designsystem.panel.PanelChipRow
import org.vndba.domain.designsystem.panel.PanelGroupTitle
import org.vndba.domain.designsystem.panel.panelChipHeight
import org.vndba.domain.designsystem.theme.VndbaTheme
import org.vndba.domain.designsystem.vote.VoteTile
import org.vndba.domain.designsystem.vote.VoteTileStyle
import org.vndba.domain.designsystem.vote.VoteTone
import org.vndba.domain.designsystem.vote.VoteUi
import org.vndba.domain.designsystem.vote.color

/** From this width, multiplied by the font scale, the ten votes are on one row. */
private val VOTE_ROW_WIDTH = 330.dp

/** From this width, multiplied by the font scale, "Exact vote" is on the row of its controls. */
private val EXACT_VOTE_ROW_WIDTH = 280.dp

/** The parts of the colour of an inactive control, those of an inactive `ChoiceChip`. */
private const val INACTIVE_BORDER_ALPHA = 0.3f
private const val INACTIVE_CONTENT_ALPHA = 0.6f

private val ControlShape = RoundedCornerShape(8.dp)

/** The space between the visible edge of a button of 40 dp and the edge of its target of 48 dp. */
private val TargetMargin = 4.dp

/** "Edit your lists": what the list of the user says about the VN. Every control is inactive until lot L10. */
@Suppress("LongParameterList") // The panel, and the place that the page gives it.
@Composable
internal fun EntryPanel(
    panel: EntryPanelUi,
    state: FloatingPanelState,
    maxHeight: Dp,
    bottomInset: Dp,
    onOpenLogin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FloatingPanel(
        state = state,
        title = stringResource(R.string.vndetails_panel_title),
        maxHeight = maxHeight,
        bottomInset = bottomInset,
        summary = { isStacked ->
            val typography = MaterialTheme.typography
            Text(text = panel.summary.asString(), style = if (isStacked) typography.bodySmall else typography.bodyLarge)
        },
        modifier = modifier,
        trailing = {
            panel.vote?.let {
                Spacer(Modifier.width(8.dp))
                VoteTile(it, VoteTileStyle.PanelHeader)
            }
        },
    ) {
        if (panel.kind == EntryPanelKind.NotLoggedIn) LoginInvitation(onOpenLogin) else EntryGroups(panel)
    }
}

@Composable
private fun LoginInvitation(onOpenLogin: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier.size(56.dp).background(scheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            // Decorative: the title says the same thing.
            Icon(
                painter = AppIcon.MyVnList.painter(),
                contentDescription = null,
                modifier = Modifier.size(28.dp),
                tint = scheme.onPrimaryContainer,
            )
        }
        Text(
            text = stringResource(R.string.vndetails_login_title),
            color = scheme.onSurface,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = stringResource(R.string.vndetails_login_message),
            modifier = Modifier.widthIn(max = 320.dp),
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
        )
        Button(onClick = onOpenLogin, modifier = Modifier.padding(top = 8.dp).fillMaxWidth()) {
            Text(stringResource(R.string.vndetails_login_action))
        }
    }
}

@Composable
private fun EntryGroups(panel: EntryPanelUi) {
    PanelGroupTitle(stringResource(R.string.vndetails_group_status))
    LabelChoices(panel.statuses)
    PanelGroupTitle(stringResource(R.string.vndetails_group_wishlist))
    LabelChoices(panel.wishlists)
    PanelGroupTitle(stringResource(R.string.vndetails_group_vote))
    VoteNumbers(panel.voteNumbers, panel.vote)
    ExactVote(panel.vote)
    if (panel.customLabels.isNotEmpty()) {
        PanelGroupTitle(stringResource(R.string.vndetails_group_labels))
        PanelChipRow {
            panel.customLabels.forEach {
                ChoiceChip(it.name, it.isSelected, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    PanelGroupTitle(stringResource(R.string.vndetails_group_notes))
    Notes(panel.notes)
}

@Composable
private fun LabelChoices(choices: ImmutableList<EntryChoiceUi>) {
    PanelChipRow {
        choices.forEach { ChoiceChip(it.label.text.asString(), it.isSelected, color = it.label.tone.color()) }
    }
}

@Composable
private fun VoteNumbers(
    numbers: ImmutableList<EntryVoteUi>,
    vote: VoteUi?,
) {
    val neutral = MaterialTheme.colorScheme.onSurfaceVariant
    val chips: @Composable () -> Unit = {
        numbers.forEach {
            val color = if (it.isSelected) vote?.tone?.color() else null
            ChoiceChip(it.text, it.isSelected, color = color ?: neutral)
        }
    }
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        if (maxWidth >= VOTE_ROW_WIDTH * LocalDensity.current.fontScale) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { chips() }
        } else {
            PanelChipRow(chips)
        }
    }
}

/** The label, and the vote between the buttons that will change it by 0.1. */
@Composable
private fun ExactVote(vote: VoteUi?) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        if (maxWidth >= EXACT_VOTE_ROW_WIDTH * LocalDensity.current.fontScale) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ExactVoteLabel(Modifier.weight(1f))
                ExactVoteControls(vote, Modifier.offset(x = TargetMargin))
            }
        } else {
            Column {
                ExactVoteLabel()
                ExactVoteControls(vote, Modifier.offset(x = -TargetMargin))
            }
        }
    }
}

@Composable
private fun ExactVoteLabel(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.vndetails_exact_vote),
        modifier = modifier,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
private fun ExactVoteControls(
    vote: VoteUi?,
    modifier: Modifier = Modifier,
) {
    val value = vote?.text ?: stringResource(R.string.vndetails_none)
    val description = stringResource(R.string.vndetails_exact_vote_description, value)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        VoteStepButton(AppIcon.Minus, stringResource(R.string.vndetails_lower_vote))
        ChoiceChip(
            text = value,
            isSelected = vote != null,
            color = vote?.tone?.color() ?: MaterialTheme.colorScheme.onSurfaceVariant,
            modifier =
                Modifier
                    .size(width = 96.dp, height = maxOf(40.dp, panelChipHeight()))
                    // It is a value, not a choice.
                    .clearAndSetSemantics { contentDescription = description },
        )
        VoteStepButton(AppIcon.Plus, stringResource(R.string.vndetails_raise_vote))
    }
}

@Composable
private fun VoteStepButton(
    icon: AppIcon,
    contentDescription: String,
) {
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier =
            Modifier
                .size(48.dp)
                .clickable(enabled = false, role = Role.Button, onClick = {})
                .padding(TargetMargin)
                .border(1.dp, color.copy(alpha = INACTIVE_BORDER_ALPHA), ControlShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = icon.painter(),
            contentDescription = contentDescription,
            tint = color.copy(alpha = INACTIVE_CONTENT_ALPHA),
        )
    }
}

@Composable
private fun Notes(notes: String?) {
    val scheme = MaterialTheme.colorScheme
    Text(
        text = notes ?: stringResource(R.string.vndetails_none),
        modifier =
            Modifier
                .fillMaxWidth()
                .border(1.dp, scheme.outlineVariant, ControlShape)
                .padding(12.dp),
        color = if (notes != null) scheme.onSurface else scheme.onSurfaceVariant.copy(alpha = INACTIVE_CONTENT_ALPHA),
        style = MaterialTheme.typography.bodyMedium,
    )
}

/** The dark theme of a preview that sets its own size, font scale or wallpaper. */
internal const val PREVIEW_NIGHT = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL

private fun previewChoice(
    name: String,
    tone: LabelTone,
    isSelected: Boolean = false,
) = EntryChoiceUi(VnCardLabelUi(UiText.Plain(name), tone), isSelected)

private val previewNotListed =
    EntryPanelUi(
        kind = EntryPanelKind.NotListed,
        summary = UiText.Resource(R.string.vndetails_panel_not_listed),
        voteNumbers = List(size = 10) { EntryVoteUi("${it + 1}", isSelected = false) }.toImmutableList(),
        statuses =
            persistentListOf(
                previewChoice("Playing", LabelTone.Playing),
                previewChoice("Finished", LabelTone.Finished),
                previewChoice("Stalled", LabelTone.Stalled),
                previewChoice("Dropped", LabelTone.Dropped),
            ),
        wishlists =
            persistentListOf(
                previewChoice("Wishlist", LabelTone.Wishlist),
                previewChoice("Blacklist", LabelTone.Neutral),
            ),
        customLabels =
            persistentListOf(
                EntryLabelUi(id = 10, name = "Favourites", isSelected = false),
                EntryLabelUi(id = 11, name = "Read in French", isSelected = false),
                EntryLabelUi(id = 12, name = "To buy", isSelected = false),
            ),
    )

internal val previewListed =
    previewNotListed.copy(
        kind = EntryPanelKind.Listed,
        summary = UiText.Plain("Finished"),
        vote = VoteUi(text = "8.7", tone = VoteTone.High, fraction = 0.87f),
        statuses =
            persistentListOf(
                previewChoice("Playing", LabelTone.Playing),
                previewChoice("Finished", LabelTone.Finished, isSelected = true),
                previewChoice("Stalled", LabelTone.Stalled),
                previewChoice("Dropped", LabelTone.Dropped),
            ),
        customLabels = previewNotListed.customLabels.map { it.copy(isSelected = it.id != 12) }.toImmutableList(),
        notes = "After Story made me cry. Read the Tomoyo route again one day.",
    )

private val previewNotLoggedIn =
    EntryPanelUi(EntryPanelKind.NotLoggedIn, UiText.Resource(R.string.vndetails_panel_not_logged_in))

@PreviewLightDark
@Composable
private fun EntryPanelListed() = PreviewOfPanel(previewListed)

@PreviewLightDark
@Composable
private fun EntryPanelNotListed() = PreviewOfPanel(previewNotListed)

@PreviewLightDark
@Composable
private fun EntryPanelNotLoggedIn() = PreviewOfPanel(previewNotLoggedIn)

@Preview(name = "Light", widthDp = 320, heightDp = 1000, fontScale = 2f)
@Preview(name = "Dark", widthDp = 320, heightDp = 1000, fontScale = 2f, uiMode = PREVIEW_NIGHT)
@Composable
private fun EntryPanelLargeFont() = PreviewOfPanel(previewListed)

@Preview(name = "Light", apiLevel = 36, wallpaper = Wallpapers.GREEN_DOMINATED_EXAMPLE)
@Preview(name = "Dark", apiLevel = 36, wallpaper = Wallpapers.GREEN_DOMINATED_EXAMPLE, uiMode = PREVIEW_NIGHT)
@Composable
private fun EntryPanelDynamicColors() = PreviewOfPanel(previewListed, dynamicColor = true)

@Composable
private fun PreviewOfPanel(
    panel: EntryPanelUi,
    dynamicColor: Boolean = false,
) {
    VndbaTheme(dynamicColor = dynamicColor) {
        Surface(modifier = Modifier.fillMaxSize()) {
            BoxWithConstraints(contentAlignment = Alignment.BottomCenter) {
                EntryPanel(
                    panel = panel,
                    state = rememberFloatingPanelState(initiallyExpanded = true),
                    maxHeight = maxHeight,
                    bottomInset = 0.dp,
                    onOpenLogin = {},
                )
            }
        }
    }
}
