package org.vndba.data.vndetails.database

import kotlinx.serialization.builtins.ListSerializer
import org.vndba.core.common.gunzipText
import org.vndba.core.common.gzipText
import org.vndba.core.common.serialLayoutHash

/**
 * What this module decides about the stored bytes: the container is a gzip of the compact UTF-8 JSON text of the
 * records (`DETAILS_BLOB_FORMAT`), and a section is stamped with the hash of the layout of its root record. The
 * compression and the hash themselves are generic and live in `:core:common`.
 */
internal object VnDetailsBlobCodec {
    private val hashes: Map<DetailsSection, String> =
        mapOf(
            DetailsSection.Details to serialLayoutHash(VnDetailsRecord.serializer().descriptor, LAYOUT_HASH_LENGTH),
            DetailsSection.Characters to
                serialLayoutHash(ListSerializer(VnCharacterRecord.serializer()).descriptor, LAYOUT_HASH_LENGTH),
            DetailsSection.Releases to
                serialLayoutHash(ListSerializer(VnReleaseRecord.serializer()).descriptor, LAYOUT_HASH_LENGTH),
        )

    /** The stored bytes of [json]: raise `DETAILS_BLOB_FORMAT` when this changes. */
    fun encode(json: String): ByteArray = gzipText(json)

    /** The inverse of [encode]. Throws an `IOException` when [body] is not a complete gzip stream. */
    fun decode(body: ByteArray): String = gunzipText(body)

    /** The hash of the layout of the records of [section], computed once (`LAYOUT_HASH_LENGTH` characters). */
    fun layoutHash(section: DetailsSection): String = hashes.getValue(section)
}
