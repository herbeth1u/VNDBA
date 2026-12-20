package org.vndba.data.session

import org.vndba.data.session.model.AuthInfo
import org.vndba.data.session.remote.SessionRemoteDataSource
import org.vndba.data.session.remote.toModel

/** What a feature sees of the session: models only, never a DTO (`L2-I16`). */
class SessionRepository internal constructor(
    private val remote: SessionRemoteDataSource,
) {
    suspend fun fetchAuthInfo(token: String): AuthInfo = remote.fetchAuthInfo(token).toModel()
}
