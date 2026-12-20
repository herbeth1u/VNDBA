package org.vndba.data.stats

import org.vndba.data.stats.model.Stats
import org.vndba.data.stats.remote.StatsRemoteDataSource
import org.vndba.data.stats.remote.toModel

/** What a feature sees of the statistics: models only, never a DTO (`L2-I16`). */
class StatsRepository internal constructor(
    private val remote: StatsRemoteDataSource,
) {
    suspend fun fetchStats(): Stats = remote.fetchStats().toModel()
}
