package org.vndba.feature.preferences

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import org.vndba.core.ui.sheet.PaneSheet
import org.vndba.domain.designsystem.message.UiText
import org.vndba.domain.designsystem.message.asString
import org.vndba.domain.designsystem.panel.FilterPanelChip
import org.vndba.domain.designsystem.panel.PanelChipRow
import org.vndba.domain.designsystem.theme.VndbaTheme

/** The two sheets of the section "Releases". */
internal enum class ReleaseSheet { Languages, Platforms }

@Composable
internal fun ReleasesSection(
    choices: PreferencesChoices,
    onOpenSheet: (ReleaseSheet) -> Unit,
) {
    PreferenceSection(stringResource(R.string.preferences_section_releases))
    LinkPreference(
        title = stringResource(R.string.preferences_release_languages),
        description = choices.releaseLanguages.summary.asString(),
        onClick = { onOpenSheet(ReleaseSheet.Languages) },
    )
    LinkPreference(
        title = stringResource(R.string.preferences_release_platforms),
        description = choices.releasePlatforms.summary.asString(),
        onClick = { onOpenSheet(ReleaseSheet.Platforms) },
    )
}

/**
 * For the `Box` of the screen, which they fill, the top bar included. Both are always here, so that each one can close
 * with its animation.
 */
@Composable
internal fun ReleaseSheets(
    choices: PreferencesChoices,
    openSheet: ReleaseSheet?,
    onChange: (PreferenceChange) -> Unit,
    onDismiss: () -> Unit,
) {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    PaneSheet(openSheet == ReleaseSheet.Languages, onDismiss, topInset = top, bottomInset = bottom) {
        MultiChoiceContent(
            title = stringResource(R.string.preferences_release_languages),
            choice = choices.releaseLanguages,
            onSelect = { onChange(PreferenceChange.ReleaseLanguages(it)) },
        )
    }
    PaneSheet(openSheet == ReleaseSheet.Platforms, onDismiss, topInset = top, bottomInset = bottom) {
        MultiChoiceContent(
            title = stringResource(R.string.preferences_release_platforms),
            choice = choices.releasePlatforms,
            onSelect = { onChange(PreferenceChange.ReleasePlatforms(it)) },
        )
    }
}

/** [onSelect] gets every selected code. */
@Composable
private fun MultiChoiceContent(
    title: String,
    choice: MultiChoiceUi,
    onSelect: (ImmutableSet<String>) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
        )
        if (choice.hasSelection) {
            TextButton(onClick = { onSelect(persistentSetOf()) }) { Text(stringResource(R.string.preferences_clear)) }
        }
    }
    Text(
        text =
            stringResource(
                if (choice.hasSelection) R.string.preferences_any_of_these else R.string.preferences_none_selected,
            ),
        modifier = Modifier.padding(bottom = 12.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
    PanelChipRow {
        choice.options.forEach { option ->
            FilterPanelChip(
                text = option.text.asString(),
                isSelected = option.isSelected,
                onClick = { onSelect(choice.codesAfterTap(option.code)) },
            )
        }
    }
}

internal val PreviewLanguages =
    MultiChoiceUi(
        summary = UiText.Plain("English, Japanese"),
        options =
            persistentListOf(
                ChoiceOptionUi("ar", UiText.Plain("Arabic"), isSelected = false),
                ChoiceOptionUi("zh", UiText.Plain("\uD83C\uDDE8\uD83C\uDDF3 Chinese"), isSelected = false),
                ChoiceOptionUi("en", UiText.Plain("\uD83C\uDDEC\uD83C\uDDE7 English"), isSelected = true),
                ChoiceOptionUi("fr", UiText.Plain("\uD83C\uDDEB\uD83C\uDDF7 French"), isSelected = false),
                ChoiceOptionUi("ja", UiText.Plain("\uD83C\uDDEF\uD83C\uDDF5 Japanese"), isSelected = true),
                ChoiceOptionUi("ko", UiText.Plain("\uD83C\uDDF0\uD83C\uDDF7 Korean"), isSelected = false),
            ),
    )

internal val PreviewPlatforms =
    MultiChoiceUi(
        summary = UiText.Resource(R.string.preferences_all_platforms),
        options =
            persistentListOf(
                ChoiceOptionUi("win", UiText.Plain("Windows"), isSelected = false),
                ChoiceOptionUi("mac", UiText.Plain("Mac OS"), isSelected = false),
                ChoiceOptionUi("and", UiText.Plain("Android"), isSelected = false),
                ChoiceOptionUi("ps2", UiText.Plain("PlayStation 2"), isSelected = false),
                ChoiceOptionUi("swi", UiText.Plain("Nintendo Switch"), isSelected = false),
            ),
    )

/** The content of the sheet, without the sheet: its animation leaves a static preview empty. */
@PreviewLightDark
@Composable
private fun PreferencesReleaseLanguages() = PreviewOfSheet("Default languages", PreviewLanguages)

@PreviewLightDark
@Composable
private fun PreferencesReleasePlatforms() = PreviewOfSheet("Default platforms", PreviewPlatforms)

@Composable
private fun PreviewOfSheet(
    title: String,
    choice: MultiChoiceUi,
) {
    VndbaTheme(dynamicColor = false) {
        Surface {
            Column(Modifier.padding(16.dp)) { MultiChoiceContent(title, choice, onSelect = {}) }
        }
    }
}
