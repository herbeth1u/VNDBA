package org.vndba.data.character.remote

import org.vndba.support.vndbclient.FieldSet
import org.vndba.support.vndbclient.fieldSetOf

/** What is asked of a character (`API-FLD-1`). It selects neither `vns` nor `tags` of a related one (`API-CLI-7`). */
internal val CHARACTER_DETAILS: FieldSet =
    fieldSetOf(
        "id,name,original,aliases,description,image.url,image.dims,image.sexual,image.violence",
        "sex,gender,age,birthday,blood_type,height,weight,bust,waist,hips,cup",
        "traits.id,traits.name,traits.group_id,traits.group_name,traits.spoiler,traits.lie,traits.sexual",
        "vns.id,vns.role,vns.spoiler,vns.release.id",
    )
