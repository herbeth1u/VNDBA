package org.vndba.data.session

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.job
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
import java.util.concurrent.ConcurrentHashMap

/**
 * What a feature sees of the session: models only, never a DTO (`L2-I16`). The token leaves this class through
 * [withToken] only.
 */
class SessionRepository internal constructor(
    private val remote: SessionRemoteDataSource,
    private val store: SessionDataStoreDataSource,
    private val dispatchers: AppDispatchers,
) {
    /** Held for the whole of a [withoutOperations], and by [withToken] only while it reads the token. */
    private val guard = Mutex()

    /** The blocks of [withToken] that run now. */
    private val operations: MutableSet<Operation> = ConcurrentHashMap.newKeySet()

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
            permissions = authInfo.knownPermissions(),
        )
    }

    /**
     * `GET /authinfo` with [token], then stores the username and the permissions if [token] is still the stored one.
     * Returns the account that VNDB described. It never changes the token, the user id, `expired` or the list owner.
     */
    suspend fun refreshAccount(token: String): Account =
        withContext(dispatchers.io) {
            val authInfo = remote.fetchAuthInfo(token).toModel()
            val permissions = authInfo.knownPermissions()
            store.updateAccount(ifToken = token, username = authInfo.username, permissions = permissions)
            Account(authInfo.id, authInfo.username, permissions.toPermissions())
        }

    /** Removes everything that the session stored, the list owner included. */
    suspend fun clearSession() = withContext(dispatchers.io) { store.clear() }

    /**
     * Hands the token to [block] and nothing else. Throws [SessionException.NotConnected] when no session is stored
     * (a file that cannot be decrypted counts as none) and [SessionException.Expired] when the session is expired, in
     * both cases without calling [block]. If [block] throws [NetworkException.Unauthorized], the stored session becomes
     * expired when it still holds the token that was handed out, and the same instance is rethrown.
     *
     * Stopped by [withoutOperations], it throws [SessionException.NotConnected].
     */
    suspend fun <T> withToken(block: suspend (token: String) -> T): T =
        withContext(dispatchers.io) {
            var operation: Operation? = null
            try {
                coroutineScope {
                    val own = Operation(coroutineContext.job)
                    operation = own
                    runOperation(own, block)
                }
            } catch (e: CancellationException) {
                // The caller itself is cancelled: that is what it must see, whatever the guard did.
                ensureActive()
                throw if (operation?.stopped == true) SessionException.NotConnected() else e
            }
        }

    /**
     * Runs [block] while no block of [withToken] runs: cancels the ones in progress, waits for their end, then calls
     * [block]. A [withToken] called meanwhile waits for the end of [block], then reads the stored session. One guard
     * runs at a time. A failure of [block] is rethrown, and the guard ends. Never call it from a block of [withToken],
     * nor [withToken] from [block]: each would wait for the other for ever.
     */
    suspend fun <T> withoutOperations(block: suspend () -> T): T =
        withContext(dispatchers.io) {
            guard.withLock {
                val running = operations.toList()
                running.forEach {
                    it.stopped = true
                    it.job.cancel()
                }
                running.forEach { it.job.join() }
                block()
            }
        }

    private suspend fun <T> runOperation(
        operation: Operation,
        block: suspend (token: String) -> T,
    ): T =
        try {
            // Registered under the lock: a guard either sees this operation or makes it wait.
            val token =
                guard.withLock {
                    operations += operation
                    usableToken()
                }
            try {
                block(token)
            } catch (e: NetworkException.Unauthorized) {
                store.markExpired(ifToken = token)
                throw e
            }
        } finally {
            operations -= operation
        }

    private suspend fun usableToken(): String {
        val stored = store.stored.first() ?: throw SessionException.NotConnected()
        if (stored.expired) throw SessionException.Expired()
        return stored.token
    }

    private fun StoredSession.toSession(): Session {
        val account = Account(userId, username, permissions.toPermissions())
        return if (expired) Session.Expired(account) else Session.Connected(account)
    }

    /** One block of [withToken]. [stopped] says that a guard cancelled it, and not its caller. */
    private class Operation(
        val job: Job,
    ) {
        @Volatile
        var stopped = false
    }
}

private const val LIST_READ = "listread"
private const val LIST_WRITE = "listwrite"

private fun AuthInfo.knownPermissions(): Set<String> =
    permissions.filter { it == LIST_READ || it == LIST_WRITE }.toSet()

private fun Set<String>.toPermissions(): Permissions =
    Permissions(listRead = LIST_READ in this, listWrite = LIST_WRITE in this)
