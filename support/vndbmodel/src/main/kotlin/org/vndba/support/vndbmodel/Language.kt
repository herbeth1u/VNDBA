package org.vndba.support.vndbmodel

/** A language of VNDB. [code] is the text of the API. */
sealed interface Language {
    val code: String

    /** The languages of the enumeration of `GET /schema`. */
    enum class Known(
        override val code: String,
    ) : Language {
        Arabic("ar"),
        Basque("eu"),
        Belarusian("be"),
        Bulgarian("bg"),
        Bosnian("bs"),
        Catalan("ca"),
        Cherokee("ck"),
        Chinese("zh"),
        ChineseSimplified("zh-Hans"),
        ChineseTraditional("zh-Hant"),
        Croatian("hr"),
        Czech("cs"),
        Danish("da"),
        Dutch("nl"),
        English("en"),
        Esperanto("eo"),
        Estonian("et"),
        Finnish("fi"),
        French("fr"),
        Galician("gl"),
        German("de"),
        Greek("el"),
        Hebrew("he"),
        Hindi("hi"),
        Hungarian("hu"),
        Irish("ga"),
        Indonesian("id"),
        Italian("it"),
        Inuktitut("iu"),
        Japanese("ja"),
        Kazakh("kk"),
        Korean("ko"),
        Latin("la"),
        Latvian("lv"),
        Lithuanian("lt"),
        Macedonian("mk"),
        Malay("ms"),
        Nepali("ne"),
        Norwegian("no"),
        Persian("fa"),
        Polish("pl"),
        PortugueseBrazil("pt-br"),
        PortuguesePortugal("pt-pt"),
        Romanian("ro"),
        Russian("ru"),
        ScottishGaelic("gd"),
        Serbian("sr"),
        Slovak("sk"),
        Slovene("sl"),
        Spanish("es"),
        Swedish("sv"),
        Tagalog("ta"),
        Thai("th"),
        Turkish("tr"),
        Ukrainian("uk"),
        Urdu("ur"),
        Vietnamese("vi"),
    }

    /** A code that the app does not know. */
    data class Unrecognised(
        override val code: String,
    ) : Language

    companion object {
        private val byCode = Known.entries.associateBy { it.code }

        fun of(code: String): Language = byCode[code] ?: Unrecognised(code)
    }
}
