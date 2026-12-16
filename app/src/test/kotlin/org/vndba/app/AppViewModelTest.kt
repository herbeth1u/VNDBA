package org.vndba.app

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
class AppViewModelTest {
    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = AppViewModel(errorReporter = FakeErrorReporter(), dispatchers = TestAppDispatchers())

    @Test
    fun theStateIsLoadingBeforeTheFirstCollection() {
        assertEquals(AppUiState(screen = AppScreen.Loading), viewModel().uiState.value)
    }

    @Test
    fun withNoReactionTheFirstCollectionTurnsLoadingIntoMain() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = viewModel()
            backgroundScope.launch { viewModel.uiState.collect {} }

            assertEquals(AppUiState(screen = AppScreen.Main), viewModel.uiState.value)
        }
}
