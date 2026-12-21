package org.vndba.data.vndetails

import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import org.vndba.data.vndetails.database.VnDetailsDatabaseDataSource
import org.vndba.data.vndetails.remote.VnDetailsRemoteDataSource
import org.vndba.support.vndbclient.vndbClientModule

/**
 * The Koin module of `:data:vndetails` (ARCH-MOD-9). `VnDetailsDao`, `Clock`, `AppDispatchers` and `ErrorReporter` are
 * provided by `:app`, which owns the database. Nothing here makes a request when it is created (`PROD-7`).
 */
val vnDetailsDataModule: Module =
    module {
        includes(vndbClientModule)
        singleOf(::VnDetailsDatabaseDataSource)
        singleOf(::VnDetailsRemoteDataSource)
        singleOf(::VnDetailsRepository)
    }
