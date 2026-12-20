package org.vndba.data.session.remote

import kotlinx.serialization.Serializable

/** The body of `GET /authinfo` (`API-FLD-2`: lenient, an unknown key is ignored). */
@Serializable
internal data class AuthInfoDto(
    val id: String,
    val username: String,
    val permissions: List<String> = emptyList(),
)
