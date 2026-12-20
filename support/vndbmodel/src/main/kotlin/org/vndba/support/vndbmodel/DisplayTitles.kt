package org.vndba.support.vndbmodel

/** The two titles a screen shows (`API-FLD-3`). */
data class DisplayTitles(
    val romanized: String,
    val original: String,
) {
    companion object {
        /** `API-FLD-3`: romanized is `title`, original is `alttitle` unless it is null or blank, otherwise `title`. */
        fun of(
            title: String,
            alttitle: String?,
        ): DisplayTitles = DisplayTitles(romanized = title, original = alttitle.nullIfBlank() ?: title)
    }
}

/** The text itself, or null when it is null, empty or only whitespace. */
fun String?.nullIfBlank(): String? = this?.takeIf { it.isNotBlank() }
