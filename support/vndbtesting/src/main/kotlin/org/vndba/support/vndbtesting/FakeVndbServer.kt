package org.vndba.support.vndbtesting

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.serialization.kotlinx.json.json
import org.koin.core.module.Module
import org.koin.dsl.module
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.network.HttpCaller
import org.vndba.core.network.NetworkJson
import org.vndba.core.network.RetryPolicy
import org.vndba.core.network.TokenBucket
import org.vndba.core.testing.RecordingErrorReporter
import org.vndba.support.vndbclient.VndbApi
import org.vndba.support.vndbclient.VndbClientSettings
import org.vndba.support.vndbclient.VndbConnection
import org.vndba.support.vndbclient.VndbConnector
import kotlin.time.TimeSource

/**
 * VNDB for a unit test. [module] is loaded after the real Koin module, whose network it replaces by a [MockEngine]:
 * Koin then builds the `VndbApi`, and every class above it, from the real definitions (TEST-13).
 */
class FakeVndbServer(
    settings: VndbClientSettings = VndbClientSettings(),
    timeSource: TimeSource.WithComparableMarks = TimeSource.Monotonic,
    /** What Koin gives as `ErrorReporter`. Null: [reporter]. */
    errorReporter: ErrorReporter? = null,
    /** The answer to the next requests. A test can replace it at any time. */
    @Volatile var answer: MockRequestHandler = { error("This test must not send a request") },
) {
    val reporter: RecordingErrorReporter = RecordingErrorReporter()
    val engine: MockEngine = MockEngine { request -> answer(request) }
    val requests: List<HttpRequestData> get() = engine.requestHistory

    val module: Module =
        module {
            single<ErrorReporter> { errorReporter ?: reporter }
            single {
                // The same `ContentNegotiation` as `createHttpClient`.
                val client =
                    HttpClient(engine) {
                        expectSuccess = false
                        followRedirects = false
                        install(ContentNegotiation) { json(NetworkJson) }
                    }
                HttpCaller(
                    client = client,
                    bucket = TokenBucket(settings.bucketCapacity, settings.bucketRefillInterval, timeSource),
                    retryPolicy = RetryPolicy(settings.maxRetries, settings.backoff, settings.maxRetryAfter),
                    maxErrorBodyChars = settings.maxErrorBodyChars,
                )
            }
            // Not `singleOf`: it would ask Koin for the `Json`, which has a default value.
            single { VndbApi(get(), get(), VndbConnector { VndbConnection(settings, get()) }) }
        }
}
