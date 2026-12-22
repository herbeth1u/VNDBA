package org.vndba.feature.search

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** TEST-3: `Dispatchers.setMain(UnconfinedTestDispatcher())`, collection in `backgroundScope`, assertion on `.value`. */
@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {
    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun theDestinationStartsAsAnEmptyState() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = SearchViewModel()
            backgroundScope.launch { viewModel.uiState.collect {} }

            assertEquals(SearchUiState.Empty, viewModel.uiState.value)
        }

    @Test
    fun theQueryStartsEmpty() {
        assertEquals("", SearchViewModel().text)
    }

    @Test
    fun anEditIsVisibleAtOnceWithoutAnyCoroutine() {
        val viewModel = SearchViewModel()

        for (text in listOf("steins", "steins;gate", "")) {
            viewModel.query.value.setTextAndPlaceCursorAtEnd(text)
            assertEquals(text, viewModel.text)
        }
    }

    @Test
    fun theQueryDoesNotChangeTheUiState() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = SearchViewModel()
            backgroundScope.launch { viewModel.uiState.collect {} }

            viewModel.query.value.setTextAndPlaceCursorAtEnd("novel 2")
            Snapshot.sendApplyNotifications()

            assertEquals(SearchUiState.Empty, viewModel.uiState.value)
        }
}

private val SearchViewModel.text: String get() = query.value.text.toString()
