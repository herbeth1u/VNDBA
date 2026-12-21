package org.vndba.data.vnlist

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.vndba.data.vnlist.model.UlistEntry
import org.vndba.data.vnlist.model.UlistLabel
import org.vndba.data.vnlist.model.VnLabel
import org.vndba.data.vnlist.model.VnListCard
import org.vndba.support.vndbmodel.VnId
import java.time.Instant

/**
 * The database source of this module (ARCH-MOD-4, ARCH-MOD-12). It takes and returns models, converts them to and from
 * the Room rows, and never sees a DTO (ARCH-DATA-16). Each function calls one DAO function, or the DAO functions of
 * one transaction, and holds no other logic.
 */
internal class VnListDatabaseDataSource(
    private val dao: VnListDao,
) {
    /** Every entry as a card, ordered by id ascending. A cold flow that emits again after every change. */
    fun observeCards(): Flow<List<VnListCard>> = dao.observeCards().map { rows -> rows.map { it.toCard() } }

    /** Every label with its local count, ordered by id ascending. */
    fun observeLabels(): Flow<List<VnLabel>> = dao.observeLabels().map { rows -> rows.map { it.toModel() } }

    /** Writes the entries and replaces the label links of each of them. When an id is repeated, the later entry wins. */
    suspend fun saveEntries(entries: List<UlistEntry>) {
        if (entries.isEmpty()) return
        val rows = entries.map { it.toEntities() }.associateBy { it.entry.vnId }.values
        dao.saveEntries(
            vns = rows.map { it.vn },
            entries = rows.map { it.entry },
            links = rows.flatMap { it.links },
        )
    }

    /** Replaces the whole set of labels. `UlistLabel.count` is ignored. */
    suspend fun saveLabels(labels: List<UlistLabel>) = dao.replaceLabels(labels.map { it.toEntity() })

    suspend fun deleteEntries(ids: Set<VnId>) {
        if (ids.isEmpty()) return
        dao.deleteEntries(ids.map { it.number })
    }

    suspend fun entryIds(): Set<VnId> = dao.entryIds().map(::VnId).toSet()

    suspend fun highestLastmod(): Instant? = dao.highestLastmod()?.let(Instant::ofEpochSecond)

    suspend fun entryCount(): Int = dao.entryCount()

    suspend fun clear() = dao.clearList()
}
