package org.vndba.data.vndetails.remote

import org.vndba.support.vndbclient.FieldSet
import org.vndba.support.vndbclient.fieldSetOf

// The field sets of the details of a VN (`API-FLD-1`). None selects the `vns` or `tags` of a related entity
// (`API-CLI-7`). Each constant lives here because this module makes the query; no set is shared with another module.
// `VN_SUMMARY` does not select `popularity`, which the app computes from `votecount` (`API-FLD-7`, ADR 0036).

internal val VN_SUMMARY: FieldSet =
    fieldSetOf(
        "title,alttitle,titles.lang,titles.title,titles.latin,titles.official,titles.main,olang",
        "aliases,description,image.id,image.url,image.thumbnail,image.dims,image.thumbnail_dims",
        "image.sexual,image.violence,image.votecount,released,languages,platforms,devstatus",
        "length,length_minutes,length_votes,rating,votecount,average",
        "developers.id,developers.name,developers.original,developers.type",
    )

internal val VN_TAGS: FieldSet = fieldSetOf("tags.id,tags.name,tags.rating,tags.spoiler,tags.lie,tags.category")

internal val VN_SCREENSHOTS: FieldSet =
    fieldSetOf(
        "screenshots.id,screenshots.url,screenshots.thumbnail,screenshots.dims,screenshots.thumbnail_dims",
        "screenshots.sexual,screenshots.violence,screenshots.votecount",
        "screenshots.release.id,screenshots.release.title",
    )

internal val VN_STAFF: FieldSet =
    fieldSetOf(
        "staff.id,staff.aid,staff.eid,staff.name,staff.original,staff.role,staff.note,va.note",
        "va.character.id,va.character.name,va.character.original,va.character.image.url",
        "va.character.image.sexual,va.character.image.violence",
        "va.staff.id,va.staff.aid,va.staff.name,va.staff.original",
    )

internal val VN_RELATIONS: FieldSet =
    fieldSetOf(
        "relations.id,relations.title,relations.alttitle,relations.relation,relations.relation_official",
        "relations.released,relations.rating,relations.olang,relations.devstatus",
        "relations.length,relations.length_minutes",
        "relations.image.thumbnail,relations.image.sexual,relations.image.violence",
    )

internal val VN_LINKS: FieldSet =
    fieldSetOf(
        "extlinks.url,extlinks.label,extlinks.name,extlinks.id",
        "editions.eid,editions.lang,editions.name,editions.official",
    )

/** The six sets above joined with commas, in that order: one `POST /vn` gives the six parts of a VN. */
internal val VN_DETAILS: FieldSet =
    fieldSetOf(
        VN_SUMMARY.value,
        VN_TAGS.value,
        VN_SCREENSHOTS.value,
        VN_STAFF.value,
        VN_RELATIONS.value,
        VN_LINKS.value,
    )

/** What the card of a visual novel of a release shows. */
internal val LINKED_VN: FieldSet =
    fieldSetOf(
        "title,alttitle,released,length,length_minutes",
        "image.id,image.url,image.dims,image.thumbnail,image.thumbnail_dims,image.sexual,image.violence",
        "image.votecount",
    )

/** [LINKED_VN] and the voices of every character: the API cannot select those of one character. */
internal val LINKED_VN_VOICES: FieldSet =
    fieldSetOf(LINKED_VN.value, "va.note,va.character.id,va.staff.name,va.staff.original")
