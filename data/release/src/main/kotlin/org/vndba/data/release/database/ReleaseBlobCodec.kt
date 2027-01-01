package org.vndba.data.release.database

import kotlinx.serialization.builtins.ListSerializer
import org.vndba.core.common.gunzipText
import org.vndba.core.common.gzipText
import org.vndba.core.common.serialLayoutHash

/**
 * What this module decides about the stored bytes: the container is a gzip of the compact UTF-8 JSON text of the
 * records (`RELEASE_BLOB_FORMAT`), and a row is stamped with the hash of the layout of its root record. The compression
 * and the hash themselves are generic and live in `:core:common`.
 */
internal object ReleaseBlobCodec {
    private val hashes: Map<ReleaseKind, String> =
        mapOf(
            ReleaseKind.ReleasesOfVn to
                serialLayoutHash(ListSerializer(VnReleaseRecord.serializer()).descriptor, LAYOUT_HASH_LENGTH),
            ReleaseKind.Release to
                serialLayoutHash(VnReleaseRecord.serializer().descriptor, LAYOUT_HASH_LENGTH),
        )

    /** The stored bytes of [json]: raise `RELEASE_BLOB_FORMAT` when this changes. */
    fun encode(json: String): ByteArray = gzipText(json)

    /** The inverse of [encode]. Throws an `IOException` when [body] is not a complete gzip stream. */
    fun decode(body: ByteArray): String = gunzipText(body)

    /** The hash of the layout of the records of [kind], computed once (`LAYOUT_HASH_LENGTH` characters). */
    fun layoutHash(kind: ReleaseKind): String = hashes.getValue(kind)
}
