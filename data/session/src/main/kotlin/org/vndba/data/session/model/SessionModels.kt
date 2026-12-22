package org.vndba.data.session.model

/** Who the token belongs to and what it allows (`GET /authinfo`). */
data class AuthInfo(
    val id: String,
    val username: String,
    val permissions: List<String>,
)

/** What the token allows. The names of the API are `listread` and `listwrite`; any other name is ignored. */
data class Permissions(
    val listRead: Boolean,
    val listWrite: Boolean,
)

/** Who the token belongs to. [userId] is the `id` of `/authinfo` (for example `u2`). */
data class Account(
    val userId: String,
    val username: String,
    val permissions: Permissions,
)

/** The session as the app sees it. It never holds the token. */
sealed interface Session {
    data object NotConnected : Session

    data class Connected(
        val account: Account,
    ) : Session

    /** The token was rejected during the session (401). The account and the local data are kept. */
    data class Expired(
        val account: Account,
    ) : Session
}
