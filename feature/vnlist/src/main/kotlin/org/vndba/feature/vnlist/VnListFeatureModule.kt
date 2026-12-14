package org.vndba.feature.vnlist

import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import org.vndba.data.vnlist.vnListDataModule

/** The Koin module of `:feature:vnlist`. It includes what it needs (ARCH-MOD-9). */
val vnListFeatureModule =
    module {
        includes(vnListDataModule)
        viewModelOf(::VnListViewModel)
    }
