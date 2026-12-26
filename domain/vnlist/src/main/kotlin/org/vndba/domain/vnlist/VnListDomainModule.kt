package org.vndba.domain.vnlist

import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module
import org.vndba.data.config.configDataModule
import org.vndba.data.session.sessionDataModule
import org.vndba.data.vnlist.vnListDataModule

/** The Koin module of `:domain:vnlist` (ARCH-MOD-9). `:app` provides what the three data modules need. */
val vnListDomainModule: Module =
    module {
        includes(sessionDataModule, vnListDataModule, configDataModule)
        factoryOf(::SyncVnListUseCase)
    }
