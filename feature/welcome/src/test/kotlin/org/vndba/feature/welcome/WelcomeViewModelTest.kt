package org.vndba.feature.welcome

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockkClass
import io.mockk.runs
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.koin.dsl.module
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.get
import org.koin.test.mock.MockProviderRule
import org.koin.test.mock.declareMock
import org.vndba.core.common.AppDispatchers
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.testing.MainDispatcherRule
import org.vndba.core.testing.RecordingErrorReporter
import org.vndba.core.testing.TestAppDispatchers
import org.vndba.data.config.RemoteConfigRepository
import org.vndba.data.config.model.RemoteConfig
import org.vndba.data.preferences.PreferencesRepository
import org.vndba.data.preferences.model.Consent
import java.io.IOException

/** TEST-3 and TEST-12: the two Repositories are mocks, everything else is a fake. */
@OptIn(ExperimentalCoroutinesApi::class)
class WelcomeViewModelTest : KoinTest {
    private val errorReporter = RecordingErrorReporter()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val koinRule =
        KoinTestRule.create {
            modules(
                welcomeFeatureModule,
                module {
                    single<ErrorReporter> { errorReporter }
                    // Created on the first use, so after `MainDispatcherRule` has started.
                    single<AppDispatchers> { TestAppDispatchers() }
                },
            )
        }

    @get:Rule
    val mockRule = MockProviderRule.create { mockkClass(it) }

    /** Null until the store gives its first value. */
    private val remoteConfig = MutableStateFlow<RemoteConfig?>(RemoteConfig.Default)

    private lateinit var preferencesRepository: PreferencesRepository

    @Before
    fun setUp() {
        preferencesRepository = declareMock { coEvery { setCrashReports(any()) } just runs }
        declareMock<RemoteConfigRepository> { every { config } returns remoteConfig.filterNotNull() }
    }

    /** The ViewModel of Koin, with its state collected as the Route does it. */
    private fun TestScope.collectedViewModel(): WelcomeViewModel {
        val viewModel = get<WelcomeViewModel>()
        backgroundScope.launch { viewModel.uiState.collect {} }
        return viewModel
    }

    private fun verifyChoices(vararg choices: Consent) {
        coVerify(exactly = choices.size) { preferencesRepository.setCrashReports(any()) }
        choices.toSet().forEach { choice ->
            coVerify(exactly = choices.count { it == choice }) { preferencesRepository.setCrashReports(choice) }
        }
    }

    @Test
    fun eachButtonStoresItsChoice() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = collectedViewModel()

            viewModel.onAccept()
            verifyChoices(Consent.Granted)

            viewModel.onDecline()
            verifyChoices(Consent.Granted, Consent.Denied)
        }

    @Test
    fun theFirstOfTwoTapsWins() =
        runTest(UnconfinedTestDispatcher()) {
            val write = CompletableDeferred<Unit>()
            coEvery { preferencesRepository.setCrashReports(any()) } coAnswers { write.await() }
            val viewModel = collectedViewModel()
            assertTrue(viewModel.uiState.value.canChoose)

            viewModel.onDecline()
            viewModel.onAccept()
            verifyChoices(Consent.Denied)
            assertFalse(viewModel.uiState.value.canChoose)

            write.complete(Unit)
            verifyChoices(Consent.Denied)
            assertTrue(viewModel.uiState.value.canChoose)
        }

    @Test
    fun aFailureCanBeTriedAgain() =
        runTest(UnconfinedTestDispatcher()) {
            coEvery { preferencesRepository.setCrashReports(any()) } throws IOException("test")
            val viewModel = collectedViewModel()

            viewModel.onAccept()
            val expected =
                WelcomeUiState(
                    privacyPolicyUrl = RemoteConfig.Default.privacyPolicyUrl,
                    canChoose = true,
                    message = WelcomeMessageUiState.SaveFailed,
                )
            assertEquals(expected, viewModel.uiState.value)
            // Not the same instance: the coroutines copy an exception that leaves `withContext`, to complete its trace.
            assertEquals(listOf("java.io.IOException: test"), errorReporter.captured.map { it.toString() })

            viewModel.onMessageShown()
            assertNull(viewModel.uiState.value.message)

            coEvery { preferencesRepository.setCrashReports(any()) } just runs
            viewModel.onAccept()
            verifyChoices(Consent.Granted, Consent.Granted)
            assertNull(viewModel.uiState.value.message)
            assertEquals(1, errorReporter.captured.size)
        }

    @Test
    fun theLinkFollowsTheRemoteConfiguration() =
        runTest(UnconfinedTestDispatcher()) {
            remoteConfig.value = null
            val viewModel = collectedViewModel()
            assertEquals("https://herbeth1u.github.io/VNDBA/privacy/", viewModel.uiState.value.privacyPolicyUrl)

            remoteConfig.value = RemoteConfig.Default.copy(privacyPolicyUrl = "https://example.org/privacy")
            assertEquals("https://example.org/privacy", viewModel.uiState.value.privacyPolicyUrl)
        }
}
