package org.vndba.core.media

import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

/** The Koin module of `:core:media` (ARCH-MOD-9). `:app` provides the `Context` and `AppDispatchers`. */
val mediaModule: Module =
    module {
        factoryOf(::DownloadImageUseCase)
        factoryOf(::ShareImageUseCase)
    }
