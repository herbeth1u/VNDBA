package org.vndba.core.logging

import app.cash.turbine.test
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.core.testing.RecordingErrorReporter

/** The effect of a startup reaction (ARCH-STATE-17): before the value, never fatal, never swallowing cancellation. */
@OptIn(ExperimentalCoroutinesApi::class)
class OnEachReportingTest {
    private val errorReporter = RecordingErrorReporter()

    @Test
    fun theEffectCompletesBeforeTheValueGoesDownstream() =
        runTest(UnconfinedTestDispatcher()) {
            val events = mutableListOf<String>()

            flowOf(1, 2)
                .onEachReporting(errorReporter) { events += "effect $it" }
                .collect { events += "value $it" }

            assertEquals(listOf("effect 1", "value 1", "effect 2", "value 2"), events)
        }

    @Test
    fun anEffectThatHasNotCompletedHoldsTheValue() =
        runTest(UnconfinedTestDispatcher()) {
            val release = CompletableDeferred<Unit>()
            val values = mutableListOf<Int>()
            backgroundScope.launch {
                flowOf(1).onEachReporting(errorReporter) { release.await() }.collect { values += it }
            }
            testScheduler.runCurrent()
            assertEquals(emptyList<Int>(), values)

            release.complete(Unit)
            testScheduler.runCurrent()

            assertEquals(listOf(1), values)
        }

    @Test
    fun anEffectThatThrowsIsReportedAndTheNextValueIsProcessed() =
        runTest(UnconfinedTestDispatcher()) {
            val processed = mutableListOf<Int>()

            flowOf(1, 2, 3)
                .onEachReporting(errorReporter) {
                    if (it == 2) error("boom")
                    processed += it
                }.test {
                    assertEquals(1, awaitItem())
                    assertEquals(2, awaitItem())
                    assertEquals(3, awaitItem())
                    awaitComplete()
                }

            assertEquals(listOf(1, 3), processed)
            assertEquals(listOf("boom"), errorReporter.captured.map { it.message })
        }

    @Test
    fun aCancellationExceptionIsNotSwallowedNorReported() =
        runTest(UnconfinedTestDispatcher()) {
            val flow = flowOf(1).onEachReporting(errorReporter) { throw CancellationException("stop") }

            val failure = runCatching { flow.collect {} }.exceptionOrNull()

            assertTrue("expected a CancellationException, got $failure", failure is CancellationException)
            assertTrue(errorReporter.captured.isEmpty())
        }
}
