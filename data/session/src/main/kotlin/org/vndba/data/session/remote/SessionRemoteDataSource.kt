package org.vndba.data.session.remote

import org.vndba.support.vndbclient.VndbApi
import org.vndba.support.vndbclient.VndbAuth

internal class SessionRemoteDataSource(
    private val api: VndbApi,
) {
    /** `GET /authinfo` with the token. */
    suspend fun fetchAuthInfo(token: String): AuthInfoDto =
        api.get<AuthInfoDto>("/authinfo", auth = VndbAuth.Token(token))
}
