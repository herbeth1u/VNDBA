package org.vndba.data.vnlist

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.data.vnlist.model.SortDirection
import org.vndba.data.vnlist.model.TextFilter
import org.vndba.data.vnlist.model.VnListCard
import org.vndba.data.vnlist.model.VnListCriteria
import org.vndba.data.vnlist.model.VnListSort
import org.vndba.data.vnlist.model.applyCriteria
import org.vndba.data.vnlist.model.filterByText

/**
 * M1 to M4 of lot L3 (`docs/specs/L3/tests.md#measurements`): 30 warm-up runs, then 100 measured runs, on the JVM, with
 * synthetic data. The median and the p95 are printed; the assertion is the threshold, at least five times the p95 of
 * the prototype. The figures are JVM figures and not emulator figures.
 */
class VnListPerformanceTest {
    private val database = inMemoryListDatabase()

    @After
    fun tearDown() {
        database.close()
    }

    private class Stats(
        val medianMs: Double,
        val p95Ms: Double,
    )

    private fun stats(samplesNs: List<Long>): Stats {
        val sorted = samplesNs.sorted()
        return Stats(
            medianMs = sorted[sorted.size / 2] / NS_PER_MS,
            p95Ms = sorted[(sorted.size * P95_PERCENT / PERCENT_BASE).coerceAtMost(sorted.size - 1)] / NS_PER_MS,
        )
    }

    private fun report(
        name: String,
        stats: Stats,
        thresholdMs: Double,
    ) {
        println("%s: median %.3f ms, p95 %.3f ms, threshold %.0f ms (JVM, indicative)".format(name, stats.medianMs, stats.p95Ms, thresholdMs))
        assertTrue("$name p95 ${stats.p95Ms} ms is above $thresholdMs ms", stats.p95Ms <= thresholdMs)
    }

    /** Runs [block] [WARM_UP_RUNS] times unmeasured, then [MEASURED_RUNS] times, and returns the time of each run. */
    private fun measure(block: () -> Unit): List<Long> {
        repeat(WARM_UP_RUNS) { block() }
        return List(MEASURED_RUNS) {
            val start = System.nanoTime()
            block()
            System.nanoTime() - start
        }
    }

    private fun rows(): List<VnListRow> = syntheticEntries(CARD_COUNT).map { entry -> entry.toEntities().toRow() }

    private fun EntryRows.toRow() =
        VnListRow(
            id = vn.id,
            title = vn.title,
            alttitle = vn.alttitle,
            olang = vn.olang,
            imageThumbnail = vn.imageThumbnail,
            imageWidth = vn.imageWidth,
            imageHeight = vn.imageHeight,
            imageSexual = vn.imageSexual,
            imageViolence = vn.imageViolence,
            released = vn.released,
            length = vn.length,
            lengthMinutes = vn.lengthMinutes,
            lengthVotes = vn.lengthVotes,
            rating = vn.rating,
            votecount = vn.votecount,
            vote = entry.vote,
            voted = entry.voted,
            added = entry.added,
            lastmod = entry.lastmod,
            notes = entry.notes,
            labelIds = links.joinToString(",") { it.labelId.toString() }.ifEmpty { null },
        )

    @Test
    fun mapping3000Rows() {
        val rows = rows()

        val stats = stats(measure { rows.map { it.toCard() } })

        report("M1 map 3,000 rows to cards", stats, M1_THRESHOLD_MS)
    }

    @Test
    fun applyCriteria3000Cards() {
        val cards: List<VnListCard> = rows().map { it.toCard() }
        val states = VnListSort.entries.flatMap { sort -> SortDirection.entries.map { VnListCriteria(sort = sort, direction = it) } }

        // One sample per sort state, pooled: 18 samples per run.
        val samples = mutableListOf<Long>()
        repeat(WARM_UP_RUNS) { states.forEach { cards.applyCriteria(it) } }
        repeat(MEASURED_RUNS) {
            for (state in states) {
                val start = System.nanoTime()
                cards.applyCriteria(state)
                samples += System.nanoTime() - start
            }
        }

        report("M2 applyCriteria on 3,000 cards", stats(samples), M2_THRESHOLD_MS)
    }

    @Test
    fun filterByText3000Cards() {
        val cards = rows().map { it.toCard() }
        val filter = TextFilter.of("ka")
        assertTrue("the query must match some cards", cards.filterByText(filter).isNotEmpty())

        val stats = stats(measure { cards.filterByText(filter) })

        report("M3 filterByText on 3,000 cards", stats, M3_THRESHOLD_MS)
    }

    @Test
    fun firstEmission3000Entries() =
        runBlocking {
            val repository = VnListRepository(silentRemote(), VnListDatabaseDataSource(database.vnListDao()), TestAppDispatchers(Dispatchers.Default))
            repository.saveEntries(syntheticEntries(CARD_COUNT))

            repeat(WARM_UP_RUNS) { repository.observeCards().first() }
            val samples =
                List(MEASURED_RUNS) {
                    val start = System.nanoTime()
                    val cards = repository.observeCards().first()
                    val elapsed = System.nanoTime() - start
                    assertTrue(cards.size == CARD_COUNT)
                    elapsed
                }

            report("M4 first emission of observeCards for 3,000 entries", stats(samples), M4_THRESHOLD_MS)
        }

    private companion object {
        const val CARD_COUNT = 3_000
        const val WARM_UP_RUNS = 30
        const val MEASURED_RUNS = 100
        const val NS_PER_MS = 1_000_000.0
        const val P95_PERCENT = 95
        const val PERCENT_BASE = 100
        const val M1_THRESHOLD_MS = 20.0
        const val M2_THRESHOLD_MS = 15.0
        const val M3_THRESHOLD_MS = 5.0
        const val M4_THRESHOLD_MS = 100.0
    }
}
