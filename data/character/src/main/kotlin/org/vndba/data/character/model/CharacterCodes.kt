package org.vndba.data.character.model

// The codes of a character (`ARCH-DATA-18`). Each `code` is the raw value of the API, and a value that the app does not
// know is kept.

/** The role of a character in a visual novel. */
sealed interface CharacterRole {
    val code: String

    enum class Known(
        override val code: String,
    ) : CharacterRole {
        Protagonist("main"),
        Main("primary"),
        Side("side"),
        Appears("appears"),
    }

    data class Unrecognised(
        override val code: String,
    ) : CharacterRole

    companion object {
        fun of(code: String): CharacterRole = Known.entries.find { it.code == code } ?: Unrecognised(code)
    }
}

/** The sex of a character. */
sealed interface CharacterSex {
    val code: String

    enum class Known(
        override val code: String,
    ) : CharacterSex {
        Male("m"),
        Female("f"),
        Both("b"),
        Sexless("n"),
    }

    data class Unrecognised(
        override val code: String,
    ) : CharacterSex

    companion object {
        fun of(code: String): CharacterSex = Known.entries.find { it.code == code } ?: Unrecognised(code)
    }
}

/** The gender of a character. */
sealed interface CharacterGender {
    val code: String

    enum class Known(
        override val code: String,
    ) : CharacterGender {
        Male("m"),
        Female("f"),
        NonBinary("o"),
        Ambiguous("a"),
    }

    data class Unrecognised(
        override val code: String,
    ) : CharacterGender

    companion object {
        fun of(code: String): CharacterGender = Known.entries.find { it.code == code } ?: Unrecognised(code)
    }
}

/** The blood type of a character. */
sealed interface BloodType {
    val code: String

    enum class Known(
        override val code: String,
    ) : BloodType {
        A("a"),
        B("b"),
        Ab("ab"),
        O("o"),
    }

    data class Unrecognised(
        override val code: String,
    ) : BloodType

    companion object {
        fun of(code: String): BloodType = Known.entries.find { it.code == code } ?: Unrecognised(code)
    }
}
