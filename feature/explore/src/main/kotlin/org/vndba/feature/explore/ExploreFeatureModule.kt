package org.vndba.feature.explore

import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** The Koin module of `:feature:explore` (ARCH-MOD-9). */
val exploreFeatureModule =
    module {
        viewModelOf(::ExploreViewModel)
    }
