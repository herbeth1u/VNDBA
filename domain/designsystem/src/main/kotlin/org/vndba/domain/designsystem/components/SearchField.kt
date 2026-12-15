package org.vndba.domain.designsystem.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import org.vndba.domain.designsystem.R
import org.vndba.domain.designsystem.icons.AppIcon
import org.vndba.domain.designsystem.preview.PreviewSurface

/**
 * A stateless search field: it shows [value] and reports every change through [onValueChange], and nothing else. The
 * text is owned by the caller, which reads it from its own `StateFlow<String>` (`ARCH-STATE-4`). There is no
 * `TextFieldState` (`ARCH-STATE-3`) and the field never asks for focus, so the keyboard never opens by itself
 * (`UI-1`). [placeholder] is prepared by the caller.
 *
 * The clear button appears when there is text and sets it to the empty string through [onValueChange].
 */
@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onSearch: () -> Unit = {},
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        placeholder = { Text(placeholder) },
        leadingIcon = { Icon(painter = AppIcon.Search.painter(), contentDescription = null) },
        trailingIcon =
            if (value.isEmpty()) {
                null
            } else {
                {
                    IconButton(onClick = { onValueChange("") }) {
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
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
    )
}

@PreviewLightDark
@Composable
private fun SearchFieldPreview() {
    PreviewSurface {
        Column(modifier = Modifier.padding(16.dp)) {
            SearchField(value = "", onValueChange = {}, placeholder = "Search visual novels")
            Spacer(Modifier.padding(8.dp))
            SearchField(value = "steins", onValueChange = {}, placeholder = "Search visual novels")
        }
    }
}
