package org.vndba.domain.designsystem.catalog

import org.junit.Assert.assertEquals
import org.junit.Test

/** The tables of the specification of lot L8, "The names of the platforms and of the languages". */
private val PLATFORMS =
    mapOf(
        PlatformFamily.Windows to "win Windows",
        PlatformFamily.Apple to "mac Mac OS; ios Apple iProduct",
        PlatformFamily.Android to "and Android",
        PlatformFamily.Sony to
            "ps1 PlayStation 1; ps2 PlayStation 2; ps3 PlayStation 3; ps4 PlayStation 4; ps5 PlayStation 5; " +
            "psp PlayStation Portable; psv PlayStation Vita",
        PlatformFamily.Nintendo to
            "nes Famicom; sfc Super Famicom; gba Game Boy Advance; gbc Game Boy Color; nds Nintendo DS; " +
            "n3d Nintendo 3DS; wii Nintendo Wii; wiu Nintendo Wii U; swi Nintendo Switch; sw2 Nintendo Switch 2",
        PlatformFamily.Microsoft to "xb1 Xbox; xb3 Xbox 360; xbo Xbox One; xxs Xbox X/S",
        PlatformFamily.Other to
            "lin Linux; web Website; tdo 3DO; bdp Blu-ray Player; dos DOS; dvd DVD Player; drc Dreamcast; fm7 FM-7; " +
            "fm8 FM-8; fmt FM Towns; msx MSX; p88 PC-88; p98 PC-98; pce PC Engine; pcf PC-FX; smd Sega Mega Drive; " +
            "scd Sega Mega-CD; sat Sega Saturn; vnd VNDS; x1s Sharp X1; x68 Sharp X68000; mob Other (mobile); oth Other",
    )

private const val LANGUAGES =
    "ar Arabic, none; eu Basque, none; be Belarusian, BY; bg Bulgarian, BG; bs Bosnian, BA; ca Catalan, none; " +
        "ck Cherokee, none; zh Chinese, CN; zh-Hans Chinese (simplified), CN; zh-Hant Chinese (traditional), TW; " +
        "hr Croatian, HR; cs Czech, CZ; da Danish, DK; nl Dutch, NL; en English, GB; eo Esperanto, none; " +
        "et Estonian, EE; fi Finnish, FI; fr French, FR; gl Galician, none; de German, DE; el Greek, GR; " +
        "he Hebrew, IL; hi Hindi, IN; hu Hungarian, HU; ga Irish, IE; id Indonesian, ID; it Italian, IT; " +
        "iu Inuktitut, none; ja Japanese, JP; kk Kazakh, KZ; ko Korean, KR; la Latin, none; lv Latvian, LV; " +
        "lt Lithuanian, LT; mk Macedonian, MK; ms Malay, MY; ne Nepali, NP; no Norwegian, NO; fa Persian, IR; " +
        "pl Polish, PL; pt-br Portuguese (Brazil), BR; pt-pt Portuguese (Portugal), PT; ro Romanian, RO; " +
        "ru Russian, RU; gd Scottish Gaelic, none; sr Serbian, RS; sk Slovak, SK; sl Slovene, SI; es Spanish, ES; " +
        "sv Swedish, SE; ta Tagalog, PH; th Thai, TH; tr Turkish, TR; uk Ukrainian, UA; ur Urdu, PK; vi Vietnamese, VN"

class CatalogTest {
    @Test
    fun everyCodeHasItsName() {
        val platforms =
            PLATFORMS.flatMap { (family, rows) ->
                rows.split("; ").map { PlatformUi(it.substringBefore(' '), it.substringAfter(' '), family) }
            }
        assertEquals(48, platforms.size)
        assertEquals(PlatformFamily.entries.toSet(), PLATFORMS.keys)
        for (platform in platforms) assertEquals(platform, platformUi(platform.code))

        val languages = LANGUAGES.split("; ")
        assertEquals(57, languages.size)
        for (row in languages) {
            val code = row.substringBefore(' ')
            val name = row.substringAfter(' ').substringBeforeLast(", ")
            val country = row.substringAfterLast(", ")
            val text = if (country == "none") name else "${flag(country)}  $name"
            assertEquals(LanguageUi(code, name, text), languageUi(code))
        }
    }

    @Test
    fun anUnknownCodeShowsItsText() {
        assertEquals(PlatformUi("abc", "abc", PlatformFamily.Other), platformUi("abc"))
        assertEquals(LanguageUi("xx", "xx", "xx"), languageUi("xx"))
        assertEquals("\uD83C\uDDEC\uD83C\uDDE7  English", languageUi("en").text)
        assertEquals("Esperanto", languageUi("eo").text)
    }

    /** The regional indicator symbols follow each other from A, U+1F1E6, whose second UTF-16 unit is DDE6. */
    private fun flag(country: String): String = country.map { "\uD83C" + ('\uDDE6' + (it - 'A')) }.joinToString("")
}
