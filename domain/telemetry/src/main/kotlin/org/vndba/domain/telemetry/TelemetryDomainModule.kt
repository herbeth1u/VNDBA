package org.vndba.domain.telemetry

import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module
import org.vndba.core.logging.TelemetrySettings
import org.vndba.data.config.configDataModule
import org.vndba.data.preferences.preferencesDataModule
import org.vndba.data.telemetry.telemetryDataModule

/** The Koin module of `:domain:telemetry` (ARCH-MOD-9). `:app` provides what the three data modules need. */
val telemetryDomainModule: Module =
    module {
        includes(preferencesDataModule, configDataModule, telemetryDataModule)
        single<TelemetrySettings> { AppTelemetrySettings(get(), get(), get()) }
        factoryOf(::UpdateTrackingWithConsentUseCase)
    }
