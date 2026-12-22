package org.vndba.data.session.datastore

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey

internal object SessionPreferenceKeys {
    /** The token. The file is encrypted as a whole, so no value is encrypted again. */
    val TOKEN = stringPreferencesKey("token")
    val USER_ID = stringPreferencesKey("user_id")
    val USERNAME = stringPreferencesKey("username")

    /** A subset of `listread` and `listwrite`. */
    val PERMISSIONS = stringSetPreferencesKey("permissions")

    /** True once a 401 was seen for the stored token. An absent key means false. */
    val EXPIRED = booleanPreferencesKey("expired")

    /**
     * The `id` of the account whose data is in the local list database. It is removed by `clear()`, and lost with the
     * file when the file is replaced.
     */
    val LIST_OWNER_ID = stringPreferencesKey("list_owner_id")
}
