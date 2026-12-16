package org.vndba.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.koin.test.verify.verify
import org.vndba.core.info.AppInfo
import org.vndba.core.logging.Analytics
import org.vndba.core.logging.ErrorReporter
import org.vndba.data.vnlist.SampleLabelEntity
import org.vndba.data.vnlist.SampleVnEntity
import org.vndba.data.vnlist.SampleVnLabelEntity
import org.vndba.data.vnlist.VnListDao
import org.vndba.data.vnlist.VnListRepository
import org.vndba.feature.explore.ExploreViewModel
import org.vndba.feature.search.SearchViewModel
import org.vndba.feature.settings.SettingsViewModel
import org.vndba.feature.vnlist.VnListViewModel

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
    private val fakeDao =
        object : VnListDao {
            override fun observeVns(): Flow<List<SampleVnEntity>> = MutableStateFlow(emptyList())

            override suspend fun insertVns(vns: List<SampleVnEntity>) = Unit

            override suspend fun insertLabels(labels: List<SampleLabelEntity>) = Unit

            override suspend fun insertLinks(links: List<SampleVnLabelEntity>) = Unit

            override suspend fun vnsWithLabel(labelId: Int): List<SampleVnEntity> = emptyList()
        }

    /** The real [AppInfo] needs an Android `Context` for the debuggable flag, so the tests replace it too. */
    private val testOverrides =
        module {
            single<VnListDao> { fakeDao }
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
        assertTrue(koin.get<ErrorReporter>() is AppErrorReporter)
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

    @OptIn(KoinExperimentalAPI::class)
    @Test
    fun negativeControlAModuleWithoutItsIncludesFailsToVerify() {
        // The repository needs its DataSource, which only the data module defines: here nothing includes it.
        val withoutIncludes = module { singleOf(::VnListRepository) }
        val failure = runCatching { withoutIncludes.verify() }.exceptionOrNull()
        assertTrue("verify() must fail without the includes, got $failure", failure != null)
    }

    @Test
    fun negativeControlAModuleWithoutItsIncludesFailsToResolve() {
        val withoutIncludes = module { singleOf(::VnListRepository) }
        val koin = koinApplication { modules(withoutIncludes) }.koin
        val failure = runCatching { koin.get<VnListRepository>() }.exceptionOrNull()
        assertTrue("get() must fail without the includes, got $failure", failure != null)
        koin.close()
    }
}
