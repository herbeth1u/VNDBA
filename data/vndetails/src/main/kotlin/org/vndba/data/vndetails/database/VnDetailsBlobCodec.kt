package org.vndba.data.vndetails.database

import kotlinx.serialization.builtins.ListSerializer
import org.vndba.core.common.gunzipText
import org.vndba.core.common.gzipText
import org.vndba.core.common.serialLayoutHash

/**
 * What this module decides about the stored bytes: the container is a gzip of the compact UTF-8 JSON text of the
 * records (`DETAILS_BLOB_FORMAT`), and a row is stamped with the hash of the layout of its root record. The compression
 * and the hash themselves are generic and live in `:core:common`.
 */
internal object VnDetailsBlobCodec {
    private val hashes: Map<DetailsKind, String> =
        mapOf(
            DetailsKind.Details to
                serialLayoutHash(VnDetailsRecord.serializer().descriptor, LAYOUT_HASH_LENGTH),
            DetailsKind.VnsOfCharacter to
                serialLayoutHash(CharacterVnsRecord.serializer().descriptor, LAYOUT_HASH_LENGTH),
            DetailsKind.VnsOfRelease to
                serialLayoutHash(ListSerializer(LinkedVnRecord.serializer()).descriptor, LAYOUT_HASH_LENGTH),
        )

    /** The stored bytes of [json]: raise `DETAILS_BLOB_FORMAT` when this changes. */
    fun encode(json: String): ByteArray = gzipText(json)

    /** The inverse of [encode]. Throws an `IOException` when [body] is not a complete gzip stream. */
    fun decode(body: ByteArray): String = gunzipText(body)

    /** The hash of the layout of the records of [kind], computed once (`LAYOUT_HASH_LENGTH` characters). */
    fun layoutHash(kind: DetailsKind): String = hashes.getValue(kind)
}
