package org.vndba.app

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.rules.ExternalResource
import org.koin.core.context.GlobalContext
import org.koin.core.context.loadKoinModules
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.vndba.data.session.SessionRepository

/**
 * Starts and ends each test without a session, with [FakeVndb] in place of the network. The Koin application of
 * `VndbaApplication` is kept for the whole process: a second DataStore on the same file would throw.
 */
internal class SessionTestRule : ExternalResource() {
    val repository: SessionRepository get() = GlobalContext.get().get()

    override fun before() {
        installFakeVndb
        FakeVndb.reset()
        runBlocking { repository.clearSession() }
    }

    override fun after() {
        runBlocking { repository.clearSession() }
        assertEquals("Paths that FakeVndb does not know", emptyList<String>(), FakeVndb.unexpectedPaths)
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
