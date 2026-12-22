package org.vndba.data.session

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import org.vndba.core.common.AppDispatchers
import org.vndba.core.info.AppInfo
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.logging.errorReportingExceptionHandler
import org.vndba.data.session.datastore.SessionDataStoreDataSource
import org.vndba.data.session.datastore.createSessionDataStore
import org.vndba.data.session.remote.SessionRemoteDataSource
import org.vndba.support.vndbclient.vndbClientModule

/**
 * The Koin module of `:data:session` (ARCH-MOD-9). Nothing here makes a request, reads the disk or uses the Keystore
 * when it is created (`PROD-7`). `:app` provides `Aead`, `AppInfo`, `AppDispatchers` and `ErrorReporter`.
 */
val sessionDataModule: Module =
    module {
        includes(vndbClientModule)
        singleOf(::SessionRemoteDataSource)
        // The DataStore is not a definition of its own: only the DataSource may touch the file (ARCH-MOD-12).
        single {
            val dispatchers = get<AppDispatchers>()
            val errorReporter = get<ErrorReporter>()
            val handler =
                errorReportingExceptionHandler(errorReporter, CoroutineScope(SupervisorJob() + dispatchers.io))
            val scope = CoroutineScope(SupervisorJob() + dispatchers.io + handler)
            SessionDataStoreDataSource(
                createSessionDataStore(
                    directory = get<AppInfo>().dataStoreDirectory,
                    scope = scope,
                    aead = get(),
                    onCorruption = { scope.launch { errorReporter.capture(it) } },
                ),
            )
        }
        singleOf(::SessionRepository)
    }
