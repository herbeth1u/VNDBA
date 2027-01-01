package org.vndba.app

import android.content.Context
import androidx.datastore.core.DataStore
import com.google.crypto.tink.Aead
import io.mockk.mockk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.koin.test.verify.verify
import org.vndba.core.info.AppInfo
import org.vndba.core.logging.Analytics
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.logging.FeatureFlagReader
import org.vndba.core.logging.TelemetrySettings
import org.vndba.core.media.DownloadImageUseCase
import org.vndba.core.media.ShareImageUseCase
import org.vndba.core.testing.FakeAppInfo
import org.vndba.core.testing.MainDispatcherRule
import org.vndba.data.character.CharacterBlobEntity
import org.vndba.data.character.CharacterDao
import org.vndba.data.preferences.PreferencesRepository
import org.vndba.data.release.ReleaseBlobEntity
import org.vndba.data.release.ReleaseDao
import org.vndba.data.session.SessionRepository
import org.vndba.data.vndetails.VnDetailsBlobEntity
import org.vndba.data.vndetails.VnDetailsDao
import org.vndba.data.vnlist.LabelEntity
import org.vndba.data.vnlist.LabelRow
import org.vndba.data.vnlist.ListSyncEntity
import org.vndba.data.vnlist.UlistEntity
import org.vndba.data.vnlist.UlistLabelEntity
import org.vndba.data.vnlist.VnEntity
import org.vndba.data.vnlist.VnListCriteriaRepository
import org.vndba.data.vnlist.VnListDao
import org.vndba.data.vnlist.VnListEntryRow
import org.vndba.data.vnlist.VnListLinkedEntryRow
import org.vndba.data.vnlist.VnListRow
import org.vndba.domain.session.LogInUseCase
import org.vndba.domain.session.LogOutUseCase
import org.vndba.domain.telemetry.UpdateTrackingWithConsentUseCase
import org.vndba.domain.vnlist.SyncVnListUseCase
import org.vndba.feature.explore.ExploreViewModel
import org.vndba.feature.login.LoginViewModel
import org.vndba.feature.preferences.PreferencesViewModel
import org.vndba.feature.search.SearchViewModel
import org.vndba.feature.settings.SettingsViewModel
import org.vndba.feature.vndetails.VnDetailsKey
import org.vndba.feature.vndetails.VnDetailsViewModel
import org.vndba.feature.vnlist.VnListViewModel
import org.vndba.feature.welcome.WelcomeViewModel
import org.vndba.support.vndbmodel.VnId
import java.nio.file.Files
import java.time.Clock
import kotlin.reflect.KClass

/**
 * QUAL-2: Koin is checked by the manual "resolve everything" test (mandatory) and by `Module.verify()`, and a negative
 * control proves that both can fail. ViewModel tests need a main dispatcher (TEST-3).
 */
class AppModuleTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    /** The database needs an Android `Context`: the tests replace the DAO, so the database is never built. */
    private fun unsupported(): Nothing = throw UnsupportedOperationException("The fake DAO is never queried")

    // The `@Transaction` members have a body and are inherited; only the abstract members are listed. `VnListViewModel`
    // asks for its flows when it is created, before anything collects them: those are empty.
    private val fakeDao =
        object : VnListDao {
            override suspend fun upsertVns(vns: List<VnEntity>) = unsupported()

            override suspend fun upsertUlist(entries: List<UlistEntity>) = unsupported()

            override suspend fun upsertLabels(labels: List<LabelEntity>) = unsupported()

            override suspend fun upsertSyncRecord(record: ListSyncEntity) = unsupported()

            override suspend fun insertUlistLabels(links: List<UlistLabelEntity>) = unsupported()

            override suspend fun deleteUlistLabelsOf(vnIds: List<Int>) = unsupported()

            override suspend fun deleteUlistOf(vnIds: List<Int>) = unsupported()

            override suspend fun deleteVnsOf(vnIds: List<Int>) = unsupported()

            override suspend fun deleteLabelsNotIn(ids: List<Int>) = unsupported()

            override suspend fun deleteAllLabels() = unsupported()

            override suspend fun deleteAllUlistLabels() = unsupported()

            override suspend fun deleteAllUlist() = unsupported()

            override suspend fun deleteAllVns() = unsupported()

            override suspend fun deleteSyncRecord() = unsupported()

            override suspend fun syncRecord(): ListSyncEntity? = unsupported()

            override fun observeSyncRecord(): Flow<ListSyncEntity?> = emptyFlow()

            override suspend fun entryIds(): List<Int> = unsupported()

            override suspend fun entryCount(): Int = unsupported()

            override fun observeEntryCount(): Flow<Int> = emptyFlow()

            override suspend fun entryIdsBetween(
                afterId: Int,
                throughId: Int,
            ): List<Int> = unsupported()

            override fun observeCards(): Flow<List<VnListRow>> = emptyFlow()

            override fun observeEntries(vnIds: List<Int>): Flow<List<VnListLinkedEntryRow>> = emptyFlow()

            override fun observeEntry(vnId: Int): Flow<VnListEntryRow?> = emptyFlow()

            override fun observeLabels(): Flow<List<LabelRow>> = emptyFlow()
        }

    private val fakeDetailsDao =
        object : VnDetailsDao {
            override suspend fun blob(
                kind: Int,
                ownerId: Int,
            ): VnDetailsBlobEntity? = unsupported()

            override fun observeBlob(
                kind: Int,
                ownerId: Int,
            ): Flow<VnDetailsBlobEntity?> = emptyFlow()

            override suspend fun upsert(blob: VnDetailsBlobEntity) = unsupported()

            override suspend fun touch(
                kind: Int,
                ownerId: Int,
                now: Long,
            ) = unsupported()

            override suspend fun delete(
                kind: Int,
                ownerId: Int,
            ) = unsupported()

            override suspend fun trim(
                kind: Int,
                keptOwnerId: Int,
                ceiling: Int,
            ) = unsupported()

            override suspend fun deleteAll() = unsupported()
        }

    private val fakeCharacterDao =
        object : CharacterDao {
            override suspend fun blob(
                kind: Int,
                ownerId: Int,
            ): CharacterBlobEntity? = unsupported()

            override fun observeBlob(
                kind: Int,
                ownerId: Int,
            ): Flow<CharacterBlobEntity?> = emptyFlow()

            override suspend fun upsert(blob: CharacterBlobEntity) = unsupported()

            override suspend fun touch(
                kind: Int,
                ownerId: Int,
                now: Long,
            ) = unsupported()

            override suspend fun delete(
                kind: Int,
                ownerId: Int,
            ) = unsupported()

            override suspend fun trim(
                kind: Int,
                keptOwnerId: Int,
                ceiling: Int,
            ) = unsupported()

            override suspend fun deleteAll() = unsupported()
        }

    private val fakeReleaseDao =
        object : ReleaseDao {
            override suspend fun blob(
                kind: Int,
                ownerId: Int,
            ): ReleaseBlobEntity? = unsupported()

            override fun observeBlob(
                kind: Int,
                ownerId: Int,
            ): Flow<ReleaseBlobEntity?> = emptyFlow()

            override suspend fun upsert(blob: ReleaseBlobEntity) = unsupported()

            override suspend fun touch(
                kind: Int,
                ownerId: Int,
                now: Long,
            ) = unsupported()

            override suspend fun delete(
                kind: Int,
                ownerId: Int,
            ) = unsupported()

            override suspend fun trim(
                kind: Int,
                keptOwnerId: Int,
                ceiling: Int,
            ) = unsupported()

            override suspend fun deleteAll() = unsupported()
        }

    /**
     * The real [AppInfo] and [SystemNightMode] need an Android `Context`, so the tests replace them too. The two use cases
     * of the images only keep theirs: any call on this one fails.
     */
    private val testOverrides =
        module {
            single<Context> { mockk() }
            single<VnListDao> { fakeDao }
            single<VnDetailsDao> { fakeDetailsDao }
            single<CharacterDao> { fakeCharacterDao }
            single<ReleaseDao> { fakeReleaseDao }
            single<AppInfo> { FakeAppInfo() }
            single<SystemNightMode> { SystemNightMode { } }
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
        assertSame(fakeCharacterDao, koin.get<CharacterDao>())
        assertSame(fakeReleaseDao, koin.get<ReleaseDao>())
        assertSame(Clock.systemUTC().zone, koin.get<Clock>().zone)
        assertTrue(koin.get<ErrorReporter>() is AppErrorReporter)
        // Its constructor does not touch the Keystore, which does not exist on the JVM.
        assertTrue(koin.get<Aead>() is AndroidKeystoreAead)
        koin.get<SyncVnListUseCase>()
        koin.get<VnListCriteriaRepository>()
        koin.get<AppViewModel>()
        // One ViewModel for each destination of the shell.
        koin.get<VnListViewModel>()
        koin.get<VnDetailsViewModel> { parametersOf(VnDetailsKey(VnId(17))) }
        koin.get<SearchViewModel>()
        koin.get<ExploreViewModel>()
        koin.get<SettingsViewModel>()
        koin.get<LoginViewModel>()
        koin.get<PreferencesViewModel>()
        koin.get<WelcomeViewModel>()
        // The telemetry.
        koin.get<UpdateTrackingWithConsentUseCase>()
        koin.get<TelemetrySettings>()
        koin.get<FeatureFlagReader>()
        assertEquals("one backend", 1, koin.getAll<Analytics>().size)
        // The other `:data` modules that use `VndbApi` rely on `:data:session` for it.
        assertNotNull(koin.get<Any>(vndbClientClass("VndbClientSettingsProvider")))
        koin.close()
    }

    /**
     * PROD-7: the startup creates this graph, so it does no disk access and no Keystore access. `VnDetailsViewModel` is not
     * part of it: a page is created by a tap on a card, and it reads the configuration as soon as it is created.
     */
    @Test
    fun theSessionGraphResolvesWithoutTouchingTheDisk() {
        val parent = Files.createTempDirectory("vndba-app-module").toFile()
        val directory = parent.resolve("datastore")
        val noBackupDirectory = parent.resolve("no-backup")
        val koin =
            koinApplication {
                allowOverride(true)
                modules(appModule)
                modules(testOverrides)
                modules(module { single<AppInfo> { FakeAppInfo(dataStoreDirectory = directory, noBackupDirectory = noBackupDirectory) } })
            }.koin
        try {
            koin.get<SessionRepository>()
            koin.get<LogInUseCase>()
            koin.get<LogOutUseCase>()
            koin.get<LoginViewModel>()
            koin.get<SettingsViewModel>()
            koin.get<VnListViewModel>()
            koin.get<DownloadImageUseCase>()
            koin.get<ShareImageUseCase>()
            koin.get<PreferencesRepository>()
            koin.get<VnListCriteriaRepository>()
            koin.get<PreferencesViewModel>()
            koin.get<WelcomeViewModel>()
            koin.get<AppViewModel>()

            // The real cipher: a Keystore call would throw, because the JVM has no Android Keystore.
            assertTrue(koin.get<Aead>() is AndroidKeystoreAead)
            assertFalse(directory.exists())
            assertFalse(noBackupDirectory.exists())
        } finally {
            koin.close()
            parent.deleteRecursively()
        }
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
        // `verify()` reads the constructors, not the definitions. Some definitions build an argument themselves, and that
        // argument is deliberately not a Koin type (errata E11 of lot L4): the five DataStores (session, preferences,
        // telemetry, configuration, selection of the list), which no other class may open, the connector of the VNDB
        // client, and the two lazy parameters of the PostHog backend. `everythingThatTheAppModuleDeclaresResolves` runs
        // them all.
        // The key of the details is a parameter of its ViewModel, and `androidContext()` gives the `Context`.
        appModule.verify(
            extraTypes =
                listOf(
                    DataStore::class,
                    vndbClientClass("VndbConnector"),
                    Lazy::class,
                    VnDetailsKey::class,
                    Context::class,
                ),
        )
    }

    /** `:app` cannot import `:support:vndbclient` (ARCH-DEP-10), which is on its runtime classpath. */
    private fun vndbClientClass(name: String): KClass<*> = Class.forName("org.vndba.support.vndbclient.$name").kotlin

    // The negative controls of the includes live in `:data:vnlist` (`VnListKoinControlTest`): the constructor of
    // `VnListRepository` is internal (`L2-I16`), so only that module can name it (errata E9).
}
