package org.vndba.support.vndbmodel

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

private val CHARACTER_ID_PATTERN = Regex("c([1-9][0-9]*)")

/** The identifier of a character: `c17` is `CharacterId(17)`. */
@Serializable(with = CharacterIdSerializer::class)
@JvmInline
value class CharacterId(
    val number: Int,
) {
    init {
        require(number >= 1) { "A character number is at least 1, was $number" }
    }

    override fun toString(): String = "c$number"

    companion object {
        /**
         * `c17` gives `CharacterId(17)`. Anything else, including `C17`, `c0`, `c017`, `17` and a number over
         * `Int.MAX_VALUE`, gives null.
         */
        fun parse(value: String): CharacterId? =
            CHARACTER_ID_PATTERN
                .matchEntire(value)
                ?.groupValues
                ?.get(1)
                ?.toIntOrNull()
                ?.let(::CharacterId)
    }
}

/** A JSON string `c<number>`. An invalid string, a number or a null throws [SerializationException]. */
object CharacterIdSerializer : KSerializer<CharacterId> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("org.vndba.support.vndbmodel.CharacterId", PrimitiveKind.STRING)

    override fun serialize(
        encoder: Encoder,
        value: CharacterId,
    ) = encoder.encodeString(value.toString())

    override fun deserialize(decoder: Decoder): CharacterId {
        val text = decoder.decodeString()
        return CharacterId.parse(text) ?: throw SerializationException("Not a character identifier")
    }
}
