package org.vndba.feature.search

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import org.vndba.domain.designsystem.components.AppTopBar
import org.vndba.domain.designsystem.components.SearchField
import org.vndba.domain.designsystem.icons.AppIcon
import org.vndba.domain.designsystem.state.EmptyState
import org.vndba.domain.designsystem.theme.VndbaTheme

/**
 * The Search screen. It has a Scaffold and no ViewModel (ARCH-STATE-9); the Scaffold applies the insets (UI-1).
 *
 * [query] is the text of the field and comes from its own `StateFlow`, not from [uiState] (ARCH-STATE-4). The field
 * never asks for focus, so the keyboard does not open by itself (UI-1). Nothing is searched in lot L1: there is no data
 * behind the field.
 */
@Composable
fun SearchScreen(
    uiState: SearchUiState,
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            Column {
                AppTopBar(title = stringResource(R.string.search_title))
                SearchField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = stringResource(R.string.search_field_placeholder),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        },
    ) { innerPadding ->
        when (uiState) {
            SearchUiState.Empty -> {
                EmptyState(
                    title = stringResource(R.string.search_empty_title),
                    message = stringResource(R.string.search_empty_message),
                    icon = AppIcon.Search,
                    modifier = Modifier.padding(innerPadding),
                )
            }
        }
    }
}

/** The two texts a preview shows: an empty field with its placeholder, and a field with text and its clear button. */
private class QueryProvider : PreviewParameterProvider<String> {
    override val values = sequenceOf("", "steins gate")
}

@PreviewLightDark
@Composable
private fun SearchScreenPreview(
    @PreviewParameter(QueryProvider::class) query: String,
) {
    VndbaTheme(dynamicColor = false) {
        SearchScreen(uiState = SearchUiState.Empty, query = query, onQueryChange = {})
    }
}
