package org.vndba.core.logging

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.core.testing.RecordingErrorReporter

/** ARCH-STATE-25: a failure of a source is a value, it is reported, and the source can be read again. */
@OptIn(ExperimentalCoroutinesApi::class)
class ReadReportingTest {
    private val errorReporter = RecordingErrorReporter()
    private val retries = MutableStateFlow(0)
    private val failure = IllegalStateException("boom")

    private var collections = 0

    /** [attempts] is what the source does at each collection, in order. The last one is repeated. */
    private fun source(vararg attempts: suspend FlowCollector<Int>.() -> Unit): Flow<Int> =
        flow {
            val attempt = attempts[minOf(collections, attempts.lastIndex)]
            collections++
            attempt()
            awaitCancellation()
        }

    @Test
    fun aFailureBeforeAnyValueIsAValue() =
        runTest(UnconfinedTestDispatcher()) {
            val results = mutableListOf<ReadResult<Int>>()
            backgroundScope.launch { source({ throw failure }).readReporting(errorReporter, retries).collect { results += it } }

            assertEquals(listOf(ReadResult<Int>(null, failure)), results)
            assertEquals(listOf<Throwable>(failure), errorReporter.captured)
        }

    @Test
    fun aFailureKeepsTheLastValueAndARetryReadsAgain() =
        runTest(UnconfinedTestDispatcher()) {
            val results = mutableListOf<ReadResult<Int>>()
            val source =
                source(
                    {
                        emit(1)
                        throw failure
                    },
                    { throw failure },
                    { emit(2) },
                )
            backgroundScope.launch { source.readReporting(errorReporter, retries).collect { results += it } }
            assertEquals(listOf(ReadResult(1, null), ReadResult(1, failure)), results)

            retries.value++
            assertEquals("it fails again", ReadResult(1, failure), results.last())
            assertEquals(3, results.size)
            retries.value++
            assertEquals(ReadResult(2, null), results.last())
            assertEquals(2, errorReporter.captured.size)

            retries.value++
            assertEquals("a source that works is not read again", 3, collections)
        }

    /** The app goes to the background for more than the timeout, then the source fails at the return. */
    @Test
    fun theLastValueSurvivesAStopOfTheCollection() =
        runTest(UnconfinedTestDispatcher()) {
            val state =
                source({ emit(1) }, { throw failure })
                    .readReporting(errorReporter, retries)
                    .stateIn(backgroundScope, SharingStarted.WhileSubscribed(5_000), ReadResult(null, null))
            val first = backgroundScope.launch { state.collect {} }
            assertEquals(ReadResult(1, null), state.value)

            first.cancel()
            advanceTimeBy(6_000)
            runCurrent()
            backgroundScope.launch { state.collect {} }
            runCurrent()

            assertEquals(ReadResult(1, failure), state.value)
        }

    @Test
    fun theDefaultIsOnlyForASourceWithoutAValue() =
        runTest(UnconfinedTestDispatcher()) {
            val withoutValue = mutableListOf<Int>()
            backgroundScope.launch { source({ throw failure }).orDefaultReporting(errorReporter, 7).collect { withoutValue += it } }
            assertEquals(listOf(7), withoutValue)

            collections = 0
            val withValue = mutableListOf<Int>()
            val source =
                source({
                    emit(1)
                    throw failure
                })
            backgroundScope.launch { source.orDefaultReporting(errorReporter, 7).collect { withValue += it } }
            assertEquals(listOf(1, 1), withValue)
            assertEquals(2, errorReporter.captured.size)
        }

    @Test
    fun aCancellationAndAnErrorAreNotValues() =
        runTest(UnconfinedTestDispatcher()) {
            for (cause in listOf(CancellationException("stop"), OutOfMemoryError("test"))) {
                val results = mutableListOf<ReadResult<Int>>()
                val thrown =
                    runCatching { source({ throw cause }).readReporting(errorReporter, retries).collect { results += it } }
                        .exceptionOrNull()

                assertEquals(cause::class, checkNotNull(thrown)::class)
                assertTrue(results.isEmpty())
            }
            assertTrue(errorReporter.captured.isEmpty())
        }
}
