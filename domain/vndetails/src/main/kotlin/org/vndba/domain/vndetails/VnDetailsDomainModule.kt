package org.vndba.domain.vndetails

import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module
import org.vndba.data.config.configDataModule
import org.vndba.data.vndetails.vnDetailsDataModule

/** The Koin module of `:domain:vndetails` (ARCH-MOD-9). `:app` provides what the two data modules need. */
val vnDetailsDomainModule: Module =
    module {
        includes(vnDetailsDataModule, configDataModule)
        factoryOf(::RefreshVnDetailsUseCase)
    }
