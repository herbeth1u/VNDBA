package org.vndba.data.vncards.remote

import org.vndba.support.vndbclient.FieldSet
import org.vndba.support.vndbclient.fieldSetOf

/** The card of Search and of the four rankings (`API-FLD-1`). It selects no `vns` and no `tags` (`API-CLI-7`). */
internal val RANK_CARD: FieldSet =
    fieldSetOf(
        "id,title,alttitle,olang,image.thumbnail",
        "image.sexual,image.violence",
        "released,rating,votecount,length_minutes,length",
    )
