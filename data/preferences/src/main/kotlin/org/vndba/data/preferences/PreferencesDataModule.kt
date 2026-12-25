package org.vndba.data.preferences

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
import org.vndba.data.preferences.datastore.PreferencesDataStoreDataSource
import org.vndba.data.preferences.datastore.createPreferencesDataStore

/** The qualifier of the scope in which the DataStore of the preferences lives. A test replaces it. */
internal const val PREFERENCES_STORE_SCOPE: String = "preferences-store"

/**
 * The Koin module of `:data:preferences` (ARCH-MOD-9). Nothing here reads the disk when it is created (`PROD-7`).
 * `:app` provides `AppInfo`, `AppDispatchers` and `ErrorReporter`.
 */
val preferencesDataModule: Module =
    module {
        single<CoroutineScope>(named(PREFERENCES_STORE_SCOPE)) {
            val dispatchers = get<AppDispatchers>()
            val handler =
                errorReportingExceptionHandler(get<ErrorReporter>(), CoroutineScope(SupervisorJob() + dispatchers.io))
            CoroutineScope(SupervisorJob() + dispatchers.io + handler)
        }
        // The DataStore is not a definition of its own: only the DataSource may touch the file (ARCH-MOD-12).
        single {
            val errorReporter = get<ErrorReporter>()
            val scope = get<CoroutineScope>(named(PREFERENCES_STORE_SCOPE))
            PreferencesDataStoreDataSource(
                store =
                    createPreferencesDataStore(
                        directory = get<AppInfo>().dataStoreDirectory,
                        scope = scope,
                        onCorruption = { scope.launch { errorReporter.capture(it) } },
                    ),
                errorReporter = errorReporter,
            )
        }
        singleOf(::PreferencesRepository)
    }
