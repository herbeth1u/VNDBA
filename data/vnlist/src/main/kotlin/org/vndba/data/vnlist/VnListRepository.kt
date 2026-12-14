package org.vndba.data.vnlist

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** What the feature sees of the list. It never exposes an entity (ARCH-MOD-4). */
class VnListRepository(
    private val dataSource: VnListDataSource,
) {
    fun observeTitles(): Flow<List<String>> = dataSource.observeVns().map { vns -> vns.map { it.title } }

    suspend fun add(
        id: String,
        title: String,
    ) = dataSource.save(SampleVnEntity(id = id, title = title))
}
