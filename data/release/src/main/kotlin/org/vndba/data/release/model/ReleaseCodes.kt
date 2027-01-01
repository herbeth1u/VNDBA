package org.vndba.data.release.model

// The codes of a release (`ARCH-DATA-18`). Each `code` is the raw value of the API, and a value that the app does not
// know is kept.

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

/** What an image of a release shows. */
sealed interface ReleaseImageType {
    val code: String

    enum class Known(
        override val code: String,
    ) : ReleaseImageType {
        PackageFront("pkgfront"),
        PackageBack("pkgback"),
        PackageContents("pkgcontent"),
        PackageSide("pkgside"),
        Media("pkgmed"),
        Digital("dig"),
    }

    data class Unrecognised(
        override val code: String,
    ) : ReleaseImageType

    companion object {
        fun of(code: String): ReleaseImageType = Known.entries.find { it.code == code } ?: Unrecognised(code)
    }
}
