package org.vndba.data.vncards

import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import org.vndba.data.vncards.remote.VnCardsRemoteDataSource
import org.vndba.support.vndbclient.vndbClientModule

/** The Koin module of `:data:vncards` (ARCH-MOD-9). Nothing here makes a request when it is created (`PROD-7`). */
val vnCardsDataModule: Module =
    module {
        includes(vndbClientModule)
        singleOf(::VnCardsRemoteDataSource)
        singleOf(::VnCardsRepository)
    }
