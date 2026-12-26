package org.vndba.core.logging.posthog

import com.posthog.PostHogBeforeSend
import com.posthog.PostHogEvent
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.vndba.core.logging.TelemetrySettings
import org.vndba.core.logging.scrub.PhScrub
import org.vndba.core.logging.scrub.PhThrottle
import kotlin.time.Duration.Companion.seconds

private const val EXCEPTION_EVENT = "\$exception"
private const val EXCEPTION_LEVEL = "\$exception_level"
private const val EXCEPTION_LIST = "\$exception_list"
private const val FATAL = "fatal"

/** The longest read of the settings. The crashing thread waits for it. */
private val SETTINGS_TIMEOUT = 1.seconds

/**
 * The last look at an event before it is written in the queue. It drops everything that is not an error (`TEL-I4`),
 * everything without a consent, and the errors above the limits (`TEL-12`), then masks the messages (`TEL-5`).
 *
 * PostHog calls it on the thread that captures: a thread of the IO dispatcher, or the crashing thread.
 */
internal class PhBeforeSend(
    private val settings: TelemetrySettings,
    private val throttle: PhThrottle,
    /** A test replaces it to make the masking fail. */
    private val mask: (list: Any?, maxChars: Int) -> Any? = PhScrub::exceptionList,
) : PostHogBeforeSend {
    private class Limits(
        val consentGranted: Boolean,
        val maxMessageChars: Int,
        val errorSampleRate: Double,
        val maxErrorsPerProcess: Int,
    )

    override fun run(event: PostHogEvent): PostHogEvent? {
        if (event.event != EXCEPTION_EVENT) return null
        val limits = readLimits()?.takeIf { it.consentGranted && isWithinLimits(event, it) }
        limits?.let { maskMessages(event, it.maxMessageChars) }
        return event.takeIf { limits != null }
    }

    private fun isWithinLimits(
        event: PostHogEvent,
        limits: Limits,
    ): Boolean {
        val fatal = event.properties?.get(EXCEPTION_LEVEL) == FATAL
        return throttle.allow(fatal, limits.errorSampleRate, limits.maxErrorsPerProcess)
    }

    private fun maskMessages(
        event: PostHogEvent,
        maxChars: Int,
    ) {
        val properties = event.properties
        maskOrRedact(properties?.get(EXCEPTION_LIST), maxChars)?.let { properties?.put(EXCEPTION_LIST, it) }
    }

    /**
     * Null when the settings cannot be read in time: the consent and the limits are not known, so the event is dropped.
     * The only `runBlocking` of the telemetry: the callback of PostHog cannot suspend.
     */
    @Suppress("TooGenericExceptionCaught", "SwallowedException")
    private fun readLimits(): Limits? =
        try {
            runBlocking {
                withTimeout(SETTINGS_TIMEOUT) {
                    Limits(
                        consentGranted = settings.isConsentGranted(),
                        maxMessageChars = settings.maxMessageChars(),
                        errorSampleRate = settings.errorSampleRate(),
                        maxErrorsPerProcess = settings.maxErrorsPerProcess(),
                    )
                }
            }
        } catch (unknown: Exception) {
            null
        }

    /** An eligible error is always sent, and a message that is not masked never is (ADR 0032). */
    @Suppress("TooGenericExceptionCaught", "SwallowedException")
    private fun maskOrRedact(
        list: Any?,
        maxChars: Int,
    ): Any? =
        try {
            mask(list, maxChars)
        } catch (failure: Exception) {
            PhScrub.redactedList(list)
        }
}
