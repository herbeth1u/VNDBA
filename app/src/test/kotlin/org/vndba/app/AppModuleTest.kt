package org.vndba.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import okhttp3.Interceptor
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.core.qualifier.named
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.koin.test.verify.verify
import org.vndba.core.info.AppInfo
import org.vndba.core.logging.Analytics
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.network.HttpCaller
import org.vndba.core.network.createOkHttpClient
import org.vndba.data.session.SessionRepository
import org.vndba.data.stats.StatsRepository
import org.vndba.data.vncards.VnCardsRepository
import org.vndba.data.vndetails.VnDetailsRepository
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

    /**
     * `Module.verify()` ignores a class whose constructor is internal (every Repository, `L2-I16`), so this test is the
     * one that proves that the Repositories of the five data modules resolve with everything they need.
     */
    @Test
    fun resolvesEveryNewRepository() {
        val koin =
            koinApplication {
                allowOverride(true)
                modules(appModule)
                modules(testOverrides)
            }.koin

        koin.get<SessionRepository>()
        koin.get<StatsRepository>()
        koin.get<VnCardsRepository>()
        koin.get<VnDetailsRepository>()
        koin.get<VnListRepository>()
        koin.close()
    }

    /** `PROD-7`: the client is built and nothing is sent. The named client of the VNDB client is replaced by a counter. */
    @Test
    fun noRequestIsMadeWhenTheModulesAreResolved() {
        var requests = 0
        val counting =
            createOkHttpClient(
                interceptors =
                    listOf(
                        Interceptor { chain ->
                            requests += 1
                            chain.proceed(chain.request())
                        },
                    ),
            )
        val koin =
            koinApplication {
                allowOverride(true)
                modules(appModule)
                modules(testOverrides)
                modules(module { single(named("vndb")) { counting } })
            }.koin

        koin.get<SessionRepository>()
        koin.get<StatsRepository>()
        koin.get<VnCardsRepository>()
        koin.get<VnDetailsRepository>()
        koin.get<VnListRepository>()
        koin.close()

        assertEquals(0, requests)
    }

    /**
     * The extra types are the generic ones that `verify()` finds in a public constructor and cannot see a definition
     * for: `VndbApi` takes an `HttpCaller` and a `Json`, which `createVndbApi` builds. Never a DTO or a Repository.
     */
    @OptIn(KoinExperimentalAPI::class)
    @Test
    fun verifyPassesWithTheExtraTypesOfTheNewModules() {
        appModule.verify(extraTypes = listOf(HttpCaller::class))
    }

    // The negative controls of the includes live in `:data:vnlist` (`VnListKoinControlTest`): the constructor of
    // `VnListRepository` is internal (`L2-I16`), so only that module can name it (errata E9).
}
