package org.vndba.data.vnlist

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.core.testing.RecordingErrorReporter
import org.vndba.data.preferences.model.UserPreferences
import org.vndba.data.vnlist.datastore.VNLIST_FILE_NAME
import org.vndba.data.vnlist.datastore.createVnListDataStore
import org.vndba.data.vnlist.model.SortDirection
import org.vndba.data.vnlist.model.VnListCriteria
import org.vndba.data.vnlist.model.VnListSort
import org.vndba.data.vnlist.model.VnListStatus
import org.vndba.data.vnlist.model.VoteSelection
import org.vndba.data.vnlist.model.WishlistGroup
import org.vndba.data.vnlist.model.voteChip
import java.io.File
import java.io.IOException
import java.nio.file.Files

/** The stored sort and filters, on real files (`L7-I3` to `L7-I6`). */
class VnListCriteriaRepositoryTest {
    private val directory = Files.createTempDirectory("vndba-vnlist").toFile()
    private val file = File(directory, VNLIST_FILE_NAME)
    private val reporter = RecordingErrorReporter()
    private val preferences = MutableStateFlow(UserPreferences.Default.copy(resetFiltersAtStartup = false))

    /** A sort and one filter of each group. */
    private val filtered =
        VnListCriteria(
            sort = VnListSort.Rating,
            direction = SortDirection.Descending,
            status = VnListStatus.Finished,
            wishlist = WishlistGroup.Wishlist,
            votes = setOf(VoteSelection.AnyVote, voteChip(8)),
            customLabelIds = setOf(10, 12),
        )
    private val sortOfFiltered = VnListCriteria(sort = VnListSort.Rating, direction = SortDirection.Descending)

    @After
    fun cleanUp() {
        directory.deleteRecursively()
    }

    private fun resetAtStartup(value: Boolean) {
        preferences.value = preferences.value.copy(resetFiltersAtStartup = value)
    }

    /** One life of the app on the file of [directory]. */
    private suspend fun <T> TestScope.withRepository(block: suspend (VnListCriteriaRepository) -> T): T = criteriaLife(directory, preferences, reporter) { block(it.get()) }

    private suspend fun TestScope.save(criteria: VnListCriteria) = withRepository { repository -> repository.update { criteria } }

    private suspend fun TestScope.read(): VnListCriteria = withRepository { it.criteria.first() }

    /** The raw store on the same file, in a life of its own: DataStore allows one store on a file at a time. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun <T> TestScope.withRawStore(block: suspend (DataStore<Preferences>) -> T): T {
        val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler) + SupervisorJob())
        return try {
            block(createVnListDataStore(directory, scope, onCorruption = { throw it }))
        } finally {
            scope.coroutineContext.job.cancelAndJoin()
        }
    }

    private suspend fun TestScope.rawValues(): Map<String, Any> =
        withRawStore { store ->
            store.data
                .first()
                .asMap()
                .mapKeys { (key, _) -> key.name }
        }

    // The one place that repeats the default, in order to check it.
    @Test
    fun withoutAFileTheDefaultApplies() =
        runTest {
            val expected =
                VnListCriteria(
                    sort = VnListSort.Status,
                    direction = SortDirection.Ascending,
                    status = null,
                    wishlist = null,
                    votes = emptySet(),
                    customLabelIds = emptySet(),
                )

            assertEquals(expected, read())
            assertFalse("the read created the file", file.exists())
            assertEquals(emptyList<Throwable>(), reporter.captured)
        }

    @Test
    fun everyChoiceSurvivesARestart() =
        runTest {
            var stored = VnListCriteria.Default

            suspend fun check(
                changed: VnListCriteria,
                expected: VnListCriteria = changed,
            ) {
                // Each value differs from the stored one: an update that does nothing fails here.
                assertFalse("$changed changes nothing", changed == stored)
                save(changed)
                stored = read()
                assertEquals(expected, stored)
            }

            val sorts = VnListSort.entries - VnListSort.TitleOriginal
            assertEquals(8, sorts.size)
            sorts.forEach { check(VnListCriteria(sort = it)) }
            check(VnListCriteria(sort = VnListSort.TitleOriginal), expected = VnListCriteria(sort = VnListSort.TitleRomanized))
            SortDirection.entries.reversed().forEach { check(VnListCriteria(direction = it)) }
            VnListStatus.entries.forEach { check(VnListCriteria(status = it)) }
            WishlistGroup.entries.forEach { check(VnListCriteria(wishlist = it)) }
            val votes = listOf(VoteSelection.AnyVote, VoteSelection.NoVote) + (1..10).map(::voteChip)
            votes.forEach { check(VnListCriteria(votes = setOf(it))) }
            check(VnListCriteria(votes = votes.toSet()))
            listOf(setOf(10), setOf(123), setOf(10, 123)).forEach { check(VnListCriteria(customLabelIds = it)) }
            assertEquals(emptyList<Throwable>(), reporter.captured)
        }

    @Test
    fun theFiltersFollowThePreferenceAtTheStart() =
        runTest {
            save(filtered)
            assertEquals(filtered, read())

            resetAtStartup(true)
            assertEquals(sortOfFiltered, read())

            resetAtStartup(false)
            assertEquals("the file was cleaned", sortOfFiltered, read())
        }

    @Test
    fun theResetRunsOncePerProcess() =
        runTest {
            resetAtStartup(true)

            withRepository { repository ->
                assertEquals(VnListCriteria.Default, repository.criteria.first())
                repository.update { filtered }
                assertEquals(filtered, repository.criteria.first())
            }
            assertEquals("the raw file has the filter", 2, rawValues()["status"])

            assertEquals(sortOfFiltered, read())
        }

    @Test
    fun theFileHoldsTheSixKeysOnly() =
        runTest {
            val chips = (1..10).map(::voteChip)
            save(
                VnListCriteria(
                    sort = VnListSort.ReleaseDate,
                    direction = SortDirection.Descending,
                    status = VnListStatus.Finished,
                    wishlist = WishlistGroup.Blacklist,
                    // The last range is not a chip: it is not written.
                    votes = setOf(VoteSelection.AnyVote, VoteSelection.NoVote) + chips + VoteSelection.Range(15, 25),
                    customLabelIds = setOf(10, 123),
                ),
            )
            assertEquals(
                mapOf(
                    "sort" to "release_date",
                    "direction" to "descending",
                    "status" to 2,
                    "wishlist" to 6,
                    "votes" to setOf("any", "none", "1", "2", "3", "4", "5", "6", "7", "8", "9", "10"),
                    "custom_labels" to setOf("10", "123"),
                ),
                rawValues(),
            )

            val storedSorts =
                mapOf(
                    VnListSort.Id to "id",
                    VnListSort.TitleRomanized to "title",
                    VnListSort.TitleOriginal to "title",
                    VnListSort.ReleaseDate to "release_date",
                    VnListSort.Length to "length",
                    VnListSort.Popularity to "popularity",
                    VnListSort.Rating to "rating",
                    VnListSort.Status to "status",
                    VnListSort.Vote to "vote",
                )
            VnListSort.entries.forEach { sort ->
                save(VnListCriteria(sort = sort))
                assertEquals(mapOf("sort" to storedSorts.getValue(sort), "direction" to "ascending"), rawValues())
            }
        }

    @Test
    fun anUnknownValueIsIgnored() =
        runTest {
            withRawStore { store ->
                store.edit {
                    it[stringPreferencesKey("sort")] = "colour"
                    it[stringPreferencesKey("direction")] = ""
                    it[intPreferencesKey("status")] = 9
                    it[intPreferencesKey("wishlist")] = 1
                    it[stringSetPreferencesKey("votes")] = setOf("8", "11", "x")
                    it[stringSetPreferencesKey("custom_labels")] = setOf("9", "12", "x")
                }
            }

            assertEquals(VnListCriteria.Default.copy(votes = setOf(voteChip(8)), customLabelIds = setOf(12)), read())
            assertEquals(emptyList<Throwable>(), reporter.captured)
        }

    @Test
    fun twoChangesAtOnceAreBothStored() =
        runTest {
            withRepository { repository ->
                coroutineScope {
                    launch { repository.update { it.copy(sort = VnListSort.Vote) } }
                    launch { repository.update { it.copy(status = VnListStatus.Stalled) } }
                }
            }

            assertEquals(VnListCriteria(sort = VnListSort.Vote, status = VnListStatus.Stalled), read())
        }

    @Test
    fun aFailedWriteKeepsTheStoredChoice() =
        runTest {
            assertTrue(file.mkdir())

            for (reset in listOf(false, true)) {
                resetAtStartup(reset)
                withRepository { repository ->
                    assertEquals("reset $reset", VnListCriteria.Default, repository.criteria.first())

                    val failure = runCatching { repository.update { filtered } }.exceptionOrNull()
                    assertTrue("reset $reset: expected IOException, got $failure", failure is IOException)

                    assertEquals("reset $reset", VnListCriteria.Default, repository.criteria.first())
                }
            }
            assertEquals(emptyList<Throwable>(), reporter.captured)
        }

    @Test
    fun aChangeBeforeTheFirstReadComesAfterTheReset() =
        runTest {
            save(filtered)
            resetAtStartup(true)

            withRepository { repository ->
                repository.update { it.copy(sort = VnListSort.Vote) }
                assertEquals(sortOfFiltered.copy(sort = VnListSort.Vote), repository.criteria.first())
            }

            resetAtStartup(false)
            save(filtered)
            resetAtStartup(true)
            withRepository { repository ->
                repository.update { it.copy(status = VnListStatus.Dropped) }
                assertEquals(sortOfFiltered.copy(status = VnListStatus.Dropped), repository.criteria.first())
            }
        }

    @Test
    fun clearListRemovesTheFilters() =
        runTest {
            criteriaLife(directory, preferences, reporter) { koin ->
                val repository = koin.get<VnListCriteriaRepository>()
                repository.update { filtered }
                assertEquals(filtered, repository.criteria.first())

                koin.get<VnListRepository>().clearList()

                assertEquals(sortOfFiltered, repository.criteria.first())
            }
            assertEquals(sortOfFiltered, read())

            save(filtered)
            // Before any collection of `criteria`.
            criteriaLife(directory, preferences, reporter) { it.get<VnListRepository>().clearList() }
            assertEquals(sortOfFiltered, read())
        }
}
