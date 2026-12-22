package org.vndba.app

import com.google.crypto.tink.Aead
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.koin.test.verify.verify
import org.vndba.core.info.AppInfo
import org.vndba.core.logging.Analytics
import org.vndba.core.logging.ErrorReporter
import org.vndba.data.vndetails.VnDetailsAccessEntity
import org.vndba.data.vndetails.VnDetailsBlobEntity
import org.vndba.data.vndetails.VnDetailsDao
import org.vndba.data.vnlist.LabelEntity
import org.vndba.data.vnlist.LabelRow
import org.vndba.data.vnlist.UlistEntity
import org.vndba.data.vnlist.UlistLabelEntity
import org.vndba.data.vnlist.VnEntity
import org.vndba.data.vnlist.VnListDao
import org.vndba.data.vnlist.VnListRow
import org.vndba.feature.explore.ExploreViewModel
import org.vndba.feature.search.SearchViewModel
import org.vndba.feature.settings.SettingsViewModel
import org.vndba.feature.vnlist.VnListViewModel
import java.time.Clock

/**
 * QUAL-2: Koin is checked by the manual "resolve everything" test (mandatory) and by `Module.verify()`, and a negative
 * control proves that both can fail. ViewModel tests need a main dispatcher (TEST-3).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AppModuleTest {
    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    /** The database needs an Android `Context`: the tests replace the DAO, so the database is never built. */
    private fun unsupported(): Nothing = throw UnsupportedOperationException("The fake DAO is never queried")

    // The `@Transaction` members have a body and are inherited; only the abstract members are listed.
    private val fakeDao =
        object : VnListDao {
            override suspend fun upsertVns(vns: List<VnEntity>) = unsupported()

            override suspend fun upsertUlist(entries: List<UlistEntity>) = unsupported()

            override suspend fun upsertLabels(labels: List<LabelEntity>) = unsupported()

            override suspend fun insertUlistLabels(links: List<UlistLabelEntity>) = unsupported()

            override suspend fun deleteUlistLabelsOf(vnIds: List<Int>) = unsupported()

            override suspend fun deleteUlistOf(vnIds: List<Int>) = unsupported()

            override suspend fun deleteVnsOf(vnIds: List<Int>) = unsupported()

            override suspend fun deleteLabelsNotIn(ids: List<Int>) = unsupported()

            override suspend fun deleteAllLabels() = unsupported()

            override suspend fun deleteAllUlistLabels() = unsupported()

            override suspend fun deleteAllUlist() = unsupported()

            override suspend fun deleteAllVns() = unsupported()

            override suspend fun entryIds(): List<Int> = unsupported()

            override suspend fun highestLastmod(): Long? = unsupported()

            override suspend fun entryCount(): Int = unsupported()

            override fun observeCards(): Flow<List<VnListRow>> = unsupported()

            override fun observeLabels(): Flow<List<LabelRow>> = unsupported()
        }

    private val fakeDetailsDao =
        object : VnDetailsDao {
            override suspend fun blob(
                vnId: Int,
                section: Int,
            ): VnDetailsBlobEntity? = unsupported()

            override suspend fun upsertBlob(blob: VnDetailsBlobEntity) = unsupported()

            override suspend fun upsertAccess(access: VnDetailsAccessEntity) = unsupported()

            override suspend fun touch(
                vnId: Int,
                now: Long,
            ) = unsupported()

            override suspend fun deleteBlob(
                vnId: Int,
                section: Int,
            ) = unsupported()

            override suspend fun blobCount(vnId: Int): Int = unsupported()

            override suspend fun accessCount(): Int = unsupported()

            override suspend fun oldestAccessed(
                keepVnId: Int,
                limit: Int,
            ): List<Int> = unsupported()

            override suspend fun deleteBlobsOf(vnIds: List<Int>) = unsupported()

            override suspend fun deleteAccessOf(vnIds: List<Int>) = unsupported()

            override suspend fun deleteAccess(vnId: Int) = unsupported()

            override suspend fun deleteAllBlobs() = unsupported()

            override suspend fun deleteAllAccess() = unsupported()
        }

    /** The real [AppInfo] needs an Android `Context` for the debuggable flag, so the tests replace it too. */
    private val testOverrides =
        module {
            single<VnListDao> { fakeDao }
            single<VnDetailsDao> { fakeDetailsDao }
            single<AppInfo> { FakeAppInfo() }
        }

    @Test
    fun everythingThatTheAppModuleDeclaresResolves() {
        val koin =
            koinApplication {
                allowOverride(true)
                modules(appModule)
                modules(testOverrides)
            }.koin

        assertSame(fakeDao, koin.get<VnListDao>())
        assertSame(fakeDetailsDao, koin.get<VnDetailsDao>())
        assertSame(Clock.systemUTC().zone, koin.get<Clock>().zone)
        assertTrue(koin.get<ErrorReporter>() is AppErrorReporter)
        // Its constructor does not touch the Keystore, which does not exist on the JVM.
        assertTrue(koin.get<Aead>() is AndroidKeystoreAead)
        koin.get<AppViewModel>()
        // One ViewModel for each destination of the shell.
        koin.get<VnListViewModel>()
        koin.get<SearchViewModel>()
        koin.get<ExploreViewModel>()
        koin.get<SettingsViewModel>()
        koin.close()
    }

    @Test
    fun everyAnalyticsBackendThatIsBoundReceivesTheReportedErrors() {
        val backend = FakeAnalytics()
        val koin =
            koinApplication {
                allowOverride(true)
                modules(appModule)
                modules(testOverrides)
                modules(module { single<Analytics> { backend } })
            }.koin
        val failure = IllegalStateException("boom")

        runBlocking { koin.get<ErrorReporter>().capture(failure) }

        assertEquals(listOf<Throwable>(failure), backend.captured)
        koin.close()
    }

    @OptIn(KoinExperimentalAPI::class)
    @Test
    fun theAppModuleVerifies() {
        appModule.verify()
    }

    // The negative controls of the includes live in `:data:vnlist` (`VnListKoinControlTest`): the constructor of
    // `VnListRepository` is internal (`L2-I16`), so only that module can name it (errata E9).
}
