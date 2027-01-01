package org.vndba.data.character.database

import kotlinx.serialization.builtins.ListSerializer
import org.vndba.core.common.gunzipText
import org.vndba.core.common.gzipText
import org.vndba.core.common.serialLayoutHash

/**
 * What this module decides about the stored bytes: the container is a gzip of the compact UTF-8 JSON text of the
 * records (`CHARACTER_BLOB_FORMAT`), and a row is stamped with the hash of the layout of its root record. The
 * compression and the hash themselves are generic and live in `:core:common`.
 */
internal object CharacterBlobCodec {
    private val hashes: Map<CharacterKind, String> =
        mapOf(
            CharacterKind.CharactersOfVn to
                serialLayoutHash(ListSerializer(VnCharacterRecord.serializer()).descriptor, LAYOUT_HASH_LENGTH),
            CharacterKind.Character to
                serialLayoutHash(VnCharacterRecord.serializer().descriptor, LAYOUT_HASH_LENGTH),
        )

    /** The stored bytes of [json]: raise `CHARACTER_BLOB_FORMAT` when this changes. */
    fun encode(json: String): ByteArray = gzipText(json)

    /** The inverse of [encode]. Throws an `IOException` when [body] is not a complete gzip stream. */
    fun decode(body: ByteArray): String = gunzipText(body)

    /** The hash of the layout of the records of [kind], computed once (`LAYOUT_HASH_LENGTH` characters). */
    fun layoutHash(kind: CharacterKind): String = hashes.getValue(kind)
}
