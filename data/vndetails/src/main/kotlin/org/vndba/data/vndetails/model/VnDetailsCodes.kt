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

/** What a related visual novel is to this one: the five values seen (`API-PIT-9`). */
sealed interface RelationType {
    val code: String

    enum class Known(
        override val code: String,
    ) : RelationType {
        Sequel("seq"),
        Prequel("preq"),
        SameSetting("set"),
        SharesCharacters("char"),
        SideStory("side"),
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

/** The medium of a release: the enumeration of `GET /schema`. */
sealed interface Medium {
    val code: String

    enum class Known(
        override val code: String,
    ) : Medium {
        BluRay("blr"),
        Cartridge("mrt"),
        CassetteTape("cas"),
        Cd("cd"),
        DownloadCard("dc"),
        Dvd("dvd"),
        Floppy("flp"),
        GdRom("gdr"),
        InternetDownload("in"),
        MemoryCard("mem"),
        NintendoOpticalDisc("nod"),
        Umd("umd"),
        Other("otc"),
    }

    data class Unrecognised(
        override val code: String,
    ) : Medium

    companion object {
        fun of(code: String): Medium = Known.entries.find { it.code == code } ?: Unrecognised(code)
    }
}

/** How much of a release is voiced. */
sealed interface Voicing {
    val code: Int

    @Suppress("MagicNumber") // The values of VNDB.
    enum class Known(
        override val code: Int,
    ) : Voicing {
        NotVoiced(1),
        EroScenesOnly(2),
        PartiallyVoiced(3),
        FullyVoiced(4),
    }

    data class Unrecognised(
        override val code: Int,
    ) : Voicing

    companion object {
        fun of(code: Int): Voicing = Known.entries.find { it.code == code } ?: Unrecognised(code)
    }
}

/** How much of a visual novel a release holds. */
sealed interface ReleaseType {
    val code: String

    enum class Known(
        override val code: String,
    ) : ReleaseType {
        Trial("trial"),
        Partial("partial"),
        Complete("complete"),
    }

    data class Unrecognised(
        override val code: String,
    ) : ReleaseType

    companion object {
        fun of(code: String): ReleaseType = Known.entries.find { it.code == code } ?: Unrecognised(code)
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
