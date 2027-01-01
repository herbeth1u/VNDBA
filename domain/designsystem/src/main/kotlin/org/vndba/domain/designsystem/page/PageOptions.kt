package org.vndba.domain.designsystem.page

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.vndba.core.ui.components.LevelSlider
import org.vndba.domain.designsystem.R
import org.vndba.domain.designsystem.panel.FilterPanelChip
import org.vndba.domain.designsystem.panel.PanelChipRow
import org.vndba.domain.designsystem.preview.PREVIEW_NIGHT
import org.vndba.domain.designsystem.preview.PreviewSurface

/** Below this width between the side paddings, multiplied by the font scale, a page and its sheet are narrow. */
private val NarrowWidth = 300.dp

private val GroupGap = 16.dp

/** The entries of the three choices are in the order of the stops of the slider. */
enum class SpoilerChoice { Hide, Minor, All }

enum class SexualChoice { Safe, Suggestive, Explicit }

enum class ViolenceChoice { Safe, Violent, Brutal }

/** The three levels of a page. */
@Immutable
data class PageOptionsUi(
    val spoilers: SpoilerChoice,
    val sexual: SexualChoice,
    val violence: ViolenceChoice,
)

@Immutable
data class PageOptionsActions(
    val onSelectSpoilers: (SpoilerChoice) -> Unit,
    val onSelectSexual: (SexualChoice) -> Unit,
    val onSelectViolence: (ViolenceChoice) -> Unit,
)

@Composable
internal fun isNarrow(innerWidth: Dp): Boolean = innerWidth < NarrowWidth * LocalDensity.current.fontScale

/** The content of the sheet "Page options". */
@Composable
fun ColumnScope.PageOptionsContent(
    options: PageOptionsUi,
    actions: PageOptionsActions,
) {
    Text(
        text = stringResource(R.string.ds_options),
        modifier = Modifier.semantics { heading() },
        style = MaterialTheme.typography.titleLarge,
    )
    Spacer(Modifier.height(GroupGap))
    LevelGroup(
        title = stringResource(R.string.ds_spoilers),
        description = null,
        labels =
            persistentListOf(
                stringResource(R.string.ds_spoilers_hide),
                stringResource(R.string.ds_spoilers_minor),
                stringResource(R.string.ds_spoilers_all),
            ),
        selectedIndex = options.spoilers.ordinal,
        onSelect = { actions.onSelectSpoilers(SpoilerChoice.entries[it]) },
    )
    Spacer(Modifier.height(GroupGap))
    LevelGroup(
        title = stringResource(R.string.ds_sexual),
        description = stringResource(R.string.ds_sexual_hint),
        labels =
            persistentListOf(
                stringResource(R.string.ds_level_safe),
                stringResource(R.string.ds_sexual_suggestive),
                stringResource(R.string.ds_sexual_explicit),
            ),
        selectedIndex = options.sexual.ordinal,
        onSelect = { actions.onSelectSexual(SexualChoice.entries[it]) },
    )
    Spacer(Modifier.height(GroupGap))
    LevelGroup(
        title = stringResource(R.string.ds_violence),
        description = stringResource(R.string.ds_violence_hint),
        labels =
            persistentListOf(
                stringResource(R.string.ds_level_safe),
                stringResource(R.string.ds_violence_violent),
                stringResource(R.string.ds_violence_brutal),
            ),
        selectedIndex = options.violence.ordinal,
        onSelect = { actions.onSelectViolence(ViolenceChoice.entries[it]) },
    )
}

/** A slider, or chips where its labels do not fit at their size. */
@Composable
private fun LevelGroup(
    title: String,
    description: String?,
    labels: ImmutableList<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        if (isNarrow(maxWidth)) {
            LevelChips(title, description, labels, selectedIndex, onSelect)
        } else {
            LevelSlider(title, labels, selectedIndex, onSelect, description = description)
        }
    }
}

@Composable
private fun LevelChips(
    title: String,
    description: String?,
    labels: ImmutableList<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    Column {
        Text(text = title, style = MaterialTheme.typography.bodyLarge)
        description?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Column(modifier = Modifier.padding(top = 8.dp).selectableGroup()) {
            PanelChipRow {
                labels.forEachIndexed { index, label ->
                    FilterPanelChip(
                        text = label,
                        isSelected = index == selectedIndex,
                        modifier = Modifier.semantics { role = Role.RadioButton },
                        onClick = { onSelect(index) },
                    )
                }
            }
        }
    }
}

internal val PreviewOptions = PageOptionsUi(SpoilerChoice.Hide, SexualChoice.Suggestive, ViolenceChoice.Brutal)
internal val PreviewOptionsActions = PageOptionsActions({}, {}, {})

@Composable
private fun PreviewOfOptions() {
    PreviewSurface {
        Column(modifier = Modifier.padding(16.dp)) { PageOptionsContent(PreviewOptions, PreviewOptionsActions) }
    }
}

@PreviewLightDark
@Composable
private fun PageOptionsPreview() = PreviewOfOptions()

@Preview(name = "Light", widthDp = 320, heightDp = 800, fontScale = 2f)
@Preview(name = "Dark", widthDp = 320, heightDp = 800, fontScale = 2f, uiMode = PREVIEW_NIGHT)
@Composable
private fun PageOptionsLargeFont() = PreviewOfOptions()
