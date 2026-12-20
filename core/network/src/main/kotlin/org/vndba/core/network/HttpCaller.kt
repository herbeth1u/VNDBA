package org.vndba.core.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.HttpTimeoutConfig
import io.ktor.client.plugins.compression.ContentEncoding
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.request
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.delay
import okhttp3.OkHttpClient
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

const val MAX_ERROR_BODY_CHARS: Int = 200

private const val FIRST_SUCCESS = 200
private const val LAST_SUCCESS = 299
private const val FIRST_SERVER_ERROR = 500
private const val LAST_SERVER_ERROR = 599
private val SUCCESS = FIRST_SUCCESS..LAST_SUCCESS
private val SERVER_ERROR = FIRST_SERVER_ERROR..LAST_SERVER_ERROR
private const val UNAUTHORIZED = 401
private const val TOO_MANY_REQUESTS = 429
private val RETRY_AFTER_SECONDS = Regex("[0-9]{1,9}")

/**
 * The Ktor client of the app, on an existing `OkHttpClient` (ADR 0016, ADR 0022). `ContentNegotiation` with
 * [NetworkJson] is always installed; `HttpTimeout`, `ContentEncoding` and `Logging` only when asked. No redirect is
 * followed and a status is never turned into an exception by Ktor (`expectSuccess = false`).
 */
fun createHttpClient(
    okHttpClient: OkHttpClient,
    timeouts: HttpTimeouts? = null,
    encodings: Set<HttpContentEncoding> = emptySet(),
    logging: HttpLogging? = null,
): HttpClient =
    HttpClient(OkHttp) {
        engine { preconfigured = okHttpClient }
        expectSuccess = false
        followRedirects = false
        install(ContentNegotiation) { json(NetworkJson) }
        if (timeouts != null) {
            install(HttpTimeout) {
                connectTimeoutMillis = timeouts.connect.inWholeMilliseconds
                socketTimeoutMillis = timeouts.socket.inWholeMilliseconds
                requestTimeoutMillis =
                    if (timeouts.request == Duration.ZERO) {
                        HttpTimeoutConfig.INFINITE_TIMEOUT_MS
                    } else {
                        timeouts.request.inWholeMilliseconds
                    }
            }
        }
        if (HttpContentEncoding.Gzip in encodings) {
            install(ContentEncoding) { gzip() }
        }
        if (logging != null) {
            install(Logging) {
                level =
                    when (logging.level) {
                        HttpLogLevel.Info -> LogLevel.INFO
                        HttpLogLevel.Headers -> LogLevel.HEADERS
                    }
                logging.sanitizedHeaders.forEach { name -> sanitizeHeader { it.equals(name, ignoreCase = true) } }
                this.logger =
                    object : Logger {
                        override fun log(message: String) = logging.sink.log(message)
                    }
            }
        }
    }

/**
 * Sends a request through the [TokenBucket] and maps every outcome to a response or a [NetworkException]
 * (`API-CLI-4`, `API-CLI-13`). Every attempt, including a retry, takes one token before it is sent (`L2-I2`).
 */
class HttpCaller(
    private val client: HttpClient,
    private val bucket: TokenBucket,
    private val retryPolicy: RetryPolicy,
    private val maxErrorBodyChars: Int = MAX_ERROR_BODY_CHARS,
) {
    init {
        require(maxErrorBodyChars >= 0) { "maxErrorBodyChars must be at least 0, was $maxErrorBodyChars" }
    }

    /** Returns the response for a status from 200 to 299, and throws a [NetworkException] for everything else. */
    suspend fun execute(
        endpoint: String,
        block: HttpRequestBuilder.() -> Unit,
    ): HttpResponse {
        var retries = 0
        while (true) {
            bucket.acquire()
            val response = send(endpoint, block)
            val status = response.status.value
            if (status in SUCCESS) return response
            if (status != TOO_MANY_REQUESTS) throw failure(endpoint, response, status)
            bucket.drain()
            val retryAfter = parseRetryAfter(response.headers[HttpHeaders.RetryAfter])
            if (!canRetry(retries, retryAfter)) throw NetworkException.RateLimited(endpoint, retryAfter)
            delay(retryAfter ?: retryPolicy.backoff[retries])
            retries++
        }
    }

    private fun canRetry(
        retries: Int,
        retryAfter: Duration?,
    ): Boolean = retries < retryPolicy.maxRetries && (retryAfter == null || retryAfter <= retryPolicy.maxRetryAfter)

    // The client can throw any exception: every one of them must leave as one of the six types.
    @Suppress("TooGenericExceptionCaught")
    private suspend fun send(
        endpoint: String,
        block: HttpRequestBuilder.() -> Unit,
    ): HttpResponse =
        try {
            client.request { block() }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (io: IOException) {
            throw NetworkException.Offline(endpoint, io)
        } catch (other: Exception) {
            throw NetworkException.Unknown(endpoint, status = null, body = null, cause = other)
        }

    private suspend fun failure(
        endpoint: String,
        response: HttpResponse,
        status: Int,
    ): NetworkException =
        when (status) {
            UNAUTHORIZED -> NetworkException.Unauthorized(endpoint)
            in SERVER_ERROR -> NetworkException.Server(endpoint, status)
            else -> NetworkException.Unknown(endpoint, status, readBody(endpoint, response))
        }

    /** The first [maxErrorBodyChars] characters of the text, or null when the text cannot be read. */
    @Suppress("TooGenericExceptionCaught", "SwallowedException") // An unreadable text must never hide the status.
    private suspend fun readBody(
        endpoint: String,
        response: HttpResponse,
    ): String? =
        try {
            response.bodyAsText().take(maxErrorBodyChars).dropLastWhile { it.isHighSurrogate() }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (io: IOException) {
            throw NetworkException.Offline(endpoint, io)
        } catch (unreadable: Exception) {
            // For example a `Content-Type` that does not parse: the status alone is reported.
            null
        }

    /** Whole seconds only: an HTTP date, a negative number, a decimal and an empty value are absent. */
    private fun parseRetryAfter(value: String?): Duration? =
        value
            ?.trim()
            ?.takeIf { RETRY_AFTER_SECONDS.matches(it) }
            ?.toLong()
            ?.seconds
}
