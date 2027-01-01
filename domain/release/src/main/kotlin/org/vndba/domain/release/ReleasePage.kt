package org.vndba.domain.release

import org.vndba.data.release.model.VnRelease
import org.vndba.data.vndetails.model.LinkedVn

/** [visualNovels] is null without a copy of them. */
data class ReleasePage(
    val release: VnRelease,
    val visualNovels: List<LinkedVn>?,
)
