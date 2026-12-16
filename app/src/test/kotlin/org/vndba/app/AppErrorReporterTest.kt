package org.vndba.app

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Only a release build is tested here: the debug branch calls `android.util.Log`, which does not exist on the JVM
 * (it is one line, checked on the emulator).
 */
class AppErrorReporterTest {
    private val failure = IllegalStateException("boom")

    @Test
    fun everyAnalyticsBackendReceivesTheError() =
        runTest {
            val first = FakeAnalytics()
            val second = FakeAnalytics()

            AppErrorReporter(FakeAppInfo(isDebug = false), listOf(first, second)).capture(failure)

            assertEquals(listOf<Throwable>(failure), first.captured)
            assertEquals(listOf<Throwable>(failure), second.captured)
        }

    @Test
    fun withNoBackendReportingIsANoOp() =
        runTest {
            AppErrorReporter(FakeAppInfo(isDebug = false), emptyList()).capture(failure)
        }
}
