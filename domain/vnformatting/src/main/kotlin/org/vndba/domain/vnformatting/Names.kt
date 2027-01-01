package org.vndba.domain.vnformatting

import org.vndba.data.preferences.model.TitlesLanguage
import org.vndba.support.vndbmodel.nullIfBlank

/**
 * The name of a character, of a person or of a producer in the [language] of the titles, then its other name. The
 * second one is null when they are equal.
 */
fun namesOf(
    name: String?,
    original: String?,
    language: TitlesLanguage,
): Pair<String?, String?> {
    val names = listOfNotNull(name.nullIfBlank(), original.nullIfBlank()).distinct()
    val ordered = if (language == TitlesLanguage.Original) names.reversed() else names
    return ordered.firstOrNull() to ordered.getOrNull(1)
}
