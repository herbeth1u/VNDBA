package org.vndba.data.session.model

private const val LIST_READ = "listread"
private const val LIST_WRITE = "listwrite"

/** What the token allows. The names of the API are `listread` and `listwrite`; any other name is ignored. */
data class Permissions(
    val listRead: Boolean,
    val listWrite: Boolean,
)

/** The permissions that the API or the session file names. */
internal fun Collection<String>.toPermissions(): Permissions =
    Permissions(listRead = LIST_READ in this, listWrite = LIST_WRITE in this)

/** The names that the session file stores. */
internal fun Permissions.toNames(): Set<String> =
    setOfNotNull(LIST_READ.takeIf { listRead }, LIST_WRITE.takeIf { listWrite })

/** Who the token belongs to and what it allows. [userId] is the `id` of `/authinfo` (for example `u2`). */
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
