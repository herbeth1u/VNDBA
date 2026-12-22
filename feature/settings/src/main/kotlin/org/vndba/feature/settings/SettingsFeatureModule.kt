package org.vndba.feature.settings

import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import org.vndba.data.session.sessionDataModule

/** The Koin module of `:feature:settings` (ARCH-MOD-9). */
val settingsFeatureModule =
    module {
        includes(sessionDataModule)
        viewModelOf(::SettingsViewModel)
    }
