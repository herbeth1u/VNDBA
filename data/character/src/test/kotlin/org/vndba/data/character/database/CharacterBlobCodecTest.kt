package org.vndba.data.character.database

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/**
 * `L3-I13`: what this module decides about the stored bytes. The compression and the hash are tested where they live,
 * in `GzipTextTest` and `SerialLayoutTest` of `:core:common`.
 */
class CharacterBlobCodecTest {
    @Test
    fun decodeIsTheInverseOfEncode() {
        for (text in listOf("", "[]", "日本語のテキスト", "emoji 😀 and \"quotes\"\nnewline")) {
            assertEquals(text, CharacterBlobCodec.decode(CharacterBlobCodec.encode(text)))
        }
    }

    @Test
    fun decodeRejectsBytesThatAreNotGzip() {
        val failure = runCatching { CharacterBlobCodec.decode(byteArrayOf(1, 2, 3, 4)) }.exceptionOrNull()

        assertTrue("expected IOException, got $failure", failure is IOException)
    }

    @Test
    fun theLayoutHashHasSixteenLowerCaseHexadecimalCharactersAndIsStable() {
        for (kind in CharacterKind.entries) {
            val hash = CharacterBlobCodec.layoutHash(kind)

            assertEquals(LAYOUT_HASH_LENGTH, hash.length)
            assertTrue("not lower case hexadecimal: $hash", hash.all { it in '0'..'9' || it in 'a'..'f' })
            assertEquals(hash, CharacterBlobCodec.layoutHash(kind))
        }
    }

    @Test
    fun everyKindHasItsOwnHash() {
        val hashes = CharacterKind.entries.map { CharacterBlobCodec.layoutHash(it) }

        assertEquals(CharacterKind.entries.size, hashes.toSet().size)
    }
}
