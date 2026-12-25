package org.vndba.data.preferences

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.koin.core.Koin
import org.koin.core.qualifier.named
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.vndba.core.common.AppDispatchers
import org.vndba.core.info.AppInfo
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.testing.FakeAppInfo
import org.vndba.core.testing.RecordingErrorReporter
import org.vndba.core.testing.TestAppDispatchers
import java.io.File

/**
 * One life of the app on the file of [directory]. At the end the application and the store are closed (`TEST-10`):
 * DataStore allows a second store on a file only after that.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal suspend fun <T> TestScope.preferencesLife(
    directory: File,
    reporter: ErrorReporter = RecordingErrorReporter(),
    block: suspend (Koin) -> T,
): T {
    val dispatchers = TestAppDispatchers(UnconfinedTestDispatcher(testScheduler))
    val storeScope = CoroutineScope(dispatchers.io + SupervisorJob())
    val application =
        koinApplication {
            modules(preferencesDataModule)
            modules(
                module {
                    single<AppInfo> { FakeAppInfo(dataStoreDirectory = directory) }
                    single<AppDispatchers> { dispatchers }
                    single<ErrorReporter> { reporter }
                    single<CoroutineScope>(named(PREFERENCES_STORE_SCOPE)) { storeScope }
                },
            )
        }
    return try {
        block(application.koin)
    } finally {
        application.close()
        storeScope.coroutineContext.job.cancelAndJoin()
    }
}
