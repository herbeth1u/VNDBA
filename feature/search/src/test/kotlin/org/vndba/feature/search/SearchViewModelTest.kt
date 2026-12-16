package org.vndba.feature.search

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
        assertEquals("", SearchViewModel().query.value)
    }

    @Test
    fun aQueryChangeIsVisibleAtOnceWithoutAnyCoroutine() {
        val viewModel = SearchViewModel()

        viewModel.onQueryChange("steins")
        assertEquals("steins", viewModel.query.value)

        viewModel.onQueryChange("steins;gate")
        assertEquals("steins;gate", viewModel.query.value)

        viewModel.onQueryChange("")
        assertEquals("", viewModel.query.value)
    }

    @Test
    fun theQueryDoesNotChangeTheUiState() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = SearchViewModel()
            backgroundScope.launch { viewModel.uiState.collect {} }

            viewModel.onQueryChange("novel 2")

            assertEquals(SearchUiState.Empty, viewModel.uiState.value)
        }
}
