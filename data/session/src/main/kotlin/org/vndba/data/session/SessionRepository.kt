package org.vndba.data.session

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.vndba.core.common.AppDispatchers
import org.vndba.core.network.NetworkException
import org.vndba.data.session.datastore.SessionDataStoreDataSource
import org.vndba.data.session.datastore.StoredSession
import org.vndba.data.session.model.Account
import org.vndba.data.session.model.AuthInfo
import org.vndba.data.session.model.Permissions
import org.vndba.data.session.model.Session
import org.vndba.data.session.remote.SessionRemoteDataSource
import org.vndba.data.session.remote.toModel

/**
 * What a feature sees of the session: models only, never a DTO (`L2-I16`). The token leaves this class through
 * [withToken] only.
 */
class SessionRepository internal constructor(
    private val remote: SessionRemoteDataSource,
    private val store: SessionDataStoreDataSource,
    private val dispatchers: AppDispatchers,
) {
    /**
     * The session. It emits the stored value, then every change, without repeating a value. It never holds the token
     * and runs on `dispatchers.io`.
     */
    val session: Flow<Session> =
        store.stored
            .map { it?.toSession() ?: Session.NotConnected }
            .distinctUntilChanged()
            .flowOn(dispatchers.io)

    /**
     * `GET /authinfo` with [token]. It stores nothing. A token that is not sendable gives
     * [NetworkException.Unauthorized] without a request.
     */
    suspend fun fetchAuthInfo(token: String): AuthInfo =
        withContext(dispatchers.io) { remote.fetchAuthInfo(token).toModel() }

    /** The `id` of the account whose data is in the local list database, or null. */
    suspend fun listOwnerId(): String? = withContext(dispatchers.io) { store.listOwnerId() }

    /**
     * Stores [token] and the account of [authInfo], with `expired` false, and records `authInfo.id` as the list owner.
     * Only `listread` and `listwrite` are kept from `authInfo.permissions`.
     */
    suspend fun saveSession(
        token: String,
        authInfo: AuthInfo,
    ) = withContext(dispatchers.io) {
        store.save(
            token = token,
            userId = authInfo.id,
            username = authInfo.username,
            permissions = authInfo.permissions.filter { it == LIST_READ || it == LIST_WRITE }.toSet(),
        )
    }

    /** Removes everything that the session stored, the list owner included. */
    suspend fun clearSession() = withContext(dispatchers.io) { store.clear() }

    /**
     * Hands the token to [block] and nothing else. Throws [SessionException.NotConnected] when no session is stored
     * (a file that cannot be decrypted counts as none) and [SessionException.Expired] when the session is expired, in
     * both cases without calling [block]. If [block] throws [NetworkException.Unauthorized], the stored session becomes
     * expired when it still holds the token that was handed out, and the same instance is rethrown.
     */
    suspend fun <T> withToken(block: suspend (token: String) -> T): T =
        withContext(dispatchers.io) {
            val token = usableToken()
            try {
                block(token)
            } catch (e: NetworkException.Unauthorized) {
                store.markExpired(ifToken = token)
                throw e
            }
        }

    private suspend fun usableToken(): String {
        val stored = store.stored.first() ?: throw SessionException.NotConnected()
        if (stored.expired) throw SessionException.Expired()
        return stored.token
    }

    private fun StoredSession.toSession(): Session {
        val account =
            Account(
                userId = userId,
                username = username,
                permissions = Permissions(listRead = LIST_READ in permissions, listWrite = LIST_WRITE in permissions),
            )
        return if (expired) Session.Expired(account) else Session.Connected(account)
    }

    private companion object {
        const val LIST_READ = "listread"
        const val LIST_WRITE = "listwrite"
    }
}
