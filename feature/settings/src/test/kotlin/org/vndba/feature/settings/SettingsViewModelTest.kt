package org.vndba.feature.settings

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
class SettingsViewModelTest {
    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun theDestinationStartsAsAnEmptyState() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = SettingsViewModel()
            backgroundScope.launch { viewModel.uiState.collect {} }

            assertEquals(SettingsUiState.Empty, viewModel.uiState.value)
        }
}
