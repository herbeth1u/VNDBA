package org.vndba.data.preferences

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.vndba.core.common.AppDispatchers
import org.vndba.core.info.AppInfo
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.testing.FakeAppInfo
import org.vndba.core.testing.RecordingErrorReporter
import org.vndba.core.testing.TestAppDispatchers
import java.io.File
import java.nio.file.Files

/** QUAL-2: `preferencesDataModule` resolves with what `:app` provides, and fails when one of these is missing. */
@OptIn(ExperimentalCoroutinesApi::class)
class PreferencesKoinControlTest {
    private val parent = Files.createTempDirectory("vndba-preferences").toFile()
    private val directory = File(parent, "datastore")

    private val fakesWithoutAppInfo =
        module {
            single<AppDispatchers> { TestAppDispatchers(UnconfinedTestDispatcher()) }
            single<ErrorReporter> { RecordingErrorReporter() }
        }

    @After
    fun cleanUp() {
        parent.deleteRecursively()
    }

    @Test
    fun theModuleResolvesWithoutTouchingTheDisk() =
        runTest {
            val appInfo = module { single<AppInfo> { FakeAppInfo(dataStoreDirectory = directory) } }
            val application = koinApplication { modules(preferencesDataModule, fakesWithoutAppInfo, appInfo) }
            try {
                assertNotNull(application.koin.get<PreferencesRepository>())
                assertFalse("resolving creates no directory", directory.exists())
            } finally {
                application.close()
            }
        }

    @Test
    fun withoutAppInfoTheModuleDoesNotResolve() {
        val application = koinApplication { modules(preferencesDataModule, fakesWithoutAppInfo) }
        try {
            val failure = runCatching { application.koin.get<PreferencesRepository>() }.exceptionOrNull()

            assertTrue("get() must fail without AppInfo", failure != null)
        } finally {
            application.close()
        }
    }
}
