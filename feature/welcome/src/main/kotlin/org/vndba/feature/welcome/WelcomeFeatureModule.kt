package org.vndba.feature.welcome

import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import org.vndba.data.config.configDataModule
import org.vndba.data.preferences.preferencesDataModule

/** The Koin module of `:feature:welcome` (ARCH-MOD-9). */
val welcomeFeatureModule: Module =
    module {
        includes(preferencesDataModule, configDataModule)
        viewModelOf(::WelcomeViewModel)
    }
