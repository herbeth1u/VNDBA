package org.vndba.data.vnlist

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.data.vnlist.model.ListSyncRecord
import org.vndba.data.vnlist.model.VnListSyncFailure
import org.vndba.support.vndbmodel.VnId

private const val NOW = 1_800_000_000L

/** The decisions of the synchronisation (`L5-I7`, `L5-I8`). */
class VnListSyncPlanTest {
    private val complete = ListSyncRecord("u1", listRead = true, watermark = 1, fullReadAt = NOW, syncedAt = NOW)

    private fun fresh(
        record: ListSyncRecord = complete,
        canReadPrivate: Boolean = true,
        lastFailure: VnListSyncFailure? = null,
    ) = isFresh(record, canReadPrivate, lastFailure, NOW)

    @Test
    fun theBoundsOfFreshness() {
        val expected = mapOf(-1L to false, 0L to true, 299L to true, 300L to false)
        assertEquals(expected, expected.mapValues { (age, _) -> fresh(complete.copy(syncedAt = NOW - age)) })

        // Each other condition, broken alone.
        assertTrue(fresh())
        assertFalse(fresh(complete.copy(syncedAt = null)))
        assertFalse(fresh(complete.copy(fullReadStartedAt = NOW)))
        assertFalse(fresh(complete.copy(listRead = false)))
        assertFalse(fresh(canReadPrivate = false))
        VnListSyncFailure.entries.forEach { assertFalse("$it", fresh(lastFailure = it)) }
    }

    /** One combination of the inputs. An age is in seconds, and null when the instant is not set. */
    private data class Case(
        val manual: Boolean,
        val samePermission: Boolean,
        val isComplete: Boolean,
        val readAge: Long?,
        val startedAge: Long?,
    ) {
        fun plan(): FullReadPlan {
            val record =
                ListSyncRecord(
                    ownerId = "u1",
                    listRead = true,
                    watermark = 1,
                    fullReadStartedAt = startedAge?.let { NOW - it },
                    fullReadCursor = VnId(100),
                    fullReadAt = readAge?.let { NOW - it },
                    syncedAt = if (isComplete) NOW else null,
                )
            return planFullRead(record, canReadPrivate = samePermission, manual = manual, now = NOW)
        }

        /** The table "The full read plan" of the behaviour of lot L5, row by row: the first match wins. */
        fun expected(): FullReadPlan {
            val recent = setOf(0L, 86_399L)
            return when {
                !manual && startedAge == null && samePermission && readAge in recent -> FullReadPlan.Skip
                startedAge != null && samePermission && !isComplete -> FullReadPlan.Resume(VnId(100))
                startedAge in recent && samePermission && !manual -> FullReadPlan.Resume(VnId(100))
                else -> FullReadPlan.Restart
            }
        }
    }

    @Test
    fun everyCaseOfTheFullReadPlan() {
        val ages = listOf(null, -1L, 0L, 86_399L, 86_400L)
        val booleans = listOf(false, true)
        val cases =
            booleans.flatMap { manual ->
                booleans.flatMap { samePermission ->
                    booleans.flatMap { isComplete ->
                        ages.flatMap { readAge -> ages.map { Case(manual, samePermission, isComplete, readAge, startedAge = it) } }
                    }
                }
            }

        cases.forEach { assertEquals("$it", it.expected(), it.plan()) }

        // Counted by hand. Skip: 2 ages, complete or not. Resume: 4 ages of the start x 5 of the read x 2 triggers when
        // the list is incomplete, and 2 x 5 for an automatic run when it is complete.
        assertEquals(
            mapOf(FullReadPlan.Skip to 4, FullReadPlan.Resume(VnId(100)) to 50, FullReadPlan.Restart to 146),
            cases.groupingBy { it.plan() }.eachCount(),
        )
    }

    @Test
    fun aReadThatSavedNoPageResumesFromTheStart() {
        val record = ListSyncRecord("u1", listRead = true, fullReadStartedAt = NOW)

        assertEquals(FullReadPlan.Resume(null), planFullRead(record, canReadPrivate = true, manual = false, now = NOW))
    }
}
