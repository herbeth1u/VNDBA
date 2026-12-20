package org.vndba.data.stats.remote

import org.vndba.support.vndbclient.VndbApi

internal class StatsRemoteDataSource(
    private val api: VndbApi,
) {
    /** `GET /stats`, no token. */
    suspend fun fetchStats(): StatsDto = api.get<StatsDto>("/stats")
}
