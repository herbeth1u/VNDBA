package org.vndba.domain.designsystem.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import org.vndba.domain.designsystem.preview.PreviewSurface

/** The code point of the regional indicator symbol of the letter A. Two of them make a flag. */
private const val REGIONAL_INDICATOR_A = 0x1F1E6

/** [text] is the flag, two spaces and the name, or the name alone for a language without a flag. */
@Immutable
data class LanguageUi(
    val code: String,
    val name: String,
    val text: String,
)

/** The names are data of VNDB, from the enumeration of `GET /schema`, and not texts of the app. */
private val Languages: Map<String, LanguageUi> =
    listOf(
        language("ar", "Arabic"),
        language("eu", "Basque"),
        language("be", "Belarusian", "BY"),
        language("bg", "Bulgarian", "BG"),
        language("bs", "Bosnian", "BA"),
        language("ca", "Catalan"),
        language("ck", "Cherokee"),
        language("zh", "Chinese", "CN"),
        language("zh-Hans", "Chinese (simplified)", "CN"),
        language("zh-Hant", "Chinese (traditional)", "TW"),
        language("hr", "Croatian", "HR"),
        language("cs", "Czech", "CZ"),
        language("da", "Danish", "DK"),
        language("nl", "Dutch", "NL"),
        language("en", "English", "GB"),
        language("eo", "Esperanto"),
        language("et", "Estonian", "EE"),
        language("fi", "Finnish", "FI"),
        language("fr", "French", "FR"),
        language("gl", "Galician"),
        language("de", "German", "DE"),
        language("el", "Greek", "GR"),
        language("he", "Hebrew", "IL"),
        language("hi", "Hindi", "IN"),
        language("hu", "Hungarian", "HU"),
        language("ga", "Irish", "IE"),
        language("id", "Indonesian", "ID"),
        language("it", "Italian", "IT"),
        language("iu", "Inuktitut"),
        language("ja", "Japanese", "JP"),
        language("kk", "Kazakh", "KZ"),
        language("ko", "Korean", "KR"),
        language("la", "Latin"),
        language("lv", "Latvian", "LV"),
        language("lt", "Lithuanian", "LT"),
        language("mk", "Macedonian", "MK"),
        language("ms", "Malay", "MY"),
        language("ne", "Nepali", "NP"),
        language("no", "Norwegian", "NO"),
        language("fa", "Persian", "IR"),
        language("pl", "Polish", "PL"),
        language("pt-br", "Portuguese (Brazil)", "BR"),
        language("pt-pt", "Portuguese (Portugal)", "PT"),
        language("ro", "Romanian", "RO"),
        language("ru", "Russian", "RU"),
        language("gd", "Scottish Gaelic"),
        language("sr", "Serbian", "RS"),
        language("sk", "Slovak", "SK"),
        language("sl", "Slovene", "SI"),
        language("es", "Spanish", "ES"),
        language("sv", "Swedish", "SE"),
        language("ta", "Tagalog", "PH"),
        language("th", "Thai", "TH"),
        language("tr", "Turkish", "TR"),
        language("uk", "Ukrainian", "UA"),
        language("ur", "Urdu", "PK"),
        language("vi", "Vietnamese", "VN"),
    ).associateBy { it.code }

/** [country] is the two letters of the country whose flag is shown. */
private fun language(
    code: String,
    name: String,
    country: String? = null,
) = LanguageUi(code, name, text = if (country == null) name else "${flag(country)}  $name")

private fun flag(country: String): String =
    buildString { country.forEach { appendCodePoint(REGIONAL_INDICATOR_A + (it - 'A')) } }

/** An unknown [code] gives its text as the name, without a flag. */
fun languageUi(code: String): LanguageUi = Languages[code] ?: language(code, name = code)

/** TalkBack reads the name only. */
@Composable
fun LanguageChip(
    language: LanguageUi,
    modifier: Modifier = Modifier,
) {
    Text(
        text = language.text,
        modifier =
            modifier
                .semantics { contentDescription = language.name }
                .background(MaterialTheme.colorScheme.surfaceContainerHigh, CatalogChipShape)
                .padding(horizontal = 8.dp, vertical = 4.dp),
        color = MaterialTheme.colorScheme.onSurface,
        style = MaterialTheme.typography.labelMedium,
    )
}

@PreviewLightDark
@Composable
private fun CatalogPreview() {
    PreviewSurface {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf("win", "mac", "and", "ps2", "swi", "xb3", "lin").forEach { PlatformChip(platformUi(it)) }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf("ja", "en", "eo").forEach { LanguageChip(languageUi(it)) }
            }
        }
    }
}
