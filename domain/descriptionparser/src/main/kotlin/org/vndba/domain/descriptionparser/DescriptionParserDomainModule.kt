package org.vndba.domain.descriptionparser

import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

/** The Koin module of `:domain:descriptionparser` (ARCH-MOD-9). */
val descriptionParserDomainModule: Module =
    module {
        factoryOf(::ParseDescriptionUseCase)
    }
