package org.vndba.core.common

import java.io.ByteArrayOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/** The UTF-8 bytes of [text], compressed with `GZIPOutputStream` at its default level. */
fun gzipText(text: String): ByteArray {
    val bytes = ByteArrayOutputStream()
    GZIPOutputStream(bytes).use { it.write(text.toByteArray(Charsets.UTF_8)) }
    return bytes.toByteArray()
}

/**
 * The inverse of [gzipText]. Throws an `IOException` when [bytes] is not a complete gzip stream; neither its message
 * nor its cause holds a byte of [bytes].
 */
fun gunzipText(bytes: ByteArray): String =
    GZIPInputStream(bytes.inputStream()).use { String(it.readBytes(), Charsets.UTF_8) }
