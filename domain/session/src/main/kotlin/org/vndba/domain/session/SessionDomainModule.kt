package org.vndba.domain.session

import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module
import org.vndba.data.character.characterDataModule
import org.vndba.data.release.releaseDataModule
import org.vndba.data.session.sessionDataModule
import org.vndba.data.vndetails.vnDetailsDataModule
import org.vndba.data.vnlist.vnListDataModule

/** The Koin module of `:domain:session` (ARCH-MOD-9). `:app` provides what the five data modules need. */
val sessionDomainModule: Module =
    module {
        includes(sessionDataModule, vnListDataModule, vnDetailsDataModule, characterDataModule, releaseDataModule)
        factoryOf(::LogInUseCase)
        factoryOf(::LogOutUseCase)
    }
