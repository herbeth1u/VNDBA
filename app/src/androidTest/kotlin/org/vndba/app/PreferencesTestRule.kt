package org.vndba.app

import kotlinx.coroutines.runBlocking
import org.junit.rules.ExternalResource
import org.koin.core.context.GlobalContext
import org.vndba.data.preferences.PreferencesRepository
import org.vndba.data.preferences.model.ThemeMode
import org.vndba.data.preferences.model.UserPreferences

/** Starts and ends each test with the default preferences, on the real file. */
internal class PreferencesTestRule : ExternalResource() {
    val repository: PreferencesRepository get() = GlobalContext.get().get()

    override fun before() = restoreDefaults()

    override fun after() = restoreDefaults()

    /** From API 31 the system keeps the mode: one left by a test would recreate the Activity in the middle of the next. */
    private fun restoreDefaults() {
        val default = UserPreferences.Default
        runBlocking {
            repository.setThemeMode(default.themeMode)
            repository.setDynamicColors(default.dynamicColors)
            repository.setTitlesLanguage(default.titlesLanguage)
            repository.setSpoilerLevel(default.spoilerLevel)
            repository.setSpoilIfFinished(default.spoilIfFinished)
            repository.setSexualLevel(default.sexualLevel)
            repository.setViolenceLevel(default.violenceLevel)
            repository.setResetFiltersAtStartup(default.resetFiltersAtStartup)
            repository.setCrashReports(default.crashReports)
        }
        GlobalContext.get().get<SystemNightMode>().setMode(ThemeMode.System)
    }
}
