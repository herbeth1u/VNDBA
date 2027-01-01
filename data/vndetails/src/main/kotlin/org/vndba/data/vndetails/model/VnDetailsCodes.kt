package org.vndba.data.vndetails.model

// The codes of the details (`ARCH-DATA-18`). Each `code` is the raw value of the API, and a value that the app does not
// know is kept.

/** The development status of a visual novel. */
sealed interface DevStatus {
    val code: Int

    enum class Known(
        override val code: Int,
    ) : DevStatus {
        Finished(0),
        InDevelopment(1),
        Cancelled(2),
    }

    data class Unrecognised(
        override val code: Int,
    ) : DevStatus

    companion object {
        fun of(code: Int): DevStatus = Known.entries.find { it.code == code } ?: Unrecognised(code)
    }
}

/** What a related visual novel is to this one (`API-PIT-9`). */
sealed interface RelationType {
    val code: String

    enum class Known(
        override val code: String,
    ) : RelationType {
        Sequel("seq"),
        Prequel("preq"),
        SameSetting("set"),
        Alternative("alt"),
        SharesCharacters("char"),
        SideStory("side"),
        ParentStory("par"),
        SameSeries("ser"),
        Fandisc("fan"),
        OriginalGame("orig"),
    }

    data class Unrecognised(
        override val code: String,
    ) : RelationType

    companion object {
        fun of(code: String): RelationType = Known.entries.find { it.code == code } ?: Unrecognised(code)
    }
}

/** The role of a staff member: the enumeration of `GET /schema`. */
sealed interface StaffRole {
    val code: String

    enum class Known(
        override val code: String,
    ) : StaffRole {
        Scenario("scenario"),
        Director("director"),
        CharacterDesign("chardesign"),
        Artist("art"),
        Composer("music"),
        Vocals("songs"),
        Translator("translator"),
        Editor("editor"),
        QualityAssurance("qa"),
        Staff("staff"),
    }

    data class Unrecognised(
        override val code: String,
    ) : StaffRole

    companion object {
        fun of(code: String): StaffRole = Known.entries.find { it.code == code } ?: Unrecognised(code)
    }
}

/** The kind of a developer. */
sealed interface DeveloperType {
    val code: String

    enum class Known(
        override val code: String,
    ) : DeveloperType {
        Company("co"),
        Individual("in"),
        AmateurGroup("ng"),
    }

    data class Unrecognised(
        override val code: String,
    ) : DeveloperType

    companion object {
        fun of(code: String): DeveloperType = Known.entries.find { it.code == code } ?: Unrecognised(code)
    }
}

/** The category of a tag. */
sealed interface TagCategory {
    val code: String

    enum class Known(
        override val code: String,
    ) : TagCategory {
        Content("cont"),
        Sexual("ero"),
        Technical("tech"),
    }

    data class Unrecognised(
        override val code: String,
    ) : TagCategory

    companion object {
        fun of(code: String): TagCategory = Known.entries.find { it.code == code } ?: Unrecognised(code)
    }
}
