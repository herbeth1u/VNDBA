package org.vndba.core.common

import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.SerialDescriptor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SerialLayoutTest {
    @Serializable
    private data class Base(
        val id: Int,
        val name: String,
    )

    @Serializable
    private data class Added(
        val id: Int,
        val name: String,
        val extra: String?,
    )

    @Serializable
    private data class Renamed(
        val id: Int,
        val title: String,
    )

    @Serializable
    private data class Retyped(
        val id: Long,
        val name: String,
    )

    @Serializable
    private data class MadeNullable(
        val id: Int,
        val name: String?,
    )

    @Serializable
    private data class Nested(
        val inner: List<Base>,
    )

    @Serializable
    private data class NestedAdded(
        val inner: List<Added>,
    )

    private fun hash(descriptor: SerialDescriptor) = serialLayoutHash(descriptor, 16)

    @Test
    fun theHashHasTheRequestedNumberOfLowerCaseHexadecimalCharactersAndIsStable() {
        for (length in listOf(1, 16, 64)) {
            val hash = serialLayoutHash(Base.serializer().descriptor, length)

            assertEquals(length, hash.length)
            assertTrue("not lower case hexadecimal: $hash", hash.all { it in '0'..'9' || it in 'a'..'f' })
            assertEquals(hash, serialLayoutHash(Base.serializer().descriptor, length))
        }
    }

    @Test
    fun aShorterHashIsThePrefixOfALongerOne() {
        assertEquals(
            serialLayoutHash(Base.serializer().descriptor, 64).take(16),
            hash(Base.serializer().descriptor),
        )
    }

    @Test
    fun aLengthOutsideOneToSixtyFourIsRejected() {
        assertTrue(runCatching { serialLayoutHash(Base.serializer().descriptor, 0) }.exceptionOrNull() is IllegalArgumentException)
        assertTrue(runCatching { serialLayoutHash(Base.serializer().descriptor, 65) }.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun theHashChangesWhenAPropertyIsAddedRenamedRetypedOrMadeNullable() {
        val base = hash(Base.serializer().descriptor)

        assertNotEquals("added", base, hash(Added.serializer().descriptor))
        assertNotEquals("renamed", base, hash(Renamed.serializer().descriptor))
        assertNotEquals("retyped", base, hash(Retyped.serializer().descriptor))
        assertNotEquals("made nullable", base, hash(MadeNullable.serializer().descriptor))
    }

    @Test
    fun theHashChangesWhenANestedClassChanges() {
        assertNotEquals(hash(Nested.serializer().descriptor), hash(NestedAdded.serializer().descriptor))
    }

    @Test
    fun theLayoutTextListsTheNamesAndTheTypesOfTheProperties() {
        val text = describeSerialLayout(MadeNullable.serializer().descriptor)

        assertTrue(text, text.endsWith("(id:kotlin.Int(),name:kotlin.String?())"))
    }
}
