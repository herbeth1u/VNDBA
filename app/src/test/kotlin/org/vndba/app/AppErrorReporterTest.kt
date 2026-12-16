package org.vndba.app

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** `android.util.Log` returns default values on the JVM (`isReturnDefaultValues`), so the debug branch can run. */
class AppErrorReporterTest {
    private val failure = IllegalStateException("boom")

    @Test
    fun aReleaseBuildGivesTheErrorToEveryAnalyticsBackend() =
        runTest {
            val first = FakeAnalytics()
            val second = FakeAnalytics()

            AppErrorReporter(FakeAppInfo(isDebug = false), listOf(first, second)).capture(failure)

            assertEquals(listOf<Throwable>(failure), first.captured)
            assertEquals(listOf<Throwable>(failure), second.captured)
        }

    @Test
    fun aDebugBuildDoesNotGiveTheErrorToAnyAnalyticsBackend() =
        runTest {
            val backend = FakeAnalytics()

            AppErrorReporter(FakeAppInfo(isDebug = true), listOf(backend)).capture(failure)

            assertEquals(emptyList<Throwable>(), backend.captured)
        }

    @Test
    fun withNoBackendReportingIsANoOp() =
        runTest {
            AppErrorReporter(FakeAppInfo(isDebug = false), emptyList()).capture(failure)
        }
}
