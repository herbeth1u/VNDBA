package org.vndba.data.release

import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import org.vndba.data.release.database.ReleaseDatabaseDataSource
import org.vndba.data.release.remote.ReleaseRemoteDataSource
import org.vndba.support.vndbclient.vndbClientModule

/**
 * The Koin module of `:data:release` (ARCH-MOD-9). `ReleaseDao`, `Clock`, `AppDispatchers` and `ErrorReporter` are
 * provided by `:app`, which owns the database. Nothing here makes a request when it is created (`PROD-7`).
 */
val releaseDataModule: Module =
    module {
        includes(vndbClientModule)
        singleOf(::ReleaseDatabaseDataSource)
        singleOf(::ReleaseRemoteDataSource)
        singleOf(::ReleaseRepository)
    }
