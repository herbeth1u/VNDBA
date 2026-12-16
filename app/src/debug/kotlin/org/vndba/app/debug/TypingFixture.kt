package org.vndba.app.debug

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import org.vndba.domain.designsystem.components.SearchField
import org.vndba.domain.designsystem.theme.VndbaTheme
import org.vndba.feature.search.SearchRoute

/**
 * Debug only, never in the release APK (it is declared in `app/src/debug`). It hosts the field of the typing
 * regression test of lot L1 (`ARCH-STATE-4`; the script and the method are in `docs/process/testing.md`). It is
 * launched with `adb shell am start -n org.vndba.app/.debug.TypingFixtureActivity --es variant <name>`:
 * - `direct` (default): the real Search screen, whose field reads its text from its own `StateFlow` and nothing else.
 * - `combined`: the same field, whose text also feeds the `combine` of a `uiState`, on another dispatcher. The field
 *   still reads its text from its own `StateFlow`.
 * - `bound`: a negative control. It is the pattern that `ARCH-STATE-4` rejects: the field shows the text that came
 *   back through `uiState`. The test must be able to see this variant fail; it is never a variant to ship.
 */
class TypingFixtureActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val variant = intent.getStringExtra(EXTRA_VARIANT)
        setContent {
            VndbaTheme {
                when (variant) {
                    VARIANT_COMBINED -> TypingFixtureRoute(textFromUiState = false)
                    VARIANT_BOUND -> TypingFixtureRoute(textFromUiState = true)
                    else -> SearchRoute()
                }
            }
        }
    }

    private companion object {
        const val EXTRA_VARIANT = "variant"
        const val VARIANT_COMBINED = "combined"
        const val VARIANT_BOUND = "bound"
    }
}

/** What the fixture derives from the text, the way a filtered list will (lot L7). */
data class TypingFixtureUiState(
    val text: String = "",
    val length: Int = 0,
)

class TypingFixtureViewModel : ViewModel() {
    // The text of the field: public, synchronous, read directly by the Route for the field (ARCH-STATE-4).
    val query = MutableStateFlow("")

    private val seed = MutableStateFlow(0)

    // The text is also an input of the combine. `flowOn` makes the hop a real thread switch: the worst case.
    val uiState: StateFlow<TypingFixtureUiState> =
        combine(query, seed) { text, _ -> TypingFixtureUiState(text = text, length = text.length) }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TypingFixtureUiState())

    fun onQueryChange(value: String) = query.update { value }
}

/** [textFromUiState] is true for the `bound` negative control only: the field then shows `uiState.text`. */
@Composable
fun TypingFixtureRoute(
    textFromUiState: Boolean,
    modifier: Modifier = Modifier,
) {
    val viewModel = viewModel<TypingFixtureViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    TypingFixtureScreen(
        uiState = uiState,
        query = if (textFromUiState) uiState.text else query,
        onQueryChange = viewModel::onQueryChange,
        modifier = modifier,
    )
}

@Composable
fun TypingFixtureScreen(
    uiState: TypingFixtureUiState,
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding).padding(16.dp)) {
            SearchField(value = query, onValueChange = onQueryChange, placeholder = "Typing fixture")
            // Derived from the text through the combine; the test never reads it back.
            Text(text = "derived: ${uiState.length}", modifier = Modifier.padding(top = 16.dp))
        }
    }
}

@PreviewLightDark
@Composable
private fun TypingFixtureScreenPreview() {
    VndbaTheme(dynamicColor = false) {
        TypingFixtureScreen(uiState = TypingFixtureUiState("steins", 6), query = "steins", onQueryChange = {})
    }
}
