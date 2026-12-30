package org.vndba.domain.designsystem.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import org.vndba.core.ui.glass.GlassBackdrop
import org.vndba.domain.designsystem.R
import org.vndba.domain.designsystem.glass.GlassStyle
import org.vndba.domain.designsystem.glass.glassSurface
import org.vndba.domain.designsystem.icons.AppIcon
import org.vndba.domain.designsystem.preview.PreviewSurface
import org.vndba.domain.designsystem.preview.StripedGlassSource

private const val GLASS_BORDER_ALPHA = 0.7f
private val FieldShape = RoundedCornerShape(28.dp)

/**
 * A search field that shows and edits [state], and nothing else. The state is owned by the ViewModel of the caller,
 * which exposes it in its own `StateFlow` (`ARCH-STATE-3`, `ARCH-STATE-4`). The field never asks for focus, so the
 * keyboard never opens by itself (`UI-1`). [placeholder] is prepared by the caller.
 *
 * The clear button appears when there is text and clears it. With a [backdrop], the field is in glass over the content
 * that scrolls behind it (`UI-13`).
 */
@Suppress("LongParameterList") // The contract of lot L8, block 7: only the first two have no default.
@Composable
fun SearchField(
    state: TextFieldState,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: AppIcon = AppIcon.Search,
    onSearch: () -> Unit = {},
    backdrop: GlassBackdrop? = null,
) {
    TextField(
        state = state,
        modifier = modifier.fillMaxWidth().fieldGlass(backdrop),
        lineLimits = TextFieldLineLimits.SingleLine,
        placeholder = { Text(placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { Icon(painter = leadingIcon.painter(), contentDescription = null) },
        trailingIcon =
            if (state.text.isEmpty()) {
                null
            } else {
                {
                    IconButton(onClick = { state.clearText() }) {
                        Icon(
                            painter = AppIcon.Clear.painter(),
                            contentDescription = stringResource(R.string.ds_clear_text),
                        )
                    }
                }
            },
        shape = FieldShape,
        colors = fieldColors(isGlass = backdrop != null),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        onKeyboardAction = { onSearch() },
    )
}

@Composable
private fun Modifier.fieldGlass(backdrop: GlassBackdrop?): Modifier {
    if (backdrop == null) return this
    val colors = MaterialTheme.colorScheme
    return this
        .glassSurface(backdrop, GlassStyle.Field, colors.surfaceContainerHigh)
        .border(0.5.dp, colors.outlineVariant.copy(alpha = GLASS_BORDER_ALPHA), FieldShape)
}

/** On glass, the texts and the icons need the strongest colour, and the glass is the container. */
@Composable
private fun fieldColors(isGlass: Boolean): TextFieldColors {
    val colors = MaterialTheme.colorScheme
    val container = if (isGlass) Color.Transparent else colors.surfaceContainerHigh
    val secondary = if (isGlass) colors.onSurface else colors.onSurfaceVariant
    return TextFieldDefaults.colors(
        focusedContainerColor = container,
        unfocusedContainerColor = container,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        disabledIndicatorColor = Color.Transparent,
        errorIndicatorColor = Color.Transparent,
        focusedLeadingIconColor = secondary,
        unfocusedLeadingIconColor = secondary,
        focusedTrailingIconColor = secondary,
        unfocusedTrailingIconColor = secondary,
        focusedPlaceholderColor = secondary,
        unfocusedPlaceholderColor = secondary,
    )
}

@PreviewLightDark
@Composable
private fun SearchFieldPreview() {
    PreviewSurface {
        Column(modifier = Modifier.padding(16.dp)) {
            SearchField(state = TextFieldState(), placeholder = "Search visual novels")
            Spacer(Modifier.padding(8.dp))
            SearchField(state = TextFieldState("steins"), placeholder = "Search visual novels")
            Spacer(Modifier.padding(8.dp))
            StripedGlassSource { backdrop ->
                Column(modifier = Modifier.padding(8.dp)) {
                    SearchField(TextFieldState(), placeholder = "Search visual novels", backdrop = backdrop)
                    Spacer(Modifier.padding(4.dp))
                    SearchField(TextFieldState("steins"), placeholder = "Search visual novels", backdrop = backdrop)
                }
            }
        }
    }
}
