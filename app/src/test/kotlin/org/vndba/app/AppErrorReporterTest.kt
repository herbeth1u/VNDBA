package org.vndba.app

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppErrorReporterTest {
    private val failure = IllegalStateException("boom")

    @Test
    fun aDebugBuildLogsTheErrorLocally() =
        runTest {
            val logged = mutableListOf<Throwable>()

            AppErrorReporter(isDebug = true, logLocally = { logged += it }).capture(failure)

            assertEquals(listOf<Throwable>(failure), logged)
        }

    @Test
    fun anyOtherBuildLogsNothing() =
        runTest {
            val logged = mutableListOf<Throwable>()

            AppErrorReporter(isDebug = false, logLocally = { logged += it }).capture(failure)

            assertTrue(logged.isEmpty())
        }
}
