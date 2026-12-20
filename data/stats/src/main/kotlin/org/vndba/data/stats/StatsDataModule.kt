package org.vndba.data.stats

import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import org.vndba.data.stats.remote.StatsRemoteDataSource
import org.vndba.support.vndbclient.vndbClientModule

/** The Koin module of `:data:stats` (ARCH-MOD-9). Nothing here makes a request when it is created (`PROD-7`). */
val statsDataModule: Module =
    module {
        includes(vndbClientModule)
        singleOf(::StatsRemoteDataSource)
        singleOf(::StatsRepository)
    }
