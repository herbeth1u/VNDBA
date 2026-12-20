// The models of a module live in the file `<Module>Models.kt` (contracts, 5.6), whatever their number: this module has
// one model today, so the file name does not match it.
@file:Suppress("MatchingDeclarationName")

package org.vndba.data.session.model

/** Who the token belongs to and what it allows (`GET /authinfo`). */
data class AuthInfo(
    val id: String,
    val username: String,
    val permissions: List<String>,
)
