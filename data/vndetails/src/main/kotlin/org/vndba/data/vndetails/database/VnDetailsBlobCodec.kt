package org.vndba.data.vndetails.database

import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/** The codec of the stored bytes: a gzip of the UTF-8 text, and the hash of the layout of the records. */
internal object VnDetailsBlobCodec {
    private val hashes: Map<DetailsSection, String> =
        mapOf(
            DetailsSection.Details to layoutHash(VnDetailsRecord.serializer().descriptor),
            DetailsSection.Characters to layoutHash(ListSerializer(VnCharacterRecord.serializer()).descriptor),
            DetailsSection.Releases to layoutHash(ListSerializer(VnReleaseRecord.serializer()).descriptor),
        )

    /** The UTF-8 bytes of [json], compressed with `GZIPOutputStream` at its default level. */
    fun encode(json: String): ByteArray {
        val bytes = ByteArrayOutputStream()
        GZIPOutputStream(bytes).use { it.write(json.toByteArray(Charsets.UTF_8)) }
        return bytes.toByteArray()
    }

    /** The inverse of [encode]. Throws an `IOException` when [body] is not a complete gzip stream. */
    fun decode(body: ByteArray): String =
        GZIPInputStream(body.inputStream()).use { String(it.readBytes(), Charsets.UTF_8) }

    /** The hash of the layout of the records of [section], computed once (`LAYOUT_HASH_LENGTH` characters). */
    fun layoutHash(section: DetailsSection): String = hashes.getValue(section)

    /** The first `LAYOUT_HASH_LENGTH` hexadecimal characters of the SHA-256 digest of [describe] of [descriptor]. */
    fun layoutHash(descriptor: SerialDescriptor): String =
        MessageDigest
            .getInstance("SHA-256")
            .digest(describe(descriptor).toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
            .take(LAYOUT_HASH_LENGTH)

    /** The text `serialName(name:type,...)` of a descriptor, nullability and nesting included. */
    fun describe(descriptor: SerialDescriptor): String =
        descriptor.serialName +
            "(" +
            (0 until descriptor.elementsCount).joinToString(",") {
                descriptor.getElementName(it) + ":" + describe(descriptor.getElementDescriptor(it))
            } +
            ")"
}
