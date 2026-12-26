package org.vndba.core.common

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * The JSON of a [value] that another JSON library has read: null, a boolean, a number, a text, a list or a map. Another
 * type becomes its text.
 *
 * Such a library can give `5.0` for `5`, so a `Double` without decimals becomes a whole number when a
 * `Long` can hold it.
 */
fun jsonElementOf(value: Any?): JsonElement =
    when (value) {
        null -> JsonNull
        is Boolean -> JsonPrimitive(value)
        is Double -> if (value.isWhole()) JsonPrimitive(value.toLong()) else JsonPrimitive(value)
        is Number -> JsonPrimitive(value)
        is List<*> -> JsonArray(value.map(::jsonElementOf))
        is Map<*, *> -> JsonObject(value.entries.associate { (key, entry) -> key.toString() to jsonElementOf(entry) })
        else -> JsonPrimitive(value.toString())
    }

private fun Double.isWhole(): Boolean = toLong().toDouble() == this
