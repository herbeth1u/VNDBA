package org.vndba.domain.telemetry

import kotlinx.coroutines.flow.first
import org.vndba.core.logging.TelemetrySettings
import org.vndba.data.config.RemoteConfigRepository
import org.vndba.data.config.model.RemoteConfig
import org.vndba.data.preferences.PreferencesRepository
import org.vndba.data.preferences.model.Consent
import org.vndba.data.telemetry.TelemetryIdRepository

/** Gives the stored values to the telemetry backends. It keeps nothing: every call reads the store again (`TEL-17`). */
class AppTelemetrySettings(
    private val preferencesRepository: PreferencesRepository,
    private val remoteConfigRepository: RemoteConfigRepository,
    private val telemetryIdRepository: TelemetryIdRepository,
) : TelemetrySettings {
    override suspend fun isConsentGranted(): Boolean =
        preferencesRepository.preferences.first().crashReports == Consent.Granted

    override suspend fun errorSampleRate(): Double = config().errorSampleRate

    override suspend fun maxMessageChars(): Int = config().maxMessageChars

    override suspend fun maxErrorsPerProcess(): Int = config().maxErrorsPerProcess

    override suspend fun anonymousId(): String = telemetryIdRepository.anonymousId()

    private suspend fun config(): RemoteConfig = remoteConfigRepository.config.first()
}
