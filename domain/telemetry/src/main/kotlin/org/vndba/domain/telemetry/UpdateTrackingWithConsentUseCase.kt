package org.vndba.domain.telemetry

import org.vndba.core.logging.ErrorReporter
import org.vndba.data.config.RemoteConfigRepository

/**
 * Applies the choice of the user on the crash reports: the backends start or stop, then the remote configuration is
 * read when it is allowed. A refusal changes neither the stored configuration nor the anonymous identifier (`LT-I9`).
 */
class UpdateTrackingWithConsentUseCase(
    private val errorReporter: ErrorReporter,
    private val remoteConfigRepository: RemoteConfigRepository,
) {
    suspend operator fun invoke(enabled: Boolean) {
        // It reads the stored consent itself, so the last choice wins whatever the order of the calls is.
        errorReporter.reload()
        if (enabled) remoteConfigRepository.refresh()
    }
}
