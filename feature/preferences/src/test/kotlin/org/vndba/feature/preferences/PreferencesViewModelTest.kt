package org.vndba.feature.preferences

import androidx.lifecycle.ViewModelStore
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.confirmVerified
import io.mockk.every
import io.mockk.just
import io.mockk.mockkClass
import io.mockk.runs
import io.mockk.verify
import kotlinx.collections.immutable.persistentSetOf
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
import org.vndba.core.testing.BreakableSource
import org.vndba.core.testing.MainDispatcherRule
import org.vndba.core.testing.RecordingErrorReporter
import org.vndba.core.testing.TestAppDispatchers
import org.vndba.data.config.RemoteConfigRepository
import org.vndba.data.config.model.RemoteConfig
import org.vndba.data.preferences.PreferencesRepository
import org.vndba.data.preferences.model.Consent
import org.vndba.data.preferences.model.SexualLevel
import org.vndba.data.preferences.model.SpoilerLevel
import org.vndba.data.preferences.model.ThemeMode
import org.vndba.data.preferences.model.TitlesLanguage
import org.vndba.data.preferences.model.UserPreferences
import org.vndba.data.preferences.model.ViolenceLevel
import org.vndba.domain.designsystem.message.UiText
import org.vndba.domain.vnformatting.languagesByName
import org.vndba.domain.vnformatting.listed
import org.vndba.domain.vnformatting.toUi
import org.vndba.support.vndbmodel.Language
import org.vndba.support.vndbmodel.Platform
import java.io.IOException

/** TEST-3 and TEST-12: the two Repositories are mocks, everything else is a fake. */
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

    private val store = BreakableSource()

    private val remoteConfig = MutableStateFlow(RemoteConfig.Default)

    private lateinit var repository: PreferencesRepository

    @Before
    fun setUp() {
        repository =
            declareMock {
                every { preferences } returns store.flowOf(stored.filterNotNull())
                coEvery { setThemeMode(any()) } just runs
                coEvery { setDynamicColors(any()) } just runs
                coEvery { setTitlesLanguage(any()) } just runs
                coEvery { setSpoilerLevel(any()) } just runs
                coEvery { setSpoilIfFinished(any()) } just runs
                coEvery { setSexualLevel(any()) } just runs
                coEvery { setViolenceLevel(any()) } just runs
                coEvery { setDefaultReleaseLanguages(any()) } just runs
                coEvery { setDefaultReleasePlatforms(any()) } just runs
                coEvery { setResetFiltersAtStartup(any()) } just runs
                coEvery { setCrashReports(any()) } just runs
            }
        declareMock<RemoteConfigRepository> { every { config } returns remoteConfig }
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
            assertEquals(stateOf(choices = null), viewModel.uiState.value)

            val preferences =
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
                    defaultReleaseLanguages = emptySet(),
                    defaultReleasePlatforms = emptySet(),
                )
            stored.value = preferences

            val choices =
                PreferencesChoices(
                    themeMode = ThemeOption.Dark,
                    dynamicColors = false,
                    titlesLanguage = TitlesOption.Original,
                    spoilerLevel = SpoilerOption.Minor,
                    spoilIfFinished = true,
                    sexualLevel = SexualOption.Suggestive,
                    violenceLevel = ViolenceOption.Brutal,
                    // `theDefaultsOfTheReleases` checks the content of these two.
                    releaseLanguages = preferences.toChoices().releaseLanguages,
                    releasePlatforms = preferences.toChoices().releasePlatforms,
                    resetFiltersAtStartup = true,
                    sendCrashReports = false,
                )
            assertEquals(stateOf(choices), viewModel.uiState.value)

            val address = "https://example.org/privacy"
            remoteConfig.value = RemoteConfig.Default.copy(privacyPolicyUrl = address)
            assertEquals(PreferencesUiState(choices, address, message = null), viewModel.uiState.value)
        }

    /** `ARCH-STATE-25`. */
    @Test
    fun anUnreadableStoreIsAnErrorThenABanner() =
        runTest(UnconfinedTestDispatcher()) {
            stored.value = UserPreferences.Default
            store.breakDown()
            val viewModel = collectedViewModel()
            assertEquals(stateOf(choices = null).copy(hasReadFailed = true), viewModel.uiState.value)

            store.repair()
            viewModel.onRetry()
            val read = viewModel.uiState.value
            assertEquals(stateOf(UserPreferences.Default.toChoices()), read)

            store.breakDown()
            assertEquals(read.copy(hasReadFailed = true), viewModel.uiState.value)
            store.repair()
            viewModel.onRetry()
            assertEquals(read, viewModel.uiState.value)
            assertEquals(List(2) { "${store.failure}" }, errorReporter.captured.map { "$it" })
        }

    @Test
    fun theSwitchFollowsTheStoredConsent() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = collectedViewModel()
            listOf(Consent.Granted to true, Consent.Unknown to false, Consent.Denied to false).forEach { (consent, isOn) ->
                stored.value = UserPreferences.Default.copy(crashReports = consent)
                assertEquals(
                    "$consent",
                    isOn,
                    viewModel.uiState.value.choices
                        ?.sendCrashReports,
                )
            }

            viewModel.onChange(PreferenceChange.CrashReports(true))
            coVerify(exactly = 1) { repository.setCrashReports(Consent.Granted) }
            viewModel.onChange(PreferenceChange.CrashReports(false))
            coVerify(exactly = 1) { repository.setCrashReports(Consent.Denied) }
            coVerify(exactly = 2) { repository.setCrashReports(any()) }

            coEvery { repository.setCrashReports(any()) } throws IOException("test")
            viewModel.onChange(PreferenceChange.CrashReports(true))
            assertEquals(PreferencesMessageUiState.SaveFailed, viewModel.uiState.value.message)
            assertEquals(
                false,
                viewModel.uiState.value.choices
                    ?.sendCrashReports,
            )
        }

    @Test
    fun eachChangeCallsItsSetter() =
        runTest(UnconfinedTestDispatcher()) {
            stored.value = UserPreferences.Default
            val viewModel = collectedViewModel()

            viewModel.onChange(PreferenceChange.Theme(ThemeOption.Dark))
            viewModel.onChange(PreferenceChange.DynamicColors(false))
            viewModel.onChange(PreferenceChange.Titles(TitlesOption.Original))
            viewModel.onChange(PreferenceChange.Spoilers(SpoilerOption.All))
            viewModel.onChange(PreferenceChange.SpoilIfFinished(true))
            viewModel.onChange(PreferenceChange.Sexual(SexualOption.Suggestive))
            viewModel.onChange(PreferenceChange.Violence(ViolenceOption.Violent))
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
    fun everyChoiceIsConvertedBothWays() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = collectedViewModel()

            ThemeMode.entries.forEach { value ->
                stored.value = UserPreferences.Default.copy(themeMode = value)
                val option = checkNotNull(viewModel.uiState.value.choices).themeMode
                assertEquals(value.name, option.name)
                viewModel.onChange(PreferenceChange.Theme(option))
                coVerify(exactly = 1) { repository.setThemeMode(value) }
            }

            TitlesLanguage.entries.forEach { value ->
                stored.value = UserPreferences.Default.copy(titlesLanguage = value)
                val option = checkNotNull(viewModel.uiState.value.choices).titlesLanguage
                assertEquals(value.name, option.name)
                viewModel.onChange(PreferenceChange.Titles(option))
                coVerify(exactly = 1) { repository.setTitlesLanguage(value) }
            }

            SpoilerLevel.entries.forEach { value ->
                stored.value = UserPreferences.Default.copy(spoilerLevel = value)
                val option = checkNotNull(viewModel.uiState.value.choices).spoilerLevel
                assertEquals(value.name, option.name)
                viewModel.onChange(PreferenceChange.Spoilers(option))
                coVerify(exactly = 1) { repository.setSpoilerLevel(value) }
            }

            SexualLevel.entries.forEach { value ->
                stored.value = UserPreferences.Default.copy(sexualLevel = value)
                val option = checkNotNull(viewModel.uiState.value.choices).sexualLevel
                assertEquals(value.name, option.name)
                viewModel.onChange(PreferenceChange.Sexual(option))
                coVerify(exactly = 1) { repository.setSexualLevel(value) }
            }

            ViolenceLevel.entries.forEach { value ->
                stored.value = UserPreferences.Default.copy(violenceLevel = value)
                val option = checkNotNull(viewModel.uiState.value.choices).violenceLevel
                assertEquals(value.name, option.name)
                viewModel.onChange(PreferenceChange.Violence(option))
                coVerify(exactly = 1) { repository.setViolenceLevel(value) }
            }
        }

    @Test
    fun theDefaultsOfTheReleases() =
        runTest(UnconfinedTestDispatcher()) {
            stored.value = UserPreferences.Default
            val viewModel = collectedViewModel()

            fun choices() = checkNotNull(viewModel.uiState.value.choices)

            fun MultiChoiceUi.selected() = options.filter { it.isSelected }.map { it.code }

            val noLanguage = choices().releaseLanguages
            assertEquals(UiText.Resource(R.string.preferences_all_languages), noLanguage.summary)
            assertEquals(languagesByName.map { it.code }, noLanguage.options.map { it.code })
            assertEquals(emptyList<String>(), noLanguage.selected())
            assertFalse(noLanguage.hasSelection)
            val noPlatform = choices().releasePlatforms
            assertEquals(UiText.Resource(R.string.preferences_all_platforms), noPlatform.summary)
            assertEquals(Platform.Known.entries.map { it.code }, noPlatform.options.map { it.code })
            assertEquals(emptyList<String>(), noPlatform.selected())

            // The order is the one of the sheet, not the one of the taps, and an unknown code is the last one.
            val languages = setOf(Language.of("xyz"), Language.Known.Japanese, Language.Known.English)
            val platforms = setOf(Platform.Known.PlayStation2, Platform.Known.Windows)
            stored.value =
                UserPreferences.Default.copy(defaultReleaseLanguages = languages, defaultReleasePlatforms = platforms)
            val names = listOf(Language.Known.English, Language.Known.Japanese, Language.of("xyz")).map { it.toUi().name }
            assertEquals(listed(names), choices().releaseLanguages.summary)
            with(choices().releaseLanguages) {
                assertEquals(listOf("en", "ja", "xyz"), selected())
                assertTrue(hasSelection)
                assertEquals(setOf("en", "xyz"), codesAfterTap("ja"))
                assertEquals(setOf("en", "fr", "ja", "xyz"), codesAfterTap("fr"))
            }
            assertEquals(
                listed(
                    listOf(
                        Platform.Known.Windows
                            .toUi()
                            .name,
                        Platform.Known.PlayStation2
                            .toUi()
                            .name,
                    ),
                ),
                choices().releasePlatforms.summary,
            )
            assertEquals(listOf("win", "ps2"), choices().releasePlatforms.selected())

            viewModel.onChange(PreferenceChange.ReleaseLanguages(persistentSetOf("en", "xyz")))
            viewModel.onChange(PreferenceChange.ReleasePlatforms(persistentSetOf("win")))
            viewModel.onChange(PreferenceChange.ReleaseLanguages(persistentSetOf()))
            viewModel.onChange(PreferenceChange.ReleasePlatforms(persistentSetOf()))
            coVerifyOrder {
                repository.setDefaultReleaseLanguages(setOf(Language.Known.English, Language.of("xyz")))
                repository.setDefaultReleasePlatforms(setOf(Platform.Known.Windows))
                repository.setDefaultReleaseLanguages(emptySet())
                repository.setDefaultReleasePlatforms(emptySet())
            }
        }

    @Test
    fun theChangesAreSavedInTheOrderOfTheTaps() =
        runTest(UnconfinedTestDispatcher()) {
            stored.value = UserPreferences.Default
            val firstWrite = CompletableDeferred<Unit>()
            coEvery { repository.setThemeMode(ThemeMode.Dark) } coAnswers { firstWrite.await() }
            val viewModel = collectedViewModel()

            viewModel.onChange(PreferenceChange.Theme(ThemeOption.Dark))
            viewModel.onChange(PreferenceChange.Theme(ThemeOption.Light))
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

            viewModel.onChange(PreferenceChange.Theme(ThemeOption.Dark))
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

            viewModel.onChange(PreferenceChange.Theme(ThemeOption.Dark))
            assertEquals(stateOf(before, PreferencesMessageUiState.SaveFailed), viewModel.uiState.value)
            assertEquals(listOf<Throwable>(failure), errorReporter.captured)

            viewModel.onMessageShown()
            assertNull(viewModel.uiState.value.message)

            viewModel.onChange(PreferenceChange.DynamicColors(false))
            coVerify(exactly = 1) { repository.setDynamicColors(false) }
            assertNull(viewModel.uiState.value.message)

            coEvery { repository.setThemeMode(any()) } throws ExpectedTestFailure()
            viewModel.onChange(PreferenceChange.Theme(ThemeOption.Dark))
            assertEquals(PreferencesMessageUiState.SaveFailed, viewModel.uiState.value.message)
            assertEquals(listOf<Throwable>(failure), errorReporter.captured)
        }

    private fun stateOf(
        choices: PreferencesChoices?,
        message: PreferencesMessageUiState? = null,
    ) = PreferencesUiState(choices, RemoteConfig.Default.privacyPolicyUrl, message)

    private class ExpectedTestFailure :
        IOException("test"),
        ExpectedFailure
}
