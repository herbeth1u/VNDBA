package org.vndba.core.logging

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.core.testing.RecordingErrorReporter

/** ARCH-STATE-19: an exception that no coroutine caught is reported and the app does not crash. */
@OptIn(ExperimentalCoroutinesApi::class)
class ErrorReportingExceptionHandlerTest {
    private val errorReporter = RecordingErrorReporter()

    @Test
    fun anUncaughtExceptionIsReportedAndTheScopeStaysAlive() =
        runTest(UnconfinedTestDispatcher()) {
            val scope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher(testScheduler))
            val handler = errorReportingExceptionHandler(errorReporter, scope)

            scope.launch(handler) { error("boom") }

            assertEquals(listOf("boom"), errorReporter.captured.map { it.message })
            assertTrue(scope.isActive)
        }

    @Test
    fun aFlowThatFailsInStateInIsReportedAndKeepsItsLastValue() =
        runTest(UnconfinedTestDispatcher()) {
            val scope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher(testScheduler))
            val handler = errorReportingExceptionHandler(errorReporter, scope)

            val state =
                flow<Int> { error("upstream") }
                    .stateIn(scope + handler, SharingStarted.Eagerly, initialValue = 0)

            assertEquals(listOf("upstream"), errorReporter.captured.map { it.message })
            assertEquals(0, state.value)
        }
}
