package org.vndba.feature.vnlist

import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import org.vndba.data.session.sessionDataModule

/** The Koin module of `:feature:vnlist` (ARCH-MOD-9). */
val vnListFeatureModule =
    module {
        includes(sessionDataModule)
        viewModelOf(::VnListViewModel)
    }
