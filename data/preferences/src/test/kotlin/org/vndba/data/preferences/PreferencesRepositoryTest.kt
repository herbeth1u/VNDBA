package org.vndba.data.preferences

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.job
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.core.testing.RecordingErrorReporter
import org.vndba.data.preferences.datastore.PREFERENCES_FILE_NAME
import org.vndba.data.preferences.datastore.PreferenceKeys
import org.vndba.data.preferences.datastore.createPreferencesDataStore
import org.vndba.data.preferences.model.Consent
import org.vndba.data.preferences.model.SexualLevel
import org.vndba.data.preferences.model.SpoilerLevel
import org.vndba.data.preferences.model.ThemeMode
import org.vndba.data.preferences.model.TitlesLanguage
import org.vndba.data.preferences.model.UserPreferences
import org.vndba.data.preferences.model.ViolenceLevel
import org.vndba.support.vndbmodel.Language
import org.vndba.support.vndbmodel.Platform
import java.io.File
import java.io.IOException
import java.nio.file.Files

class PreferencesRepositoryTest {
    private val directory = Files.createTempDirectory("vndba-preferences").toFile()
    private val file = File(directory, PREFERENCES_FILE_NAME)
    private val reporter = RecordingErrorReporter()

    @After
    fun cleanUp() {
        directory.deleteRecursively()
    }

    /** One life of the app on the file of [directory]. */
    private suspend fun <T> TestScope.withRepository(
        directory: File = this@PreferencesRepositoryTest.directory,
        block: suspend (PreferencesRepository) -> T,
    ): T = preferencesLife(directory, reporter) { block(it.get()) }

    /** The raw store on the same file, in a life of its own: DataStore allows one store on a file at a time. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun <T> TestScope.withRawStore(
        directory: File = this@PreferencesRepositoryTest.directory,
        block: suspend (DataStore<Preferences>) -> T,
    ): T {
        val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler) + SupervisorJob())
        return try {
            block(createPreferencesDataStore(directory, scope, onCorruption = { throw it }))
        } finally {
            scope.coroutineContext.job.cancelAndJoin()
        }
    }

    // The one place that repeats the defaults, in order to check them (PREF-6).
    @Test
    fun withoutAFileEveryPreferenceHasItsDefault() =
        runTest {
            val expected =
                UserPreferences(
                    themeMode = ThemeMode.System,
                    dynamicColors = true,
                    titlesLanguage = TitlesLanguage.Romanized,
                    spoilerLevel = SpoilerLevel.Hide,
                    spoilIfFinished = false,
                    sexualLevel = SexualLevel.Safe,
                    violenceLevel = ViolenceLevel.Safe,
                    defaultReleaseLanguages = emptySet(),
                    defaultReleasePlatforms = emptySet(),
                    resetFiltersAtStartup = false,
                    crashReports = Consent.Unknown,
                )

            assertEquals(expected, withRepository { it.preferences.first() })
            assertEquals(emptyList<Throwable>(), reporter.captured)
            assertFalse("the read created the file", file.exists())
        }

    @Test
    fun everyValueSurvivesARestart() =
        runTest {
            var expected = UserPreferences.Default

            suspend fun check(
                changed: UserPreferences,
                save: suspend (PreferencesRepository) -> Unit,
            ) {
                // Each value differs from the stored one, the default included: a setter that does nothing fails here.
                assertFalse("$changed changes nothing", changed == expected)
                expected = changed
                withRepository { save(it) }
                assertEquals(expected, withRepository { it.preferences.first() })
            }

            // The first entry of each enum is its default, so it comes last.
            ThemeMode.entries.reversed().forEach { value ->
                check(expected.copy(themeMode = value)) { it.setThemeMode(value) }
            }
            TitlesLanguage.entries.reversed().forEach { value ->
                check(expected.copy(titlesLanguage = value)) { it.setTitlesLanguage(value) }
            }
            SpoilerLevel.entries.reversed().forEach { value ->
                check(expected.copy(spoilerLevel = value)) { it.setSpoilerLevel(value) }
            }
            SexualLevel.entries.reversed().forEach { value ->
                check(expected.copy(sexualLevel = value)) { it.setSexualLevel(value) }
            }
            ViolenceLevel.entries.reversed().forEach { value ->
                check(expected.copy(violenceLevel = value)) { it.setViolenceLevel(value) }
            }
            // The empty set comes last, as the default. An unknown code is kept.
            listOf(setOf(Language.Known.ChineseSimplified, Language.Unrecognised("xx")), emptySet()).forEach { value ->
                check(expected.copy(defaultReleaseLanguages = value)) { it.setDefaultReleaseLanguages(value) }
            }
            listOf(setOf(Platform.Known.Windows, Platform.Unrecognised("zzz")), emptySet()).forEach { value ->
                check(expected.copy(defaultReleasePlatforms = value)) { it.setDefaultReleasePlatforms(value) }
            }
            Consent.entries.reversed().forEach { value ->
                check(expected.copy(crashReports = value)) { it.setCrashReports(value) }
            }
            listOf(false, true).forEach { value ->
                check(expected.copy(dynamicColors = value)) { it.setDynamicColors(value) }
            }
            listOf(true, false).forEach { value ->
                check(expected.copy(spoilIfFinished = value)) { it.setSpoilIfFinished(value) }
                check(expected.copy(resetFiltersAtStartup = value)) { it.setResetFiltersAtStartup(value) }
            }
            assertEquals(emptyList<Throwable>(), reporter.captured)
        }

    @Test
    fun aSetterWritesOnlyItsKey() =
        runTest {
            suspend fun check(
                name: String,
                value: Any,
                save: suspend (PreferencesRepository) -> Unit,
            ) {
                val newDirectory = File(directory, "$name-$value")
                withRepository(newDirectory) { save(it) }
                val stored = withRawStore(newDirectory) { it.data.first().asMap() }
                assertEquals(mapOf(name to value), stored.mapKeys { (key, _) -> key.name })
            }

            check("theme", "system") { it.setThemeMode(ThemeMode.System) }
            check("theme", "light") { it.setThemeMode(ThemeMode.Light) }
            check("theme", "dark") { it.setThemeMode(ThemeMode.Dark) }
            check("dynamic_colors", true) { it.setDynamicColors(true) }
            check("titles_language", "romanized") { it.setTitlesLanguage(TitlesLanguage.Romanized) }
            check("titles_language", "original") { it.setTitlesLanguage(TitlesLanguage.Original) }
            check("spoiler_level", "hide") { it.setSpoilerLevel(SpoilerLevel.Hide) }
            check("spoiler_level", "minor") { it.setSpoilerLevel(SpoilerLevel.Minor) }
            check("spoiler_level", "all") { it.setSpoilerLevel(SpoilerLevel.All) }
            check("spoil_if_finished", true) { it.setSpoilIfFinished(true) }
            check("sexual_level", "safe") { it.setSexualLevel(SexualLevel.Safe) }
            check("sexual_level", "suggestive") { it.setSexualLevel(SexualLevel.Suggestive) }
            check("sexual_level", "explicit") { it.setSexualLevel(SexualLevel.Explicit) }
            check("violence_level", "safe") { it.setViolenceLevel(ViolenceLevel.Safe) }
            check("violence_level", "violent") { it.setViolenceLevel(ViolenceLevel.Violent) }
            check("violence_level", "brutal") { it.setViolenceLevel(ViolenceLevel.Brutal) }
            check("release_languages", setOf("ja", "pt-br")) {
                it.setDefaultReleaseLanguages(setOf(Language.Known.Japanese, Language.Known.PortugueseBrazil))
            }
            check("release_platforms", setOf("win", "lin")) {
                it.setDefaultReleasePlatforms(setOf(Platform.Known.Windows, Platform.Known.Linux))
            }
            check("reset_filters_at_startup", true) { it.setResetFiltersAtStartup(true) }
            check("crash_reports", "unknown") { it.setCrashReports(Consent.Unknown) }
            check("crash_reports", "granted") { it.setCrashReports(Consent.Granted) }
            check("crash_reports", "denied") { it.setCrashReports(Consent.Denied) }
        }

    @Test
    fun anUnknownValueReadsAsTheDefaultOfItsPreference() =
        runTest {
            withRawStore { store ->
                store.edit {
                    it[PreferenceKeys.THEME] = "sepia"
                    it[PreferenceKeys.SPOILER_LEVEL] = "HIDE"
                    it[PreferenceKeys.SEXUAL_LEVEL] = ""
                    it[PreferenceKeys.CRASH_REPORTS] = "Granted"
                    it[PreferenceKeys.TITLES_LANGUAGE] = "original"
                }
            }

            assertEquals(
                UserPreferences.Default.copy(titlesLanguage = TitlesLanguage.Original),
                withRepository { it.preferences.first() },
            )
            assertEquals(emptyList<Throwable>(), reporter.captured)
        }

    @Test
    fun aCorruptedFileGivesTheDefaultsAndIsReportedOnce() =
        runTest {
            // A field of 127 bytes that is cut.
            file.writeBytes(byteArrayOf(0x0A, 0x7F))

            withRepository { repository ->
                assertEquals(UserPreferences.Default, repository.preferences.first())
                assertEquals(UserPreferences.Default, repository.preferences.first())
                assertTrue("${reporter.captured}", reporter.captured.single() is CorruptionException)

                repository.setThemeMode(ThemeMode.Dark)
            }

            assertEquals(
                UserPreferences.Default.copy(themeMode = ThemeMode.Dark),
                withRepository { it.preferences.first() },
            )
            assertEquals(1, reporter.captured.size)
        }

    @Test
    fun anUnreadableFileGivesTheDefaultsWithoutAReport() =
        runTest {
            assertTrue(file.mkdir())

            withRepository { repository ->
                // `toList` returns: the flow completes.
                assertEquals(listOf(UserPreferences.Default), repository.preferences.toList())

                val failure = runCatching { repository.setCrashReports(Consent.Granted) }.exceptionOrNull()
                assertTrue("expected IOException, got $failure", failure is IOException)

                assertTrue(file.delete())
                repository.setCrashReports(Consent.Granted)
                assertEquals(UserPreferences.Default.copy(crashReports = Consent.Granted), repository.preferences.first())
                assertEquals(emptyList<Throwable>(), reporter.captured)
            }
        }
}
