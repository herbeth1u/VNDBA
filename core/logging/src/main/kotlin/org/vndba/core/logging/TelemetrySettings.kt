package org.vndba.core.logging

/** The parameters of a telemetry backend, read again at every use (`TEL-17`). No function throws an `IOException`. */
interface TelemetrySettings {
    suspend fun isConsentGranted(): Boolean

    /** From 0.0 to 1.0. */
    suspend fun errorSampleRate(): Double

    /** From 50 to 1000. */
    suspend fun maxMessageChars(): Int

    /** At least 0. */
    suspend fun maxErrorsPerProcess(): Int

    /** A random UUID, the same at every call. */
    suspend fun anonymousId(): String
}
