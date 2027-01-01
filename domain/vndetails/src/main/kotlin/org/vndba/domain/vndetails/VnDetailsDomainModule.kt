package org.vndba.domain.vndetails

import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module
import org.vndba.data.character.characterDataModule
import org.vndba.data.config.configDataModule
import org.vndba.data.release.releaseDataModule
import org.vndba.data.vndetails.vnDetailsDataModule

/** The Koin module of `:domain:vndetails` (ARCH-MOD-9). `:app` provides what the four data modules need. */
val vnDetailsDomainModule: Module =
    module {
        includes(vnDetailsDataModule, characterDataModule, releaseDataModule, configDataModule)
        factoryOf(::RefreshVnDetailsUseCase)
    }
