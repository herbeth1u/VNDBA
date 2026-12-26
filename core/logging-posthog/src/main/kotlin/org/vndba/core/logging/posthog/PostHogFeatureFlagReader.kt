package org.vndba.core.logging.posthog

import com.posthog.PostHog
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.serializer
import org.vndba.core.logging.FeatureFlagReader
import kotlin.math.abs
import kotlin.math.floor
import kotlin.reflect.KType
import kotlin.time.Duration.Companion.seconds

/** The longest wait for the answer. A stop can end the thread that would have called back. */
private val FLAGS_TIMEOUT = 20.seconds

/** 2^53: above it, a `Double` no longer holds every whole number. */
private const val MAX_WHOLE_DOUBLE = 9_007_199_254_740_992.0

/** The flags of the shared PostHog instance, which [PostHogAnalytics] starts and stops. */
internal class PostHogFeatureFlagReader : FeatureFlagReader {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun reload(): Boolean {
        val loaded = CompletableDeferred<Boolean>()
        // When PostHog is stopped, it calls back at once with an error.
        PostHog.reloadFeatureFlags { result -> loaded.complete(!result.errorsLoading) }
        return withTimeoutOrNull(FLAGS_TIMEOUT) { loaded.await() } ?: false
    }

    override fun <T : Any> flag(
        key: String,
        type: KType,
    ): T? {
        val result = PostHog.getFeatureFlagResult(key, sendFeatureFlagEvent = false) ?: return null
        val payload = result.payload
        // Without a payload, a flag is a simple switch. With one, the payload is read even when the flag is off.
        val element =
            when {
                payload != null -> payload.toJsonElement()
                type.classifier == Boolean::class -> JsonPrimitive(result.enabled)
                else -> null
            }
        return element?.let { decode(it, type) }
    }

    /** Null when [element] is not a [type]. The library does not throw only its own type: a list read as a number. */
    @Suppress("TooGenericExceptionCaught", "SwallowedException", "UNCHECKED_CAST")
    private fun <T : Any> decode(
        element: JsonElement,
        type: KType,
    ): T? =
        try {
            json.decodeFromJsonElement(serializer(type), element) as T?
        } catch (notAType: Exception) {
            null
        }

    private fun Any?.toJsonElement(): JsonElement =
        when (this) {
            null -> JsonNull
            is Boolean -> JsonPrimitive(this)
            is Double -> if (isWhole()) JsonPrimitive(toLong()) else JsonPrimitive(this)
            is Number -> JsonPrimitive(this)
            is List<*> -> JsonArray(map { it.toJsonElement() })
            is Map<*, *> -> JsonObject(entries.associate { (key, value) -> key.toString() to value.toJsonElement() })
            else -> JsonPrimitive(toString())
        }

    /** PostHog gives `5.0` for `5`. */
    private fun Double.isWhole(): Boolean = floor(this) == this && abs(this) <= MAX_WHOLE_DOUBLE
}
