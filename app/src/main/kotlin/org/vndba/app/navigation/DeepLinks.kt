package org.vndba.app.navigation

import androidx.navigation3.runtime.NavKey
import org.vndba.feature.vndetails.VnDetailsKey
import org.vndba.support.vndbmodel.VnId

/** One segment on `vndb.org`, with any query and any fragment. Only the scheme and the host ignore the case. */
private val PAGE = Regex("(?i:https?://(?:www\\.)?vndb\\.org)/([^/?#]+)/?(?:[?#].*)?")

/**
 * The page of the app for [link], a whole address, or null when the app has none.
 *
 * It is the only place that knows which addresses of VNDB are pages of the app (ARCH-NAV-15). The intent filter of the
 * manifest claims only addresses that have a key here.
 */
internal fun deepLinkKey(link: String): NavKey? {
    val page = PAGE.matchEntire(link)?.groupValues?.get(1) ?: return null
    return VnId.parse(page)?.let(::VnDetailsKey)
}
