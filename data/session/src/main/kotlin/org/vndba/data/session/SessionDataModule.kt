package org.vndba.data.session

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.vndba.core.common.AppDispatchers
import org.vndba.core.info.AppInfo
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.logging.errorReportingExceptionHandler
import org.vndba.data.config.RemoteConfigRepository
import org.vndba.data.config.configDataModule
import org.vndba.data.session.datastore.SessionDataStoreDataSource
import org.vndba.data.session.datastore.createSessionDataStore
import org.vndba.data.session.remote.SessionRemoteDataSource
import org.vndba.data.session.remote.toSettings
import org.vndba.support.vndbclient.VndbClientSettingsProvider
import org.vndba.support.vndbclient.vndbClientModule

/** The qualifier of the scope in which the DataStore of the session lives. A test replaces it. */
internal const val SESSION_STORE_SCOPE: String = "session-store"

/**
 * The Koin module of `:data:session` (ARCH-MOD-9). Nothing here makes a request, reads the disk or uses the Keystore
 * when it is created (`PROD-7`). `:app` provides `Aead`, `AppInfo`, `AppDispatchers`, `ErrorReporter` and
 * `FeatureFlagReader`.
 */
val sessionDataModule: Module =
    module {
        includes(vndbClientModule, configDataModule)
        // The one module that sees both the client and the remote configuration. The file is read at the first request.
        single<VndbClientSettingsProvider> {
            val repository = get<RemoteConfigRepository>()
            VndbClientSettingsProvider {
                repository.config
                    .first()
                    .vndbClient
                    .toSettings()
            }
        }
        singleOf(::SessionRemoteDataSource)
        single<CoroutineScope>(named(SESSION_STORE_SCOPE)) {
            val dispatchers = get<AppDispatchers>()
            val handler =
                errorReportingExceptionHandler(get<ErrorReporter>(), CoroutineScope(SupervisorJob() + dispatchers.io))
            CoroutineScope(SupervisorJob() + dispatchers.io + handler)
        }
        // The DataStore is not a definition of its own: only the DataSource may touch the file (ARCH-MOD-12).
        single {
            val errorReporter = get<ErrorReporter>()
            val scope = get<CoroutineScope>(named(SESSION_STORE_SCOPE))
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
