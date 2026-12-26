package org.vndba.data.config

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.vndba.core.common.AppDispatchers
import org.vndba.core.info.AppInfo
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.logging.errorReportingExceptionHandler
import org.vndba.data.config.datastore.ConfigDataStoreDataSource
import org.vndba.data.config.datastore.createConfigDataStore
import org.vndba.data.config.remote.ConfigRemoteDataSource

/** The qualifier of the scope in which the DataStore of the remote configuration lives. A test replaces it. */
internal const val CONFIG_STORE_SCOPE: String = "config-store"

/**
 * The Koin module of `:data:config` (ARCH-MOD-9). Nothing here makes a request or reads the disk when it is created
 * (`PROD-7`). `:app` provides `AppInfo`, `AppDispatchers`, `ErrorReporter` and `FeatureFlagReader`.
 */
val configDataModule: Module =
    module {
        single<CoroutineScope>(named(CONFIG_STORE_SCOPE)) {
            val dispatchers = get<AppDispatchers>()
            val handler =
                errorReportingExceptionHandler(get<ErrorReporter>(), CoroutineScope(SupervisorJob() + dispatchers.io))
            CoroutineScope(SupervisorJob() + dispatchers.io + handler)
        }
        // The DataStore is not a definition of its own: only the DataSource may touch the file (ARCH-MOD-12).
        single {
            val errorReporter = get<ErrorReporter>()
            val scope = get<CoroutineScope>(named(CONFIG_STORE_SCOPE))
            ConfigDataStoreDataSource(
                createConfigDataStore(
                    directory = get<AppInfo>().dataStoreDirectory,
                    scope = scope,
                    onCorruption = { scope.launch { errorReporter.capture(it) } },
                ),
            )
        }
        singleOf(::ConfigRemoteDataSource)
        singleOf(::RemoteConfigRepository)
    }
