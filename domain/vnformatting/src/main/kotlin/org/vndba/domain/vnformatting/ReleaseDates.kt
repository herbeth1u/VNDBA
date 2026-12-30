package org.vndba.domain.vnformatting

import org.vndba.domain.designsystem.message.UiText
import org.vndba.support.vndbmodel.Released

/** The year or "TBA". Null for a date that the app does not understand. */
fun Released.yearText(): UiText? =
    when (this) {
        is Released.Unrecognised -> null
        Released.Tba -> UiText.Resource(R.string.vnformatting_release_tba)
        is Released.YearOnly -> UiText.Plain("$year")
        is Released.YearAndMonth -> UiText.Plain("$year")
        is Released.FullDate -> UiText.Plain("$year")
    }
