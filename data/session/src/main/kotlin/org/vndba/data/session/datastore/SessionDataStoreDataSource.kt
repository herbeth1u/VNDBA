package org.vndba.data.session.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** What the file holds when a token is stored. `toString` leaves [token] and [username] out (`SEC-2`). */
internal data class StoredSession(
    val token: String,
    val userId: String,
    val username: String,
    val permissions: Set<String>,
    val expired: Boolean,
) {
    override fun toString(): String = "StoredSession(userId=$userId, expired=$expired)"
}

/** The only class that reads or writes the file of the session (`ARCH-MOD-12`). */
internal class SessionDataStoreDataSource(
    private val store: DataStore<Preferences>,
) {
    /** The stored session, or null when `TOKEN`, `USER_ID` or `USERNAME` is absent. */
    val stored: Flow<StoredSession?> = store.data.map { it.toStoredSession() }

    suspend fun listOwnerId(): String? = store.data.first()[SessionPreferenceKeys.LIST_OWNER_ID]

    /**
     * Writes the six keys in one `edit`. If the encryption throws (`GeneralSecurityException`), the file is not
     * touched.
     */
    suspend fun save(
        token: String,
        userId: String,
        username: String,
        permissions: Set<String>,
    ) {
        store.edit {
            it[SessionPreferenceKeys.TOKEN] = token
            it[SessionPreferenceKeys.USER_ID] = userId
            it[SessionPreferenceKeys.USERNAME] = username
            it[SessionPreferenceKeys.PERMISSIONS] = permissions
            it[SessionPreferenceKeys.EXPIRED] = false
            it[SessionPreferenceKeys.LIST_OWNER_ID] = userId
        }
    }

    /** Writes the two values when the stored `TOKEN` equals [ifToken]; does nothing otherwise. One `edit`. */
    suspend fun updateAccount(
        ifToken: String,
        username: String,
        permissions: Set<String>,
    ) {
        store.edit {
            if (it[SessionPreferenceKeys.TOKEN] == ifToken) {
                it[SessionPreferenceKeys.USERNAME] = username
                it[SessionPreferenceKeys.PERMISSIONS] = permissions
            }
        }
    }

    /**
     * Sets `EXPIRED` to true when the stored `TOKEN` equals [ifToken]; does nothing otherwise. The comparison is inside
     * the `edit`, so a late 401 of a replaced token cannot expire the newer session.
     */
    suspend fun markExpired(ifToken: String) {
        store.edit {
            if (it[SessionPreferenceKeys.TOKEN] == ifToken) it[SessionPreferenceKeys.EXPIRED] = true
        }
    }

    /** Removes every key of the file, `LIST_OWNER_ID` included. One `edit`. */
    suspend fun clear() {
        store.edit { it.clear() }
    }

    private fun Preferences.toStoredSession(): StoredSession? {
        val token = this[SessionPreferenceKeys.TOKEN]
        val userId = this[SessionPreferenceKeys.USER_ID]
        val username = this[SessionPreferenceKeys.USERNAME]
        if (token == null || userId == null || username == null) return null
        return StoredSession(
            token = token,
            userId = userId,
            username = username,
            permissions = this[SessionPreferenceKeys.PERMISSIONS].orEmpty(),
            expired = this[SessionPreferenceKeys.EXPIRED] ?: false,
        )
    }
}
