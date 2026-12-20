package org.vndba.data.vnlist.remote

import org.vndba.support.vndbclient.FieldSet
import org.vndba.support.vndbclient.fieldSetOf

/** The list entry with its VN, for the list screen and the first synchronisation (`API-FLD-1`). */
internal val LIST_CARD: FieldSet =
    fieldSetOf(
        "id,added,lastmod,voted,vote,labels.id,labels.label,notes",
        "vn.title,vn.alttitle,vn.titles.lang,vn.titles.title,vn.titles.latin,vn.titles.official,vn.titles.main",
        "vn.olang,vn.image.thumbnail,vn.image.sexual,vn.image.violence,vn.image.dims",
        "vn.released,vn.length,vn.length_minutes,vn.length_votes,vn.rating,vn.votecount",
    )

/** The deletion sweep: the identifier and the last modification of every entry, nothing else. */
internal val LIST_SWEEP: FieldSet = fieldSetOf("id,lastmod")
