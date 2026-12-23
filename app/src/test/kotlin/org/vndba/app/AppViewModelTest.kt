package org.vndba.app

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.get
import org.vndba.core.common.AppDispatchers
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.testing.MainDispatcherRule
import org.vndba.core.testing.RecordingErrorReporter
import org.vndba.core.testing.TestAppDispatchers

/** TEST-3: `MainDispatcherRule`, collection in `backgroundScope`, assertion on `.value`. */
@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModelTest : KoinTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val koinRule =
        KoinTestRule.create {
            modules(
                module {
                    viewModelOf(::AppViewModel)
                    single<ErrorReporter> { RecordingErrorReporter() }
                    // Created on the first use, so after `MainDispatcherRule` has started.
                    single<AppDispatchers> { TestAppDispatchers() }
                },
            )
        }

    @Test
    fun theStateIsLoadingBeforeTheFirstCollection() {
        assertEquals(AppUiState(screen = AppScreen.Loading), get<AppViewModel>().uiState.value)
    }

    @Test
    fun withNoReactionTheFirstCollectionTurnsLoadingIntoMain() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = get<AppViewModel>()
            backgroundScope.launch { viewModel.uiState.collect {} }

            assertEquals(AppUiState(screen = AppScreen.Main), viewModel.uiState.value)
        }
}
