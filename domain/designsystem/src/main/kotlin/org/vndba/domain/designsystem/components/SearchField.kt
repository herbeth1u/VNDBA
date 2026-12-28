package org.vndba.domain.designsystem.components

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
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import org.vndba.domain.designsystem.R
import org.vndba.domain.designsystem.icons.AppIcon
import org.vndba.domain.designsystem.preview.PreviewSurface

/**
 * A search field that shows and edits [state], and nothing else. The state is owned by the ViewModel of the caller,
 * which exposes it in its own `StateFlow` (`ARCH-STATE-3`, `ARCH-STATE-4`). The field never asks for focus, so the
 * keyboard never opens by itself (`UI-1`). [placeholder] is prepared by the caller.
 *
 * The clear button appears when there is text and clears it.
 */
@Composable
fun SearchField(
    state: TextFieldState,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: AppIcon = AppIcon.Search,
    onSearch: () -> Unit = {},
) {
    TextField(
        state = state,
        modifier = modifier.fillMaxWidth(),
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
        shape = RoundedCornerShape(28.dp),
        colors =
            TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                errorIndicatorColor = Color.Transparent,
            ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        onKeyboardAction = { onSearch() },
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
        }
    }
}
