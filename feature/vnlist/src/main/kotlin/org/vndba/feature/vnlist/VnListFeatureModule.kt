package org.vndba.feature.vnlist

import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import org.vndba.data.config.configDataModule
import org.vndba.data.preferences.preferencesDataModule
import org.vndba.data.session.sessionDataModule
import org.vndba.data.vnlist.vnListDataModule
import org.vndba.domain.vnlist.vnListDomainModule

/** The Koin module of `:feature:vnlist` (ARCH-MOD-9). */
val vnListFeatureModule =
    module {
        includes(sessionDataModule, vnListDataModule, preferencesDataModule, configDataModule, vnListDomainModule)
        viewModelOf(::VnListViewModel)
    }
