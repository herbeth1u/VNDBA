package org.vndba.domain.release

import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module
import org.vndba.data.config.configDataModule
import org.vndba.data.release.releaseDataModule
import org.vndba.data.vndetails.vnDetailsDataModule

/** The Koin module of `:domain:release` (ARCH-MOD-9). `:app` provides what the three data modules need. */
val releaseDomainModule: Module =
    module {
        includes(releaseDataModule, vnDetailsDataModule, configDataModule)
        factoryOf(::ObserveReleasePageUseCase)
        factoryOf(::RefreshReleasePageUseCase)
    }
