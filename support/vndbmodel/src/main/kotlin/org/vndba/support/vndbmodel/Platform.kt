package org.vndba.support.vndbmodel

/** A platform of VNDB. [code] is the text of the API. */
sealed interface Platform {
    val code: String

    /** The platforms of the enumeration of `GET /schema`. */
    enum class Known(
        override val code: String,
    ) : Platform {
        Windows("win"),
        MacOs("mac"),
        Ios("ios"),
        Android("and"),
        PlayStation1("ps1"),
        PlayStation2("ps2"),
        PlayStation3("ps3"),
        PlayStation4("ps4"),
        PlayStation5("ps5"),
        PlayStationPortable("psp"),
        PlayStationVita("psv"),
        Famicom("nes"),
        SuperFamicom("sfc"),
        GameBoyAdvance("gba"),
        GameBoyColor("gbc"),
        NintendoDs("nds"),
        Nintendo3ds("n3d"),
        NintendoWii("wii"),
        NintendoWiiU("wiu"),
        NintendoSwitch("swi"),
        NintendoSwitch2("sw2"),
        Xbox("xb1"),
        Xbox360("xb3"),
        XboxOne("xbo"),
        XboxSeries("xxs"),
        Linux("lin"),
        Website("web"),
        ThreeDo("tdo"),
        BluRayPlayer("bdp"),
        Dos("dos"),
        DvdPlayer("dvd"),
        Dreamcast("drc"),
        Fm7("fm7"),
        Fm8("fm8"),
        FmTowns("fmt"),
        Msx("msx"),
        Pc88("p88"),
        Pc98("p98"),
        PcEngine("pce"),
        PcFx("pcf"),
        SegaMegaDrive("smd"),
        SegaMegaCd("scd"),
        SegaSaturn("sat"),
        Vnds("vnd"),
        SharpX1("x1s"),
        SharpX68000("x68"),
        OtherMobile("mob"),
        Other("oth"),
    }

    /** A code that the app does not know. */
    data class Unrecognised(
        override val code: String,
    ) : Platform

    companion object {
        private val byCode = Known.entries.associateBy { it.code }

        fun of(code: String): Platform = byCode[code] ?: Unrecognised(code)
    }
}
