package org.vndba.feature.preferences

import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import org.vndba.data.config.configDataModule
import org.vndba.data.preferences.preferencesDataModule

/** The Koin module of `:feature:preferences` (ARCH-MOD-9). */
val preferencesFeatureModule: Module =
    module {
        includes(preferencesDataModule, configDataModule)
        viewModelOf(::PreferencesViewModel)
    }
