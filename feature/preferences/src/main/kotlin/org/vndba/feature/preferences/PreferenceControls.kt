package org.vndba.feature.preferences

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.collections.immutable.ImmutableList
import kotlin.math.roundToInt

@Composable
internal fun PreferenceSection(title: String) {
    Text(
        text = title,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp).semantics { heading() },
        color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.titleSmall,
    )
}

/** The whole row is the target. */
@Composable
internal fun SwitchPreference(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    ListItem(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = Modifier.semantics { role = Role.Switch },
        supportingContent = { Text(description) },
        trailingContent = { Switch(checked = checked, onCheckedChange = null) },
    ) {
        Text(title)
    }
}

/** A row that opens something. The whole row is the target. */
@Composable
internal fun LinkPreference(
    title: String,
    description: String,
    onClick: () -> Unit,
) {
    ListItem(
        onClick = onClick,
        modifier = Modifier.semantics { role = Role.Button },
        supportingContent = { Text(description) },
    ) {
        Text(title)
    }
}

/** A row of segments, one of which is selected. */
@Composable
internal fun ChoicePreference(
    title: String,
    labels: ImmutableList<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(text = title, style = MaterialTheme.typography.bodyLarge)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            labels.forEachIndexed { index, label ->
                SegmentedButton(
                    selected = index == selectedIndex,
                    onClick = { onSelect(index) },
                    shape = SegmentedButtonDefaults.itemShape(index, labels.size),
                ) {
                    OneLineLabel(text = label, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

/**
 * A discrete slider with one stop per label. It shows the labels and never a number.
 *
 * The thumb is at the stored value, not under the finger: it moves only when [selectedIndex] changes, so it stays in
 * place when the write fails. The slider is one accessible node with the name, the label of the level and the action,
 * so the title and the labels have no semantics of their own.
 */
@Composable
internal fun LevelPreference(
    title: String,
    labels: ImmutableList<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    val state =
        remember(labels.size) {
            SliderState(selectedIndex.toFloat(), labels.size - 2, 0f..labels.lastIndex.toFloat())
        }
    SideEffect { state.value = selectedIndex.toFloat() }
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(
            text = title,
            modifier = Modifier.clearAndSetSemantics {},
            style = MaterialTheme.typography.bodyLarge,
        )
        Slider(
            state = state,
            onValueChange = { value -> value.roundToInt().let { if (it != selectedIndex) onSelect(it) } },
            modifier =
                Modifier.semantics(mergeDescendants = true) {
                    contentDescription = title
                    stateDescription = labels[selectedIndex]
                },
        )
        Row(modifier = Modifier.fillMaxWidth().clearAndSetSemantics {}) {
            labels.forEachIndexed { index, label ->
                OneLineLabel(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.weight(1f),
                    textAlign =
                        when (index) {
                            0 -> TextAlign.Start
                            labels.lastIndex -> TextAlign.End
                            else -> TextAlign.Center
                        },
                )
            }
        }
    }
}

/** A label that shrinks to fit: with a large font, a long word would break in the middle. */
@Composable
private fun OneLineLabel(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    textAlign: TextAlign? = null,
) {
    Text(
        text = text,
        modifier = modifier,
        autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp),
        textAlign = textAlign,
        maxLines = 1,
        style = style,
    )
}
