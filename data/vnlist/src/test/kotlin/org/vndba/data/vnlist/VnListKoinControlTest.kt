package org.vndba.data.vnlist

import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.koin.core.module.dsl.singleOf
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

/**
 * QUAL-2: negative controls of the includes. A module that does not include what its classes need must fail.
 * `Module.verify()` ignores a class whose constructor is internal (errata E9), and every class of this module that
 * needs an include has an internal constructor, so the controls resolve with `get()` (ARCH-MOD-12).
 */
class VnListKoinControlTest {
    private val parent = Files.createTempDirectory("vndba-vnlist").toFile()
    private val directory = File(parent, "datastore")

    private val fakesWithoutAppInfo =
        module {
            single<AppDispatchers> { TestAppDispatchers() }
            single<ErrorReporter> { RecordingErrorReporter() }
        }

    @After
    fun cleanUp() {
        parent.deleteRecursively()
    }

    @Test
    fun negativeControlTheDatabaseSourceWithoutItsDaoFailsToResolve() {
        // `VnListDatabaseDataSource` needs `VnListDao`, which only the app defines: here nothing provides it.
        val withoutDao = module { singleOf(::VnListDatabaseDataSource) }
        val koin = koinApplication { modules(withoutDao) }.koin

        val failure = runCatching { koin.get<VnListDatabaseDataSource>() }.exceptionOrNull()

        assertTrue("get() must fail without the DAO, got $failure", failure != null)
        koin.close()
    }

    @Test
    fun negativeControlAModuleWithoutItsIncludesFailsToResolve() {
        // The constructor is internal (`L2-I16`): only this module can name it.
        val withoutIncludes = module { singleOf(::VnListRepository) }
        val koin = koinApplication { modules(withoutIncludes) }.koin

        val failure = runCatching { koin.get<VnListRepository>() }.exceptionOrNull()

        assertTrue("get() must fail without the includes, got $failure", failure != null)
        koin.close()
    }

    @Test
    fun theStoredCriteriaResolveWithoutTouchingTheDisk() {
        val appInfo = module { single<AppInfo> { FakeAppInfo(dataStoreDirectory = directory) } }
        val application = koinApplication { modules(vnListDataModule, fakesWithoutAppInfo, appInfo) }
        try {
            assertNotNull(application.koin.get<VnListCriteriaRepository>())
            assertFalse("resolving creates no directory", directory.exists())
        } finally {
            application.close()
        }
    }

    @Test
    fun negativeControlTheStoredCriteriaWithoutAppInfoFailToResolve() {
        val application = koinApplication { modules(vnListDataModule, fakesWithoutAppInfo) }
        try {
            val failure = runCatching { application.koin.get<VnListCriteriaRepository>() }.exceptionOrNull()

            assertTrue("get() must fail without AppInfo", failure != null)
        } finally {
            application.close()
        }
    }
}
