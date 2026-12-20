package org.vndba.data.session

import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import org.vndba.data.session.remote.SessionRemoteDataSource
import org.vndba.support.vndbclient.vndbClientModule

/** The Koin module of `:data:session` (ARCH-MOD-9). Nothing here makes a request when it is created (`PROD-7`). */
val sessionDataModule: Module =
    module {
        includes(vndbClientModule)
        singleOf(::SessionRemoteDataSource)
        singleOf(::SessionRepository)
    }
