package org.vndba.feature.search

import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** The Koin module of `:feature:search` (ARCH-MOD-9). */
val searchFeatureModule =
    module {
        viewModelOf(::SearchViewModel)
    }
