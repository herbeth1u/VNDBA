package org.vndba.data.release.remote

import org.vndba.support.vndbclient.FieldSet
import org.vndba.support.vndbclient.fieldSetOf

/** What is asked of a release (`API-FLD-1`). It selects neither `vns` nor `tags` of a related entity (`API-CLI-7`). */
internal val RELEASE_DETAILS: FieldSet =
    fieldSetOf(
        "id,title,alttitle,languages.lang,languages.title,languages.latin,languages.mtl,languages.main",
        "platforms,media.medium,media.qty,released,minage,patch,freeware,uncensored,official,has_ero,voiced",
        "resolution,engine,gtin,catalog,notes,vns.id,vns.rtype",
        "producers.id,producers.name,producers.original,producers.developer,producers.publisher",
        "extlinks.url,extlinks.label,extlinks.name,extlinks.id",
        "images.id,images.url,images.dims,images.thumbnail,images.thumbnail_dims,images.sexual,images.violence",
        "images.votecount,images.type,images.photo,images.vn,images.languages",
    )
