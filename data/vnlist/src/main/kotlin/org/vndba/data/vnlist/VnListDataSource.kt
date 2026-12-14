package org.vndba.data.vnlist

import kotlinx.coroutines.flow.Flow

/** The one source of this module: the local database (ARCH-MOD-4). */
class VnListDataSource(
    private val dao: VnListDao,
) {
    fun observeVns(): Flow<List<SampleVnEntity>> = dao.observeVns()

    suspend fun save(vn: SampleVnEntity) = dao.insertVns(listOf(vn))
}
