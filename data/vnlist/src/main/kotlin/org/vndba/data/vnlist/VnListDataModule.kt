package org.vndba.data.vnlist

import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import org.vndba.data.vnlist.remote.VnListRemoteDataSource
import org.vndba.support.vndbclient.vndbClientModule

/**
 * The Koin module of `:data:vnlist` (ARCH-MOD-9). The DAO, `AppDispatchers` and the `Clock` are provided by `:app`,
 * which owns the database. Nothing here makes a request when it is created (`PROD-7`).
 */
val vnListDataModule =
    module {
        includes(vndbClientModule)
        singleOf(::VnListDatabaseDataSource)
        singleOf(::VnListRemoteDataSource)
        singleOf(::VnListRepository)
    }
