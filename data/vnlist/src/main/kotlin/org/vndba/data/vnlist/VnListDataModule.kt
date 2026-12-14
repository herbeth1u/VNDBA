package org.vndba.data.vnlist

import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/** The Koin module of `:data:vnlist` (ARCH-MOD-9). The DAO is provided by `:app`, which owns the database. */
val vnListDataModule =
    module {
        singleOf(::VnListDataSource)
        singleOf(::VnListRepository)
    }
