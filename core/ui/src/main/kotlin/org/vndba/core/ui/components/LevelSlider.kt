package org.vndba.core.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.vndba.core.ui.preview.PreviewSurface
import kotlin.math.roundToInt

/**
 * A discrete slider with one stop per label. It shows the labels and never a number. [description] is under the title,
 * and is read on its own.
 *
 * The thumb is at the value of the caller, not under the finger: it moves only when [selectedIndex] changes, so it
 * stays in place when the change fails. The slider is one accessible node with the name, the label of the level and the
 * action, so the title and the labels have no semantics of their own.
 */
@Suppress("LongParameterList") // The contract of lot L9, block 11.
@Composable
fun LevelSlider(
    title: String,
    labels: ImmutableList<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
) {
    val state =
        remember(labels.size) {
            SliderState(selectedIndex.toFloat(), labels.size - 2, 0f..labels.lastIndex.toFloat())
        }
    SideEffect { state.value = selectedIndex.toFloat() }
    Column(modifier = modifier) {
        Text(
            text = title,
            modifier = Modifier.clearAndSetSemantics {},
            style = MaterialTheme.typography.bodyLarge,
        )
        description?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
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
fun OneLineLabel(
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

@PreviewLightDark
@Composable
private fun LevelSliderPreview() {
    PreviewSurface {
        Column(Modifier.padding(16.dp)) {
            val labels = persistentListOf("Low", "Medium", "High")
            LevelSlider(title = "Without a description", labels = labels, selectedIndex = 0, onSelect = {})
            LevelSlider(
                title = "With a description",
                labels = labels,
                selectedIndex = 1,
                onSelect = {},
                modifier = Modifier.padding(top = 16.dp),
                description = "What the level changes.",
            )
        }
    }
}
