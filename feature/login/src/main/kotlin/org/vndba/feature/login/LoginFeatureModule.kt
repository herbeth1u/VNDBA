package org.vndba.feature.login

import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import org.vndba.data.config.configDataModule
import org.vndba.domain.session.sessionDomainModule

/** The Koin module of `:feature:login` (ARCH-MOD-9). */
val loginFeatureModule: Module =
    module {
        includes(sessionDomainModule, configDataModule)
        viewModelOf(::LoginViewModel)
    }
