package org.vndba.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.koin.test.verify.verify
import org.vndba.data.vnlist.SampleLabelEntity
import org.vndba.data.vnlist.SampleVnEntity
import org.vndba.data.vnlist.SampleVnLabelEntity
import org.vndba.data.vnlist.VnListDao
import org.vndba.data.vnlist.VnListDataSource
import org.vndba.data.vnlist.VnListRepository
import org.vndba.feature.vnlist.VnListKey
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

    private val testOverrides = module { single<VnListDao> { fakeDao } }

    @Test
    fun everythingThatTheAppModuleDeclaresResolves() {
        val koin =
            koinApplication {
                allowOverride(true)
                modules(appModule)
                modules(testOverrides)
            }.koin

        assertSame(fakeDao, koin.get<VnListDao>())
        koin.get<VnListDataSource>()
        koin.get<VnListRepository>()
        // A ViewModel with a navigation key: Koin gets the key from the parameters (ARCH-STATE-10).
        koin.get<VnListViewModel> { parametersOf(VnListKey("Heading")) }
        koin.close()
    }

    @OptIn(KoinExperimentalAPI::class)
    @Test
    fun theAppModuleVerifies() {
        // The key of a ViewModel is a runtime parameter, not a definition.
        appModule.verify(extraTypes = listOf(VnListKey::class))
    }

    @OptIn(KoinExperimentalAPI::class)
    @Test
    fun negativeControlAModuleWithoutItsIncludesFailsToVerify() {
        // Same ViewModel as the feature module, without `includes(vnListDataModule)`: the repository is not defined.
        val withoutIncludes = module { viewModelOf(::VnListViewModel) }
        val failure = runCatching { withoutIncludes.verify(extraTypes = listOf(VnListKey::class)) }.exceptionOrNull()
        assertTrue("verify() must fail without the includes, got $failure", failure != null)
    }

    @Test
    fun negativeControlAModuleWithoutItsIncludesFailsToResolve() {
        val withoutIncludes = module { viewModelOf(::VnListViewModel) }
        val koin = koinApplication { modules(withoutIncludes) }.koin
        val failure = runCatching { koin.get<VnListViewModel> { parametersOf(VnListKey("Heading")) } }.exceptionOrNull()
        assertTrue("get() must fail without the includes, got $failure", failure != null)
        koin.close()
    }
}
