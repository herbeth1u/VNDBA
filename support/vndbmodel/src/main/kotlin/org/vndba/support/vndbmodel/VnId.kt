package org.vndba.support.vndbmodel

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

private val VN_ID_PATTERN = Regex("v([1-9][0-9]*)")

/** The identifier of a visual novel: `v17` is `VnId(17)`. */
@Serializable(with = VnIdSerializer::class)
@JvmInline
value class VnId(
    val number: Int,
) {
    init {
        require(number >= 1) { "A VN number is at least 1, was $number" }
    }

    override fun toString(): String = "v$number"

    companion object {
        /**
         * `v17` gives `VnId(17)`. Anything else, including `V17`, `v0`, `v017`, `17` and a number over
         * `Int.MAX_VALUE`, gives null.
         */
        fun parse(value: String): VnId? =
            VN_ID_PATTERN
                .matchEntire(value)
                ?.groupValues
                ?.get(1)
                ?.toIntOrNull()
                ?.let(::VnId)
    }
}

/** A JSON string `v<number>`. An invalid string, a number or a null throws [SerializationException]. */
object VnIdSerializer : KSerializer<VnId> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("org.vndba.support.vndbmodel.VnId", PrimitiveKind.STRING)

    override fun serialize(
        encoder: Encoder,
        value: VnId,
    ) = encoder.encodeString(value.toString())

    override fun deserialize(decoder: Decoder): VnId {
        val text = decoder.decodeString()
        return VnId.parse(text) ?: throw SerializationException("Not a VN identifier")
    }
}
