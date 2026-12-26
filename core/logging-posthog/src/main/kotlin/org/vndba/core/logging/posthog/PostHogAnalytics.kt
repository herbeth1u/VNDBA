package org.vndba.core.logging.posthog

import com.posthog.PersonProfiles
import com.posthog.PostHog
import com.posthog.PostHogConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import org.vndba.core.common.AppDispatchers
import org.vndba.core.info.AppInfo
import org.vndba.core.info.releaseIdentifier
import org.vndba.core.logging.Analytics
import org.vndba.core.logging.TelemetrySettings
import org.vndba.core.logging.scrub.PhThrottle
import java.io.File
import java.util.UUID
import kotlin.time.Duration.Companion.milliseconds

/** Between two looks at the queue, and between two deletions. */
private val POLL_INTERVAL = 25.milliseconds
private const val MAX_DELETE_ATTEMPTS = 40
private const val QUEUE_DIRECTORY = "ph-queue"
private const val EVENT_SUFFIX = ".event"

/**
 * Sends the errors to PostHog, after a consent only. The shared instance of the library is used: each other instance
 * would keep its threads for the life of the process.
 *
 * [settings] and [httpClient] are lazy because Koin would otherwise have a cycle: the stores behind the settings report
 * their errors to the `ErrorReporter`, which needs this class. They are never read in the constructor.
 */
internal class PostHogAnalytics(
    private val options: PostHogOptions,
    private val appInfo: AppInfo,
    private val settings: Lazy<TelemetrySettings>,
    private val httpClient: Lazy<OkHttpClient>,
    private val dispatchers: AppDispatchers,
) : Analytics {
    /** One start or one stop at a time. */
    private val mutex = Mutex()

    /** One for the whole process: a stop and a new start do not give a new allowance (`TEL-12`). */
    private val throttle = PhThrottle()

    /** Volatile: [capture] reads it without the lock, so that a stop never holds an error. */
    @Volatile
    private var running = false

    private val queueDirectory: File get() = File(appInfo.noBackupDirectory, QUEUE_DIRECTORY)

    @Suppress("TooGenericExceptionCaught", "SwallowedException") // The contract of `Analytics`: it never throws.
    override suspend fun capture(throwable: Throwable) {
        try {
            withContext(dispatchers.io) {
                if (running && settings.value.isConsentGranted()) PostHog.captureException(throwable)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            // A failure of the telemetry is not a second failure for the caller.
        }
    }

    /** Reads the stored consent under the lock, so the last of several calls always applies the last choice. */
    override suspend fun reload() {
        withContext(dispatchers.io) {
            mutex.withLock {
                if (settings.value.isConsentGranted()) start() else stop()
            }
        }
    }

    private suspend fun start() {
        if (running) return
        val id = UUID.fromString(settings.value.anonymousId())
        // Nothing suspends from here on, so a cancellation never leaves a start half done.
        PostHog.setup(config(id))
        // Sends the crash that the previous process left on the disk.
        PostHog.flush()
        running = true
    }

    /** Sends what is waiting, for `drainTimeout` at most, then closes PostHog and deletes the rest (`TEL-I2`). */
    private suspend fun stop() {
        val wasRunning = running
        try {
            if (wasRunning) sendQueue()
        } finally {
            withContext(NonCancellable) {
                if (wasRunning) {
                    running = false
                    PostHog.optOut()
                    PostHog.close()
                }
                deleteQueue()
            }
        }
    }

    /**
     * Asks for the sending before each look: PostHog ignores a flush while another one runs, so an event written after
     * that one would wait for its timer of 30 s. The wait comes before the look, because PostHog writes an event on its
     * own thread, a moment after its capture.
     */
    private suspend fun sendQueue() {
        withTimeoutOrNull(options.drainTimeout) {
            do {
                PostHog.flush()
                delay(POLL_INTERVAL)
            } while (hasEvents())
        }
    }

    /** PostHog can write or hold a file while the folder is deleted, so one deletion is not enough. */
    private suspend fun deleteQueue() {
        var attempts = 0
        while (queueDirectory.exists() && attempts < MAX_DELETE_ATTEMPTS) {
            if (attempts > 0) delay(POLL_INTERVAL)
            queueDirectory.deleteRecursively()
            attempts++
        }
        check(!hasEvents()) { "The telemetry queue was not deleted" }
    }

    private fun hasEvents(): Boolean = queueDirectory.walkTopDown().any { it.name.endsWith(EVENT_SUFFIX) }

    private fun config(id: UUID): PostHogConfig =
        PostHogConfig(options.token, options.host).apply {
            httpClient = this@PostHogAnalytics.httpClient.value
            storagePrefix = queueDirectory.absolutePath
            context = PhContext(appInfo)
            getAnonymousId = { id }
            releaseIdentifier = appInfo.releaseIdentifier
            // A debug build installs no crash handler (LT-I7).
            errorTrackingConfig.autoCapture = !appInfo.isDebug
            errorTrackingConfig.inAppIncludes += appInfo.packageName.substringBeforeLast('.')
            // The app stores the consent. With true, a new consent in the same process would capture nothing.
            persistOptOut = false
            setDefaultPersonProperties = false
            preloadFeatureFlags = false
            sendFeatureFlagEvent = false
            surveys = false
            disableGeoIp = true
            personProfiles = PersonProfiles.IDENTIFIED_ONLY
            addBeforeSend(PhBeforeSend(settings.value, throttle))
        }
}
