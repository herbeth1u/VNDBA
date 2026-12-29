package org.vndba.app

import kotlinx.coroutines.runBlocking
import org.junit.rules.ExternalResource
import org.koin.core.context.GlobalContext
import org.koin.core.context.loadKoinModules
import org.koin.core.context.unloadKoinModules
import org.vndba.data.vnlist.VnListCriteriaRepository
import org.vndba.data.vnlist.model.VnListCriteria
import org.vndba.data.vnlist.vnListCriteriaModule

/**
 * Starts and ends each test with the default sort and without a filter, on the real file. Order 2 or less: before the
 * Activity starts and after `PreferencesTestRule`.
 */
internal class ListCriteriaTestRule : ExternalResource() {
    val repository: VnListCriteriaRepository get() = GlobalContext.get().get()

    override fun before() = restoreDefault()

    override fun after() = restoreDefault()

    /** Gives a new Repository on the same file: its first use is the start of a process again. */
    fun restartRepository() {
        unloadKoinModules(vnListCriteriaModule)
        loadKoinModules(vnListCriteriaModule)
    }

    private fun restoreDefault() = runBlocking { repository.update { VnListCriteria.Default } }
}
