package org.vndba.support.vndbmodel

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

private val RELEASE_ID_PATTERN = Regex("r([1-9][0-9]*)")

/** The identifier of a release: `r17` is `ReleaseId(17)`. */
@Serializable(with = ReleaseIdSerializer::class)
@JvmInline
value class ReleaseId(
    val number: Int,
) {
    init {
        require(number >= 1) { "A release number is at least 1, was $number" }
    }

    override fun toString(): String = "r$number"

    companion object {
        /**
         * `r17` gives `ReleaseId(17)`. Anything else, including `R17`, `r0`, `r017`, `17` and a number over
         * `Int.MAX_VALUE`, gives null.
         */
        fun parse(value: String): ReleaseId? =
            RELEASE_ID_PATTERN
                .matchEntire(value)
                ?.groupValues
                ?.get(1)
                ?.toIntOrNull()
                ?.let(::ReleaseId)
    }
}

/** A JSON string `r<number>`. An invalid string, a number or a null throws [SerializationException]. */
object ReleaseIdSerializer : KSerializer<ReleaseId> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("org.vndba.support.vndbmodel.ReleaseId", PrimitiveKind.STRING)

    override fun serialize(
        encoder: Encoder,
        value: ReleaseId,
    ) = encoder.encodeString(value.toString())

    override fun deserialize(decoder: Decoder): ReleaseId {
        val text = decoder.decodeString()
        return ReleaseId.parse(text) ?: throw SerializationException("Not a release identifier")
    }
}
