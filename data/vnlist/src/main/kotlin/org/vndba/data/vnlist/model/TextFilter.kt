package org.vndba.data.vnlist.model

import java.text.Normalizer
import java.util.Locale

/** First and last code of the combining diacritical marks, both included. The kana marks (U+3099) are outside. */
private const val DIACRITIC_FIRST = 0x0300
private const val DIACRITIC_LAST = 0x036F

/** The text typed in the filter field, trimmed and normalised. An empty filter keeps every card. */
class TextFilter private constructor(
    internal val query: String,
) {
    val isEmpty: Boolean get() = query.isEmpty()

    companion object {
        fun of(text: String): TextFilter = TextFilter(normaliseKey(text.trim()))
    }
}

/**
 * Keeps the cards whose title key or alternate key contains the query, in the order of the receiver. The two keys are
 * tested separately, so a query never matches across the end of the title and the start of the alternate title. An
 * empty filter returns the receiver itself.
 */
fun List<VnListCard>.filterByText(filter: TextFilter): List<VnListCard> =
    if (filter.isEmpty) {
        this
    } else {
        filter { card -> card.titleKey.contains(filter.query) || card.alternateKey?.contains(filter.query) == true }
    }

/**
 * NFD, then every character of `0x0300..0x036F` removed, then NFC, then lower case with `Locale.ROOT`. The
 * normalisation of the whole lot, so a query and a key are always compared in the same form.
 */
internal fun normaliseKey(text: String): String {
    val decomposed = Normalizer.normalize(text, Normalizer.Form.NFD)
    val stripped = decomposed.filterNot { it.code in DIACRITIC_FIRST..DIACRITIC_LAST }
    return Normalizer.normalize(stripped, Normalizer.Form.NFC).lowercase(Locale.ROOT)
}
