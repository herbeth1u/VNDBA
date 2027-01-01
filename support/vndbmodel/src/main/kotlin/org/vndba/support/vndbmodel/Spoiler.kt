package org.vndba.support.vndbmodel

/** The spoiler level of a tag, of a trait or of the presence of a character. */
sealed interface Spoiler {
    val code: Int

    enum class Known(
        override val code: Int,
    ) : Spoiler {
        None(0),
        Minor(1),
        Major(2),
    }

    data class Unrecognised(
        override val code: Int,
    ) : Spoiler

    companion object {
        fun of(code: Int): Spoiler = Known.entries.find { it.code == code } ?: Unrecognised(code)
    }
}
