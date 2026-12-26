package org.vndba.core.logging.posthog

import com.posthog.PostHogEvent
import kotlinx.coroutines.awaitCancellation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.vndba.core.logging.scrub.PhThrottle

class PhBeforeSendTest {
    private val settings = FakeTelemetrySettings().apply { consentGranted = true }
    private val beforeSend = PhBeforeSend(settings, PhThrottle())

    private val frames = mapOf("frames" to listOf(mapOf("function" to "load")))

    private fun event(
        name: String = "\$exception",
        level: String = "error",
        messages: List<String> = listOf("failed"),
    ) = PostHogEvent(
        event = name,
        distinctId = ANONYMOUS_ID,
        properties =
            mutableMapOf(
                "\$exception_level" to level,
                "\$exception_list" to
                    messages.map { mapOf("type" to "IOException", "value" to it, "stacktrace" to frames) },
            ),
    )

    private fun PostHogEvent?.entries(): List<Map<*, *>> = (this?.properties?.get("\$exception_list") as List<*>).map { it as Map<*, *> }

    private val threeEmails = List(3) { "mail user$it@example.org now" }

    @Test
    fun onlyTheExceptionsPass() {
        assertNotNull(beforeSend.run(event("\$exception")))
        listOf("\$pageview", "\$feature_flag_called", "\$identify", "").forEach { name ->
            assertNull(name, beforeSend.run(event(name)))
        }
    }

    @Test
    fun aRefusalDropsTheEvent() {
        settings.consentGranted = false

        assertNull(beforeSend.run(event(level = "error")))
        assertNull(beforeSend.run(event(level = "fatal")))
    }

    @Test
    fun theWholeChainOfCausesIsMasked() {
        val sent = beforeSend.run(event(messages = threeEmails))

        assertEquals(List(3) { "mail <email> now" }, sent.entries().map { it["value"] })
        assertFalse(sent.toString(), "@" in sent.toString())
    }

    @Test
    fun aFailureOfTheSettingsDropsTheEvent() {
        settings.beforeEachRead = { error("unreadable") }
        assertNull(beforeSend.run(event(level = "fatal")))

        settings.beforeEachRead = { awaitCancellation() }
        assertNull(beforeSend.run(event(level = "fatal")))
    }

    @Test
    fun aFailureOfTheMaskingStillSendsTheEvent() {
        val failing = PhBeforeSend(settings, PhThrottle()) { _, _ -> error("mask") }

        val sent = failing.run(event(messages = threeEmails))

        assertEquals(List(3) { "<redacted>" }, sent.entries().map { it["value"] })
        assertEquals(List(3) { "IOException" }, sent.entries().map { it["type"] })
        assertEquals(List(3) { frames }, sent.entries().map { it["stacktrace"] })
    }

    @Test
    fun aFatalErrorIsNotLimited() {
        settings.errorsPerProcess = 0
        settings.sampleRate = 0.0

        assertNotNull(beforeSend.run(event(level = "fatal")))
        assertNull(beforeSend.run(event(level = "error")))
    }
}
