package org.vndba.core.logging

import kotlin.reflect.KType
import kotlin.reflect.typeOf

/** The flags of the server, already converted to the type that the caller wants. */
interface FeatureFlagReader {
    /**
     * Asks the server for every flag, in one request. False when no usable answer came, or when the backend is stopped.
     * Never throws, except a cancellation.
     */
    suspend fun reload(): Boolean

    /** What the extension [flag] calls. */
    fun <T : Any> flag(
        key: String,
        type: KType,
    ): T?
}

/**
 * The value of the flag [key] in the last answer, as a [T]: `Boolean`, `Int`, `Double`, `String`, a `List` of them, or
 * a `@Serializable` class for a JSON object. Null when the flag is absent or when its value is not a [T]. Never throws.
 */
inline fun <reified T : Any> FeatureFlagReader.flag(key: String): T? = flag(key, typeOf<T>())
