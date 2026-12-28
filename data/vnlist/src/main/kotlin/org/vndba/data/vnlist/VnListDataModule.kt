package org.vndba.data.vnlist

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
import org.vndba.data.preferences.preferencesDataModule
import org.vndba.data.vnlist.datastore.VnListDataStoreDataSource
import org.vndba.data.vnlist.datastore.createVnListDataStore
import org.vndba.data.vnlist.remote.VnListRemoteDataSource
import org.vndba.support.vndbclient.vndbClientModule

/** The qualifier of the scope in which the DataStore of the sort and the filters lives. A test replaces it. */
internal const val VNLIST_STORE_SCOPE: String = "vnlist-store"

/** Alone in its module, so that an instrumented test can start it again without a second DataStore on the file. */
val vnListCriteriaModule: Module =
    module {
        singleOf(::VnListCriteriaRepository)
    }

/**
 * The Koin module of `:data:vnlist` (ARCH-MOD-9). The DAO, `AppDispatchers`, `AppInfo`, `ErrorReporter` and the `Clock`
 * are provided by `:app`. Nothing here makes a request or reads the disk when it is created (`PROD-7`).
 */
val vnListDataModule =
    module {
        includes(vndbClientModule, preferencesDataModule, vnListCriteriaModule)
        single<CoroutineScope>(named(VNLIST_STORE_SCOPE)) {
            val dispatchers = get<AppDispatchers>()
            val handler =
                errorReportingExceptionHandler(get<ErrorReporter>(), CoroutineScope(SupervisorJob() + dispatchers.io))
            CoroutineScope(SupervisorJob() + dispatchers.io + handler)
        }
        // The DataStore is not a definition of its own: only the DataSource may touch the file (ARCH-MOD-12).
        single {
            val errorReporter = get<ErrorReporter>()
            val scope = get<CoroutineScope>(named(VNLIST_STORE_SCOPE))
            VnListDataStoreDataSource(
                createVnListDataStore(
                    directory = get<AppInfo>().dataStoreDirectory,
                    scope = scope,
                    onCorruption = { scope.launch { errorReporter.capture(it) } },
                ),
            )
        }
        singleOf(::VnListDatabaseDataSource)
        singleOf(::VnListRemoteDataSource)
        singleOf(::VnListRepository)
    }
