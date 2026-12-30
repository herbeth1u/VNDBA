package org.vndba.feature.vndetails

import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import org.vndba.core.media.mediaModule
import org.vndba.data.preferences.preferencesDataModule
import org.vndba.data.session.sessionDataModule
import org.vndba.data.vndetails.vnDetailsDataModule
import org.vndba.data.vnlist.vnListDataModule
import org.vndba.domain.descriptionparser.descriptionParserDomainModule
import org.vndba.domain.vndetails.vnDetailsDomainModule

/** The Koin module of the feature (ARCH-MOD-9). The key of the page is a parameter of the ViewModel. */
val vnDetailsFeatureModule =
    module {
        includes(
            vnDetailsDomainModule,
            descriptionParserDomainModule,
            vnDetailsDataModule,
            vnListDataModule,
            sessionDataModule,
            preferencesDataModule,
            mediaModule,
        )
        viewModelOf(::VnDetailsViewModel)
    }
