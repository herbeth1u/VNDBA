package org.vndba.feature.preferences

import androidx.lifecycle.ViewModelStore
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.confirmVerified
import io.mockk.every
import io.mockk.just
import io.mockk.mockkClass
import io.mockk.runs
import io.mockk.verify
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
import org.vndba.core.logging.ExpectedFailure
import org.vndba.core.testing.MainDispatcherRule
import org.vndba.core.testing.RecordingErrorReporter
import org.vndba.core.testing.TestAppDispatchers
import org.vndba.data.preferences.PreferencesRepository
import org.vndba.data.preferences.model.Consent
import org.vndba.data.preferences.model.SexualLevel
import org.vndba.data.preferences.model.SpoilerLevel
import org.vndba.data.preferences.model.ThemeMode
import org.vndba.data.preferences.model.TitlesLanguage
import org.vndba.data.preferences.model.UserPreferences
import org.vndba.data.preferences.model.ViolenceLevel
import java.io.IOException

/** TEST-3 and TEST-12: the Repository is a mock, everything else is a fake. */
@OptIn(ExperimentalCoroutinesApi::class)
class PreferencesViewModelTest : KoinTest {
    private val errorReporter = RecordingErrorReporter()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val koinRule =
        KoinTestRule.create {
            modules(
                preferencesFeatureModule,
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
    private val stored = MutableStateFlow<UserPreferences?>(null)

    private lateinit var repository: PreferencesRepository

    @Before
    fun setUp() {
        repository =
            declareMock {
                every { preferences } returns stored.filterNotNull()
                coEvery { setThemeMode(any()) } just runs
                coEvery { setDynamicColors(any()) } just runs
                coEvery { setTitlesLanguage(any()) } just runs
                coEvery { setSpoilerLevel(any()) } just runs
                coEvery { setSpoilIfFinished(any()) } just runs
                coEvery { setSexualLevel(any()) } just runs
                coEvery { setViolenceLevel(any()) } just runs
                coEvery { setResetFiltersAtStartup(any()) } just runs
            }
    }

    /** The ViewModel of Koin, with its state collected as the Route does it. */
    private fun TestScope.collectedViewModel(): PreferencesViewModel {
        val viewModel = get<PreferencesViewModel>()
        backgroundScope.launch { viewModel.uiState.collect {} }
        return viewModel
    }

    @Test
    fun theScreenIsLoadingUntilTheStoreAnswers() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = collectedViewModel()
            assertEquals(PreferencesUiState(choices = null, message = null), viewModel.uiState.value)

            stored.value =
                UserPreferences(
                    themeMode = ThemeMode.Dark,
                    dynamicColors = false,
                    titlesLanguage = TitlesLanguage.Original,
                    spoilerLevel = SpoilerLevel.Minor,
                    spoilIfFinished = true,
                    sexualLevel = SexualLevel.Suggestive,
                    violenceLevel = ViolenceLevel.Brutal,
                    resetFiltersAtStartup = true,
                    crashReports = Consent.Unknown,
                )

            val choices =
                PreferencesChoices(
                    themeMode = ThemeMode.Dark,
                    dynamicColors = false,
                    titlesLanguage = TitlesLanguage.Original,
                    spoilerLevel = SpoilerLevel.Minor,
                    spoilIfFinished = true,
                    sexualLevel = SexualLevel.Suggestive,
                    violenceLevel = ViolenceLevel.Brutal,
                    resetFiltersAtStartup = true,
                )
            assertEquals(PreferencesUiState(choices = choices, message = null), viewModel.uiState.value)
        }

    @Test
    fun eachChangeCallsItsSetter() =
        runTest(UnconfinedTestDispatcher()) {
            stored.value = UserPreferences.Default
            val viewModel = collectedViewModel()

            viewModel.onChange(PreferenceChange.Theme(ThemeMode.Dark))
            viewModel.onChange(PreferenceChange.DynamicColors(false))
            viewModel.onChange(PreferenceChange.Titles(TitlesLanguage.Original))
            viewModel.onChange(PreferenceChange.Spoilers(SpoilerLevel.All))
            viewModel.onChange(PreferenceChange.SpoilIfFinished(true))
            viewModel.onChange(PreferenceChange.Sexual(SexualLevel.Suggestive))
            viewModel.onChange(PreferenceChange.Violence(ViolenceLevel.Violent))
            viewModel.onChange(PreferenceChange.ResetFilters(true))

            coVerify(exactly = 1) {
                repository.setThemeMode(ThemeMode.Dark)
                repository.setDynamicColors(false)
                repository.setTitlesLanguage(TitlesLanguage.Original)
                repository.setSpoilerLevel(SpoilerLevel.All)
                repository.setSpoilIfFinished(true)
                repository.setSexualLevel(SexualLevel.Suggestive)
                repository.setViolenceLevel(ViolenceLevel.Violent)
                repository.setResetFiltersAtStartup(true)
            }
            verify { repository.preferences }
            confirmVerified(repository)
        }

    @Test
    fun theChangesAreSavedInTheOrderOfTheTaps() =
        runTest(UnconfinedTestDispatcher()) {
            stored.value = UserPreferences.Default
            val firstWrite = CompletableDeferred<Unit>()
            coEvery { repository.setThemeMode(ThemeMode.Dark) } coAnswers { firstWrite.await() }
            val viewModel = collectedViewModel()

            viewModel.onChange(PreferenceChange.Theme(ThemeMode.Dark))
            viewModel.onChange(PreferenceChange.Theme(ThemeMode.Light))
            coVerify(exactly = 1) { repository.setThemeMode(any()) }
            coVerify(exactly = 1) { repository.setThemeMode(ThemeMode.Dark) }

            firstWrite.complete(Unit)
            coVerify(exactly = 1) { repository.setThemeMode(ThemeMode.Light) }
        }

    @Test
    fun aStartedWriteEndsAfterTheScreenIsClosed() =
        runTest(UnconfinedTestDispatcher()) {
            stored.value = UserPreferences.Default
            val write = CompletableDeferred<Unit>()
            var ended = false
            coEvery { repository.setThemeMode(any()) } coAnswers {
                write.await()
                ended = true
            }
            val viewModel = collectedViewModel()
            val store = ViewModelStore().apply { put("preferences", viewModel) }

            viewModel.onChange(PreferenceChange.Theme(ThemeMode.Dark))
            store.clear()
            assertFalse(ended)
            write.complete(Unit)

            assertTrue(ended)
            assertEquals(emptyList<Throwable>(), errorReporter.captured)
        }

    @Test
    fun aFailedWriteShowsAMessageAndKeepsTheValue() =
        runTest(UnconfinedTestDispatcher()) {
            stored.value = UserPreferences.Default
            val failure = IOException("test")
            coEvery { repository.setThemeMode(any()) } throws failure
            val viewModel = collectedViewModel()
            val before = viewModel.uiState.value.choices

            viewModel.onChange(PreferenceChange.Theme(ThemeMode.Dark))
            assertEquals(PreferencesUiState(before, PreferencesMessageUiState.SaveFailed), viewModel.uiState.value)
            assertEquals(listOf<Throwable>(failure), errorReporter.captured)

            viewModel.onMessageShown()
            assertNull(viewModel.uiState.value.message)

            viewModel.onChange(PreferenceChange.DynamicColors(false))
            coVerify(exactly = 1) { repository.setDynamicColors(false) }
            assertNull(viewModel.uiState.value.message)

            coEvery { repository.setThemeMode(any()) } throws ExpectedTestFailure()
            viewModel.onChange(PreferenceChange.Theme(ThemeMode.Dark))
            assertEquals(PreferencesMessageUiState.SaveFailed, viewModel.uiState.value.message)
            assertEquals(listOf<Throwable>(failure), errorReporter.captured)
        }

    private class ExpectedTestFailure :
        IOException("test"),
        ExpectedFailure
}
