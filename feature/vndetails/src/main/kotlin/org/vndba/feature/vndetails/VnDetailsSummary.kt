@file:Suppress("TooManyFunctions") // One function per part of the tab.

package org.vndba.feature.vndetails

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import org.vndba.domain.designsystem.catalog.LanguageChip
import org.vndba.domain.designsystem.catalog.PlatformChip
import org.vndba.domain.designsystem.components.StatusBanner
import org.vndba.domain.designsystem.components.StatusBannerTone
import org.vndba.domain.designsystem.icons.AppIcon
import org.vndba.domain.designsystem.message.UiText
import org.vndba.domain.designsystem.message.asString
import org.vndba.domain.designsystem.state.StateAction
import org.vndba.domain.designsystem.text.FormattedText
import org.vndba.domain.designsystem.text.FormattedTextUi
import org.vndba.domain.designsystem.vote.LevelBar
import org.vndba.domain.designsystem.vote.TONE_TILE_ALPHA
import org.vndba.domain.designsystem.vote.color

private const val DESCRIPTION_LINES = 6

/** Below this width of the grid, multiplied by the font scale, the tiles are in one column. */
private val ONE_COLUMN_WIDTH = 200.dp

/** The space between the items of the tab, between two tiles, and added above the title of a section. */
internal val SummaryGap = 8.dp

private val ChipGap = 6.dp
private val TileShape = RoundedCornerShape(12.dp)
private val LinkShape = RoundedCornerShape(8.dp)

/** The items of the Summary tab. An item without a value is left out. */
@Suppress("LongParameterList") // The signature is the one of lot LP, "The description in Summary".
@Composable
internal fun SummaryContent(
    summary: VnDetailsSummaryUi,
    areSpoilersShown: Boolean,
    failure: VnDetailsFailureUi?,
    onRefresh: () -> Unit,
    onOpenLink: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SummaryGap)) {
        failure?.let { OutdatedBanner(it, onRefresh) }
        Titles(summary)
        InfoTiles(summary.tiles)
        summary.description?.let { Description(it, areSpoilersShown, onOpenLink) }
        if (summary.platforms.isNotEmpty()) {
            Section(R.string.vndetails_platforms) { summary.platforms.forEach { PlatformChip(it) } }
        }
        if (summary.languages.isNotEmpty()) {
            Section(R.string.vndetails_languages) { summary.languages.forEach { LanguageChip(it) } }
        }
        if (summary.links.isNotEmpty()) {
            Section(R.string.vndetails_links) { summary.links.forEach { LinkButton(it, onOpenLink) } }
        }
    }
}

/** The page is a copy that could not be brought up to date. */
@Composable
private fun OutdatedBanner(
    failure: VnDetailsFailureUi,
    onRetry: () -> Unit,
) {
    StatusBanner(
        title = failure.title.asString(),
        message = failure.message.asString(),
        tone = StatusBannerTone.Error,
        icon = if (failure.isOffline) AppIcon.Offline else AppIcon.Error,
        action = StateAction(stringResource(R.string.vndetails_retry), onRetry),
    )
}

@Composable
private fun Titles(summary: VnDetailsSummaryUi) {
    val scheme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    Text(
        text = summary.title,
        modifier = Modifier.semantics { heading() },
        color = scheme.onSurface,
        style = typography.headlineSmall,
    )
    summary.otherTitles?.let { Text(text = it, color = scheme.onSurface, style = typography.bodyMedium) }
    summary.aliases?.let {
        Text(text = it.asString(), color = scheme.onSurfaceVariant, style = typography.bodyMedium)
    }
    summary.developers?.let {
        Text(text = it.asString(), color = scheme.onSurfaceVariant, style = typography.bodyMedium)
    }
}

/** Two tiles in a row at the same height, or one when the pane is narrow. */
@Composable
private fun InfoTiles(tiles: ImmutableList<InfoTileUi>) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val columns = if (maxWidth < ONE_COLUMN_WIDTH * LocalDensity.current.fontScale) 1 else 2
        Column(verticalArrangement = Arrangement.spacedBy(SummaryGap)) {
            for (start in tiles.indices step columns) {
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(SummaryGap),
                ) {
                    for (index in start until minOf(start + columns, tiles.size)) {
                        InfoTile(tiles[index], Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoTile(
    tile: InfoTileUi,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val tone = tile.level?.tone?.color()
    Column(
        modifier =
            modifier
                .background(tone?.copy(alpha = TONE_TILE_ALPHA) ?: scheme.surfaceContainerHigh, TileShape)
                .padding(8.dp)
                // TalkBack reads the value and its label together.
                .semantics(mergeDescendants = true) { },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = tile.value.asString(),
            color = tone ?: scheme.onSurface,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = tile.label.asString(),
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodySmall,
        )
        tile.level?.let {
            LevelBar(
                fraction = it.fraction,
                color = tone ?: scheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

@Composable
private fun SectionTitle(
    @StringRes textId: Int,
) {
    Text(
        text = stringResource(textId),
        modifier = Modifier.padding(top = SummaryGap).semantics { heading() },
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.titleSmall,
    )
}

@Composable
private fun Section(
    @StringRes titleId: Int,
    chips: @Composable () -> Unit,
) {
    SectionTitle(titleId)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(ChipGap),
        verticalArrangement = Arrangement.spacedBy(ChipGap),
    ) {
        chips()
    }
}

/** At most six lines, and the whole text on request. A spoiler that the user shows is never cut. */
@Composable
private fun Description(
    text: FormattedTextUi,
    areSpoilersShown: Boolean,
    onOpenLink: (String) -> Unit,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    var isCut by remember(text) { mutableStateOf(false) }
    SectionTitle(R.string.vndetails_description)
    FormattedText(
        text = text,
        areSpoilersShown = areSpoilersShown,
        onOpenLink = onOpenLink,
        maxLines = if (isExpanded) Int.MAX_VALUE else DESCRIPTION_LINES,
        onShowSpoiler = { isExpanded = true },
        // While it folds, the text still has all its lines.
        onTextLayout = { isCut = it.hasVisualOverflow || it.lineCount > DESCRIPTION_LINES },
    )
    if (isCut || isExpanded) {
        TextButton(onClick = { isExpanded = !isExpanded }, contentPadding = PaddingValues(vertical = 8.dp)) {
            Text(stringResource(if (isExpanded) R.string.vndetails_show_less else R.string.vndetails_show_more))
        }
    }
}

@Composable
private fun LinkButton(
    link: LinkUi,
    onOpenLink: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Text(
        text = link.text,
        modifier =
            Modifier
                .clip(LinkShape)
                .border(1.dp, scheme.outline, LinkShape)
                .clickable(role = Role.Button) { onOpenLink(link.url) }
                .padding(horizontal = 12.dp, vertical = 8.dp),
        color = scheme.primary,
        overflow = TextOverflow.Ellipsis,
        maxLines = 1,
        style = MaterialTheme.typography.labelLarge,
    )
}
