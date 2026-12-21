package org.vndba.core.common

import kotlinx.serialization.descriptors.SerialDescriptor
import java.security.MessageDigest

private const val SHA256_HEX_LENGTH = 64

/**
 * The text `serialName(name:type,...)` of a [descriptor]: the names and the types of its elements, nullability and
 * nesting included. Two classes that serialize to the same layout give the same text.
 */
fun describeSerialLayout(descriptor: SerialDescriptor): String =
    descriptor.serialName +
        "(" +
        (0 until descriptor.elementsCount).joinToString(",") {
            descriptor.getElementName(it) + ":" + describeSerialLayout(descriptor.getElementDescriptor(it))
        } +
        ")"

/**
 * The first [length] lower case hexadecimal characters of the SHA-256 digest of [describeSerialLayout]. A class that
 * gains, loses, renames or retypes a property, or a nested class that does, changes the hash: it tells a stored text
 * that was written with another layout from one that was written with this one.
 */
fun serialLayoutHash(
    descriptor: SerialDescriptor,
    length: Int,
): String {
    require(length in 1..SHA256_HEX_LENGTH) { "A hash length is 1 to $SHA256_HEX_LENGTH, was $length" }
    return MessageDigest
        .getInstance("SHA-256")
        .digest(describeSerialLayout(descriptor).toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }
        .take(length)
}
