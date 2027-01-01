package org.vndba.data.vnlist

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.vndba.data.vnlist.model.ListSyncRecord
import org.vndba.data.vnlist.model.UlistEntry
import org.vndba.data.vnlist.model.UlistLabel
import org.vndba.data.vnlist.model.VnLabel
import org.vndba.data.vnlist.model.VnListCard
import org.vndba.data.vnlist.model.VnListEntry
import org.vndba.support.vndbmodel.VnId

/**
 * The database source of this module (ARCH-MOD-4, ARCH-MOD-12). It takes and returns models, converts them to and from
 * the Room rows, and never sees a DTO (ARCH-DATA-16). Each function calls one DAO function, or the DAO functions of
 * one transaction, and holds no other logic.
 */
@Suppress("TooManyFunctions") // The contracts of lots L3 and L5: one function per read or transaction of the DAO.
internal class VnListDatabaseDataSource(
    private val dao: VnListDao,
) {
    /** Every entry as a card, ordered by id ascending. A cold flow that emits again after every change. */
    fun observeCards(): Flow<List<VnListCard>> = dao.observeCards().map { rows -> rows.map { it.toCard() } }

    /** The entry of the VN [id], or null when it is not in the list. A cold flow that emits again after every write. */
    fun observeEntry(id: VnId): Flow<VnListEntry?> = dao.observeEntry(id.number).map { it?.toModel() }

    /** The entries of the VNs [ids] that are in the list. A cold flow that emits again after every write. */
    fun observeEntries(ids: Set<VnId>): Flow<Map<VnId, VnListEntry>> =
        dao.observeEntries(ids.map { it.number }).map { rows -> rows.associate { VnId(it.vnId) to it.toModel() } }

    /** Every label with its local count, ordered by id ascending. */
    fun observeLabels(): Flow<List<VnLabel>> = dao.observeLabels().map { rows -> rows.map { it.toModel() } }

    /** The number of entries. A cold flow that emits again after every change. */
    fun observeEntryCount(): Flow<Int> = dao.observeEntryCount()

    /** The bookkeeping of the mirror, or null when there is none. A cold flow that emits again after every change. */
    fun observeSyncRecord(): Flow<ListSyncRecord?> = dao.observeSyncRecord().map { it?.toModel() }

    suspend fun syncRecord(): ListSyncRecord? = dao.syncRecord()?.toModel()

    suspend fun saveSyncRecord(record: ListSyncRecord) = dao.upsertSyncRecord(record.toEntity())

    /** Writes the entries and replaces the label links of each. When an id is repeated, the later entry wins. */
    suspend fun saveEntries(entries: List<UlistEntry>) {
        if (entries.isEmpty()) return
        val rows = entries.toRows()
        dao.saveEntries(
            vns = rows.map { it.vn },
            entries = rows.map { it.entry },
            links = rows.flatMap { it.links },
        )
    }

    /** Writes [entries] (they can be empty) and [record] in one transaction. A repeated id: the later entry wins. */
    suspend fun saveRecentEntries(
        entries: List<UlistEntry>,
        record: ListSyncRecord,
    ) {
        val rows = entries.toRows()
        dao.saveRecentEntries(
            vns = rows.map { it.vn },
            entries = rows.map { it.entry },
            links = rows.flatMap { it.links },
            record = record.toEntity(),
        )
    }

    /**
     * Writes [entries], removes the local entries whose id is greater than [after] (null: every id) and at most
     * [through] (null: every id) and that are not in [entries], and writes [record]. One transaction.
     */
    suspend fun saveFullReadPage(
        entries: List<UlistEntry>,
        after: VnId?,
        through: VnId?,
        record: ListSyncRecord,
    ) {
        val rows = entries.toRows()
        dao.saveFullReadPage(
            vns = rows.map { it.vn },
            entries = rows.map { it.entry },
            links = rows.flatMap { it.links },
            afterId = after?.number ?: 0,
            throughId = through?.number ?: Int.MAX_VALUE,
            record = record.toEntity(),
        )
    }

    /** Replaces the whole set of labels. `UlistLabel.count` is ignored. */
    suspend fun saveLabels(labels: List<UlistLabel>) = dao.replaceLabels(labels.map { it.toEntity() })

    suspend fun deleteEntries(ids: Set<VnId>) {
        if (ids.isEmpty()) return
        dao.deleteEntries(ids.map { it.number })
    }

    suspend fun entryIds(): Set<VnId> = dao.entryIds().map(::VnId).toSet()

    suspend fun entryCount(): Int = dao.entryCount()

    suspend fun clear() = dao.clearList()

    /** The rows of each id once: when an id is repeated, the later entry wins. */
    private fun List<UlistEntry>.toRows(): Collection<EntryRows> =
        map { it.toEntities() }.associateBy { it.entry.vnId }.values
}
