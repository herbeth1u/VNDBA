package org.vndba.data.session.remote

import org.vndba.core.network.NetworkException
import org.vndba.support.vndbclient.VndbApi
import org.vndba.support.vndbclient.VndbAuth

internal class SessionRemoteDataSource(
    private val api: VndbApi,
) {
    /**
     * `GET /authinfo` with the token. A token that a header cannot carry is refused here, as VNDB refuses an unknown
     * one.
     */
    suspend fun fetchAuthInfo(token: String): AuthInfoDto {
        if (!VndbAuth.Token.isSendable(token)) throw NetworkException.Unauthorized("GET /authinfo")
        return api.get<AuthInfoDto>("/authinfo", auth = VndbAuth.Token(token))
    }
}
