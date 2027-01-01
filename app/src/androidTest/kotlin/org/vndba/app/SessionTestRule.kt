package org.vndba.app

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.rules.ExternalResource
import org.koin.core.context.GlobalContext
import org.koin.core.context.loadKoinModules
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.vndba.data.character.CharacterRepository
import org.vndba.data.release.ReleaseRepository
import org.vndba.data.session.SessionRepository
import org.vndba.data.session.model.Account
import org.vndba.data.session.model.Permissions
import org.vndba.data.vndetails.VnDetailsRepository
import org.vndba.data.vnlist.VnListRepository

/**
 * Starts and ends each test without a session, a list and details, with [FakeVndb] in place of the network. The Koin
 * application of `VndbaApplication` is kept for the whole process: a second DataStore on the same file would throw.
 */
internal class SessionTestRule : ExternalResource() {
    val repository: SessionRepository get() = GlobalContext.get().get()

    override fun before() {
        installFakeVndb
        FakeVndb.reset()
        clearAccount()
    }

    override fun after() {
        clearAccount()
        assertEquals("Paths that FakeVndb does not know", emptyList<String>(), FakeVndb.unexpectedPaths)
    }

    /** Logs in with every permission, and waits for the end of the synchronisation that follows. */
    fun logInAndSynchronise() {
        runBlocking {
            repository.saveSession(TEST_TOKEN, Account("u1", "alice", Permissions(listRead = true, listWrite = true)))
        }
        waitForTheEndOfTheSynchronisation()
    }

    /** Inside the guard, as a logout does: a synchronisation that still runs is stopped first. */
    private fun clearAccount() {
        val vnListRepository = GlobalContext.get().get<VnListRepository>()
        val vnDetailsRepository = GlobalContext.get().get<VnDetailsRepository>()
        val characterRepository = GlobalContext.get().get<CharacterRepository>()
        val releaseRepository = GlobalContext.get().get<ReleaseRepository>()
        runBlocking {
            repository.withoutOperations {
                vnListRepository.clearList()
                vnDetailsRepository.clearDetailsCache()
                characterRepository.clearCharacterCache()
                releaseRepository.clearReleaseCache()
                repository.clearSession()
            }
        }
    }

    private companion object {
        /**
         * Runs once per process, before anything creates the client. The name is the value of `VNDB_OKHTTP_CLIENT`,
         * written as a literal because `:app` cannot depend on `:support` (`ARCH-DEP-10`).
         */
        val installFakeVndb: Unit by lazy {
            loadKoinModules(
                module {
                    single(named("vndb")) { OkHttpClient.Builder().addInterceptor(FakeVndb).build() }
                },
            )
        }
    }
}
