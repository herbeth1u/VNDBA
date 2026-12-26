package org.vndba.support.vndbclient

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.request.HttpRequestData
import kotlinx.coroutines.runBlocking
import org.koin.dsl.koinApplication
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.testing.RecordingErrorReporter
import org.vndba.support.vndbtesting.FakeVndbServer
import kotlin.time.TimeSource

/** The `VndbApi` that Koin builds over a [FakeVndbServer]. */
class TestApi(
    val api: VndbApi,
    val engine: MockEngine,
    val reporter: RecordingErrorReporter,
) {
    val requests: List<HttpRequestData> get() = engine.requestHistory
}

/** A test can call it several times: each call has its own application, closed before the function returns (`TEST-10`). */
fun testApi(
    settings: VndbClientSettings = VndbClientSettings(),
    timeSource: TimeSource.WithComparableMarks = TimeSource.Monotonic,
    reporter: RecordingErrorReporter = RecordingErrorReporter(),
    errorReporter: ErrorReporter = reporter,
    handler: MockRequestHandler,
): TestApi {
    val server = FakeVndbServer(settings, timeSource, errorReporter, handler)
    val application =
        koinApplication {
            modules(vndbClientModule)
            modules(server.module)
        }
    val api = application.koin.get<VndbApi>()
    // The first use connects, and the connector asks Koin for the `HttpCaller`: it must be done before the end.
    runBlocking { api.settings() }
    application.close()
    return TestApi(api, server.engine, reporter)
}

const val EMPTY_PAGE: String = """{"results":[],"more":false}"""

val SAMPLE_FIELDS: FieldSet = FieldSet("id,title")
