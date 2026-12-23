package org.vndba.feature.explore

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.get
import org.vndba.core.testing.MainDispatcherRule

/** TEST-3: `MainDispatcherRule`, collection in `backgroundScope`, assertion on `.value`. */
@OptIn(ExperimentalCoroutinesApi::class)
class ExploreViewModelTest : KoinTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val koinRule = KoinTestRule.create { modules(exploreFeatureModule) }

    @Test
    fun theDestinationStartsAsAnEmptyState() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = get<ExploreViewModel>()
            backgroundScope.launch { viewModel.uiState.collect {} }

            assertEquals(ExploreUiState.Empty, viewModel.uiState.value)
        }
}
