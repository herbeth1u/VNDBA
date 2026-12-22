package org.vndba.domain.session

import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module
import org.vndba.data.session.sessionDataModule
import org.vndba.data.vndetails.vnDetailsDataModule
import org.vndba.data.vnlist.vnListDataModule

/** The Koin module of `:domain:session` (ARCH-MOD-9). `:app` provides what the three data modules need. */
val sessionDomainModule: Module =
    module {
        includes(sessionDataModule, vnListDataModule, vnDetailsDataModule)
        factoryOf(::LogInUseCase)
        factoryOf(::LogOutUseCase)
    }
