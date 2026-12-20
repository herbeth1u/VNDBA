package org.vndba.support.vndbclient

/** The POST endpoints of 5.0.0 (`/authinfo`, `/stats` and `/ulist_labels` are `GET`s and have no query). */
enum class VndbEndpoint(
    val path: String,
) {
    Vn("/vn"),
    Character("/character"),
    Release("/release"),
    Ulist("/ulist"),
}
