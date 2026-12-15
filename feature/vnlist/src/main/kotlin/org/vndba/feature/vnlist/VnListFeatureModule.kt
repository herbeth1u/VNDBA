package org.vndba.feature.vnlist

import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** The Koin module of `:feature:vnlist` (ARCH-MOD-9). It needs no other module until lot L7 brings the data. */
val vnListFeatureModule =
    module {
        viewModelOf(::VnListViewModel)
    }
