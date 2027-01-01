package org.vndba.domain.vnformatting

import org.vndba.domain.designsystem.catalog.LanguageUi
import org.vndba.domain.designsystem.message.UiText
import org.vndba.support.vndbmodel.Language

/** The code point of the regional indicator symbol of the letter A. Two of them make a flag. */
private const val REGIONAL_INDICATOR_A = 0x1F1E6

/** The languages in the order of their English names, which is the one of the entries by name (tested). */
val languagesByName: List<Language.Known> = Language.Known.entries.sortedBy { it.name }

/** A language that the app does not know shows its code, without a flag. */
fun Language.toUi(): LanguageUi =
    when (this) {
        is Language.Known -> toUi()
        is Language.Unrecognised -> LanguageUi(UiText.Plain(code), flag = null)
    }

@Suppress("CyclomaticComplexMethod", "LongMethod") // One line per language.
private fun Language.Known.toUi(): LanguageUi =
    when (this) {
        Language.Known.Arabic -> language(R.string.vnformatting_language_arabic)
        Language.Known.Basque -> language(R.string.vnformatting_language_basque)
        Language.Known.Belarusian -> language(R.string.vnformatting_language_belarusian, "BY")
        Language.Known.Bulgarian -> language(R.string.vnformatting_language_bulgarian, "BG")
        Language.Known.Bosnian -> language(R.string.vnformatting_language_bosnian, "BA")
        Language.Known.Catalan -> language(R.string.vnformatting_language_catalan)
        Language.Known.Cherokee -> language(R.string.vnformatting_language_cherokee)
        Language.Known.Chinese -> language(R.string.vnformatting_language_chinese, "CN")
        Language.Known.ChineseSimplified -> language(R.string.vnformatting_language_chinese_simplified, "CN")
        Language.Known.ChineseTraditional -> language(R.string.vnformatting_language_chinese_traditional, "TW")
        Language.Known.Croatian -> language(R.string.vnformatting_language_croatian, "HR")
        Language.Known.Czech -> language(R.string.vnformatting_language_czech, "CZ")
        Language.Known.Danish -> language(R.string.vnformatting_language_danish, "DK")
        Language.Known.Dutch -> language(R.string.vnformatting_language_dutch, "NL")
        Language.Known.English -> language(R.string.vnformatting_language_english, "GB")
        Language.Known.Esperanto -> language(R.string.vnformatting_language_esperanto)
        Language.Known.Estonian -> language(R.string.vnformatting_language_estonian, "EE")
        Language.Known.Finnish -> language(R.string.vnformatting_language_finnish, "FI")
        Language.Known.French -> language(R.string.vnformatting_language_french, "FR")
        Language.Known.Galician -> language(R.string.vnformatting_language_galician)
        Language.Known.German -> language(R.string.vnformatting_language_german, "DE")
        Language.Known.Greek -> language(R.string.vnformatting_language_greek, "GR")
        Language.Known.Hebrew -> language(R.string.vnformatting_language_hebrew, "IL")
        Language.Known.Hindi -> language(R.string.vnformatting_language_hindi, "IN")
        Language.Known.Hungarian -> language(R.string.vnformatting_language_hungarian, "HU")
        Language.Known.Irish -> language(R.string.vnformatting_language_irish, "IE")
        Language.Known.Indonesian -> language(R.string.vnformatting_language_indonesian, "ID")
        Language.Known.Italian -> language(R.string.vnformatting_language_italian, "IT")
        Language.Known.Inuktitut -> language(R.string.vnformatting_language_inuktitut)
        Language.Known.Japanese -> language(R.string.vnformatting_language_japanese, "JP")
        Language.Known.Kazakh -> language(R.string.vnformatting_language_kazakh, "KZ")
        Language.Known.Korean -> language(R.string.vnformatting_language_korean, "KR")
        Language.Known.Latin -> language(R.string.vnformatting_language_latin)
        Language.Known.Latvian -> language(R.string.vnformatting_language_latvian, "LV")
        Language.Known.Lithuanian -> language(R.string.vnformatting_language_lithuanian, "LT")
        Language.Known.Macedonian -> language(R.string.vnformatting_language_macedonian, "MK")
        Language.Known.Malay -> language(R.string.vnformatting_language_malay, "MY")
        Language.Known.Nepali -> language(R.string.vnformatting_language_nepali, "NP")
        Language.Known.Norwegian -> language(R.string.vnformatting_language_norwegian, "NO")
        Language.Known.Persian -> language(R.string.vnformatting_language_persian, "IR")
        Language.Known.Polish -> language(R.string.vnformatting_language_polish, "PL")
        Language.Known.PortugueseBrazil -> language(R.string.vnformatting_language_portuguese_brazil, "BR")
        Language.Known.PortuguesePortugal -> language(R.string.vnformatting_language_portuguese_portugal, "PT")
        Language.Known.Romanian -> language(R.string.vnformatting_language_romanian, "RO")
        Language.Known.Russian -> language(R.string.vnformatting_language_russian, "RU")
        Language.Known.ScottishGaelic -> language(R.string.vnformatting_language_scottish_gaelic)
        Language.Known.Serbian -> language(R.string.vnformatting_language_serbian, "RS")
        Language.Known.Slovak -> language(R.string.vnformatting_language_slovak, "SK")
        Language.Known.Slovene -> language(R.string.vnformatting_language_slovene, "SI")
        Language.Known.Spanish -> language(R.string.vnformatting_language_spanish, "ES")
        Language.Known.Swedish -> language(R.string.vnformatting_language_swedish, "SE")
        Language.Known.Tagalog -> language(R.string.vnformatting_language_tagalog, "PH")
        Language.Known.Thai -> language(R.string.vnformatting_language_thai, "TH")
        Language.Known.Turkish -> language(R.string.vnformatting_language_turkish, "TR")
        Language.Known.Ukrainian -> language(R.string.vnformatting_language_ukrainian, "UA")
        Language.Known.Urdu -> language(R.string.vnformatting_language_urdu, "PK")
        Language.Known.Vietnamese -> language(R.string.vnformatting_language_vietnamese, "VN")
    }

/** [country] is the two letters of the country whose flag is shown. */
private fun language(
    nameId: Int,
    country: String? = null,
) = LanguageUi(UiText.Resource(nameId), country?.let(::flag))

private fun flag(country: String): String =
    buildString { country.forEach { appendCodePoint(REGIONAL_INDICATOR_A + (it - 'A')) } }
