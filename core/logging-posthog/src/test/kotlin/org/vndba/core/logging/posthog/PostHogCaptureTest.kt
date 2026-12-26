package org.vndba.core.logging.posthog

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.vndba.core.info.releaseIdentifier
import org.vndba.core.network.NetworkException
import org.vndba.core.testing.FakeAppInfo
import java.util.Locale

/** Gate G4: the upload of PostHog works through the `OkHttpClient` of the app. */
internal class PostHogCaptureTest {
    @get:Rule val postHog = PostHogTestRule()

    @Test
    fun anErrorArrivesMasked() =
        runBlocking {
            val cause = NetworkException.Unknown("POST /vn", status = 418, body = """{"id":"u1"}""")
            val error = IllegalStateException("mail bob@example.org", cause)
            error.addSuppressed(
                IllegalArgumentException(
                    "GET https://api.vndb.org/kana/vn?q=x Authorization: Token tttt-sssss-rrrrr-qqqq-ppppp-ooooo-nnnn",
                ),
            )
            postHog.accept()

            postHog.captureAndStore(error)
            postHog.refuse()

            val request = postHog.server.requests.single { it.path == EVENTS_PATH }
            assertEquals("POST", request.method)
            assertEquals("Bearer phc_test", request.authorization)
            assertNull(request.encoding)

            val event = postHog.server.receivedEvents().single()
            assertEquals("\$exception", event.name)
            assertEquals(ANONYMOUS_ID, event.getValue("distinct_id").jsonPrimitive.content)
            assertEquals(
                listOf(
                    "mail <email>",
                    "Unexpected status 418 for POST /vn: <json>",
                    "GET https://api.vndb.org/kana/vn?<query> Authorization: <redacted>",
                ),
                event.messages,
            )

            val appInfo = FakeAppInfo()
            val expected =
                mapOf(
                    "\$app_version" to appInfo.versionName,
                    "\$os_version" to appInfo.osVersion,
                    "\$device_model" to appInfo.deviceModel,
                    "\$locale" to Locale.getDefault().toLanguageTag(),
                )
            assertEquals(expected, expected.mapValues { (key, _) -> event.properties[key]?.jsonPrimitive?.content })

            // Each frame names the release, whose text holds the only `@` that is allowed.
            assertTrue(appInfo.releaseIdentifier in request.body)
            val body = request.body.replace(appInfo.releaseIdentifier, "")
            listOf("Token ", "@", "?q=", "u1").forEach { assertFalse("'$it' is in $body", it in body) }
        }

    @Test
    fun onlyExceptionsAreSent() =
        runBlocking {
            postHog.accept()
            assertTrue(postHog.flagReader.reload())
            postHog.captureAndStore(IllegalStateException("one"))
            postHog.refuse()

            assertEquals(listOf("\$exception"), postHog.server.receivedEvents().map { it.name })
            // No other address is called: a session, a screen or a survey would have its own.
            assertEquals(
                setOf(CONFIG_PATH, FLAGS_PATH, EVENTS_PATH),
                postHog.server.requests
                    .map { it.path }
                    .toSet(),
            )
        }

    @Test
    fun aFailureOfTheSettingsIsSwallowed() =
        runBlocking {
            postHog.accept()
            postHog.settings.beforeEachRead = { error("unreadable") }

            postHog.analytics.capture(IllegalStateException("lost"))

            postHog.settings.beforeEachRead = {}
            postHog.refuse()
            assertEquals(0, postHog.server.receivedEvents().size)
        }
}
