package org.vndba.data.session

import com.google.crypto.tink.Aead
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.vndba.core.common.AppDispatchers
import org.vndba.core.info.AppInfo
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.logging.FeatureFlagReader
import org.vndba.core.testing.FakeAppInfo
import org.vndba.core.testing.FakeFeatureFlagReader
import org.vndba.core.testing.RecordingErrorReporter
import org.vndba.core.testing.TestAppDispatchers
import org.vndba.data.session.model.Account
import org.vndba.data.session.model.Permissions
import java.io.File

/**
 * QUAL-2: `sessionDataModule` resolves with what `:app` provides, and a module that does not include what its classes
 * need fails. `Module.verify()` ignores a class whose constructor is internal (errata E9 of lot L2), so the control
 * resolves with `get()`.
 */
class SessionKoinControlTest {
    private val parent = newTemporaryDirectory()

    @After
    fun cleanUp() {
        parent.deleteRecursively()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun theModuleResolvesWithoutTouchingTheDiskAndWritesInTheDirectoryOfAppInfo() =
        runTest {
            val directory = File(parent, "datastore")
            val aead = SoftwareAead()
            val fakes =
                module {
                    single<AppInfo> { FakeAppInfo(dataStoreDirectory = directory) }
                    single<AppDispatchers> { TestAppDispatchers(UnconfinedTestDispatcher(testScheduler)) }
                    single<ErrorReporter> { RecordingErrorReporter() }
                    single<FeatureFlagReader> { FakeFeatureFlagReader() }
                    single<Aead> { aead }
                }
            val application = koinApplication { modules(sessionDataModule, fakes) }
            try {
                val repository = application.koin.get<SessionRepository>()

                assertFalse("resolving creates no directory", directory.exists())
                assertEquals("resolving uses no key", 0, aead.encryptions + aead.decryptions)

                repository.saveSession(TEST_TOKEN, Account("u1", "alice", Permissions(listRead = true, listWrite = false)))

                assertTrue("the file exists after a save", File(directory, "session.preferences_pb").isFile)
            } finally {
                application.close()
            }
        }

    @Test
    fun negativeControlAModuleWithoutItsIncludesFailsToResolve() {
        // The constructor is internal (`L2-I16`): only this module can name it.
        val withoutIncludes = module { singleOf(::SessionRepository) }
        val koin = koinApplication { modules(withoutIncludes) }.koin

        val failure = runCatching { koin.get<SessionRepository>() }.exceptionOrNull()

        assertTrue("get() must fail without the includes, got $failure", failure != null)
        koin.close()
    }
}
