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
import org.junit.Rule
import org.junit.Test
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.get

/** TEST-3: `Dispatchers.setMain(UnconfinedTestDispatcher())`, collection in `backgroundScope`, assertion on `.value`. */
@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest : KoinTest {
    @get:Rule
    val koinRule = KoinTestRule.create { modules(searchFeatureModule) }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun theDestinationStartsAsAnEmptyState() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = get<SearchViewModel>()
            backgroundScope.launch { viewModel.uiState.collect {} }

            assertEquals(SearchUiState.Empty, viewModel.uiState.value)
        }

    @Test
    fun theQueryStartsEmpty() {
        assertEquals("", get<SearchViewModel>().text)
    }

    @Test
    fun anEditIsVisibleAtOnceWithoutAnyCoroutine() {
        val viewModel = get<SearchViewModel>()

        for (text in listOf("steins", "steins;gate", "")) {
            viewModel.query.value.setTextAndPlaceCursorAtEnd(text)
            assertEquals(text, viewModel.text)
        }
    }

    @Test
    fun theQueryDoesNotChangeTheUiState() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = get<SearchViewModel>()
            backgroundScope.launch { viewModel.uiState.collect {} }

            viewModel.query.value.setTextAndPlaceCursorAtEnd("novel 2")
            Snapshot.sendApplyNotifications()

            assertEquals(SearchUiState.Empty, viewModel.uiState.value)
        }
}

private val SearchViewModel.text: String get() = query.value.text.toString()
