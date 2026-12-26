package org.vndba.core.logging.posthog

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** What the application gives to the backend. [token] is public by design (`TEL-10`). */
class PostHogOptions(
    val token: String,
    val host: String = "https://eu.i.posthog.com",
    /** The longest wait for the queue to be sent when the backend stops. */
    val drainTimeout: Duration = 3.seconds,
)
