package org.vndba.app

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.vndba.core.logging.ExpectedFailure
import org.vndba.core.network.NetworkException
import org.vndba.core.testing.FakeAppInfo
import java.io.IOException

/** `android.util.Log` returns default values on the JVM (`isReturnDefaultValues`), so the debug branch can run. */
class AppErrorReporterTest {
    private val failure = IllegalStateException("boom")

    private class FakeExpectedFailure :
        Exception("expected"),
        ExpectedFailure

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

    @Test
    fun anExpectedFailureIsNeverReported() =
        runTest {
            val expected =
                listOf(
                    FakeExpectedFailure(),
                    NetworkException.Offline("GET /x", IOException("down")),
                    NetworkException.Unauthorized("GET /x"),
                    NetworkException.RateLimited("GET /x", null),
                    NetworkException.Server("GET /x", 500),
                )
            // A debug build must not reach `Log.e` either, but `Log` is a stub here, so a release build proves the backend.
            val backend = FakeAnalytics()
            val release = AppErrorReporter(FakeAppInfo(isDebug = false), listOf(backend))
            val debug = AppErrorReporter(FakeAppInfo(isDebug = true), listOf(backend))

            expected.forEach {
                release.capture(it)
                debug.capture(it)
            }

            assertEquals(emptyList<Throwable>(), backend.captured)
        }

    @Test
    fun anUnexpectedFailureIsReportedOnce() =
        runTest {
            val first = FakeAnalytics()
            val second = FakeAnalytics()
            val reporter = AppErrorReporter(FakeAppInfo(isDebug = false), listOf(first, second))
            val malformed = NetworkException.Malformed("GET /x", "JsonDecodingException")

            reporter.capture(malformed)
            reporter.capture(malformed)

            assertEquals(listOf<Throwable>(malformed), first.captured)
            assertEquals(listOf<Throwable>(malformed), second.captured)
        }

    @Test
    fun twoInstancesAreTwoReports() =
        runTest {
            val backend = FakeAnalytics()
            val reporter = AppErrorReporter(FakeAppInfo(isDebug = false), listOf(backend))
            val first = NetworkException.Malformed("GET /x", "JsonDecodingException")
            val second = NetworkException.Malformed("GET /x", "JsonDecodingException")
            val wrapper = IllegalStateException("wrapped", first)

            reporter.capture(first)
            reporter.capture(second)
            reporter.capture(wrapper)

            assertEquals(listOf<Throwable>(first, second, wrapper), backend.captured)
        }

    @Test
    fun anExpectedFailureDoesNotHideALaterUnexpectedOne() =
        runTest {
            val backend = FakeAnalytics()
            val reporter = AppErrorReporter(FakeAppInfo(isDebug = false), listOf(backend))
            val expected = FakeExpectedFailure()

            reporter.capture(expected)
            reporter.capture(failure)
            reporter.capture(expected)

            assertEquals(listOf<Throwable>(failure), backend.captured)
        }

    @Test
    fun aReloadReachesEveryBackend() =
        runTest {
            listOf(true, false).forEach { isDebug ->
                val first = FakeAnalytics()
                val second = FakeAnalytics()

                AppErrorReporter(FakeAppInfo(isDebug = isDebug), listOf(first, second)).reload()

                assertEquals("isDebug $isDebug", listOf(1, 1), listOf(first.reloads, second.reloads))
            }
        }

    @Test
    fun captureIsOnceUnderConcurrency() =
        runTest {
            val backend = FakeAnalytics()
            val reporter = AppErrorReporter(FakeAppInfo(isDebug = false), listOf(backend))

            listOf(async { reporter.capture(failure) }, async { reporter.capture(failure) }).awaitAll()

            assertEquals(listOf<Throwable>(failure), backend.captured)
        }
}
