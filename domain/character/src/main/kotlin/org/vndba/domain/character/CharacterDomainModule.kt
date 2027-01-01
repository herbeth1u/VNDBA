package org.vndba.domain.character

import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module
import org.vndba.data.character.characterDataModule
import org.vndba.data.config.configDataModule
import org.vndba.data.vndetails.vnDetailsDataModule

/** The Koin module of `:domain:character` (ARCH-MOD-9). `:app` provides what the three data modules need. */
val characterDomainModule: Module =
    module {
        includes(characterDataModule, vnDetailsDataModule, configDataModule)
        factoryOf(::ObserveCharacterPageUseCase)
        factoryOf(::RefreshCharacterPageUseCase)
    }
