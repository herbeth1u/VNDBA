package org.vndba.support.vndbclient

import io.ktor.client.call.NoTransformationFoundException
import io.ktor.client.call.body
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.setBody
import io.ktor.client.request.url
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.content.TextContent
import io.ktor.serialization.ContentConvertException
import io.ktor.util.reflect.TypeInfo
import io.ktor.util.reflect.typeInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.serializer
import okhttp3.OkHttpClient
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.logging.ExpectedFailure
import org.vndba.core.network.HttpCaller
import org.vndba.core.network.HttpContentEncoding
import org.vndba.core.network.HttpLogging
import org.vndba.core.network.HttpTimeouts
import org.vndba.core.network.MAX_ERROR_BODY_CHARS
import org.vndba.core.network.NetworkException
import org.vndba.core.network.NetworkJson
import org.vndba.core.network.RetryPolicy
import org.vndba.core.network.TokenBucket
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

private const val PAGE_LIMIT_REASON = "PageLimitExceeded"

/** The default of every member of [VndbClientSettings]. */
object VndbClientDefaults {
    const val BUCKET_CAPACITY: Int = 10
    val BUCKET_REFILL_INTERVAL: Duration = 1_600.milliseconds
    const val MAX_RETRIES: Int = 3
    val BACKOFF: List<Duration> = listOf(2.seconds, 4.seconds, 8.seconds)
    val MAX_RETRY_AFTER: Duration = 30.seconds
    const val MAX_PAGES: Int = 500
    const val MAX_RESULTS_PER_PAGE: Int = 100
    const val MAX_FILTER_PREDICATES: Int = 1000
    const val MAX_IDS_IN_OR: Int = 100
    val CONNECT_TIMEOUT: Duration = 10.seconds
    val SOCKET_TIMEOUT: Duration = 10.seconds
    val CALL_TIMEOUT: Duration = 15.seconds
}

/**
 * Every tunable value of the client, in one object, so that telemetry lot T5 can replace the one Koin binding of it
 * with values read from the remote configuration. There is no upper bound on any value (Q3, Q5).
 */
@Suppress("LongParameterList") // The thirteen values of the table `Parameters`, one flag each.
data class VndbClientSettings(
    val bucketCapacity: Int = VndbClientDefaults.BUCKET_CAPACITY,
    val bucketRefillInterval: Duration = VndbClientDefaults.BUCKET_REFILL_INTERVAL,
    val maxRetries: Int = VndbClientDefaults.MAX_RETRIES,
    val backoff: List<Duration> = VndbClientDefaults.BACKOFF,
    val maxRetryAfter: Duration = VndbClientDefaults.MAX_RETRY_AFTER,
    val maxPages: Int = VndbClientDefaults.MAX_PAGES,
    val maxResultsPerPage: Int = VndbClientDefaults.MAX_RESULTS_PER_PAGE,
    val maxFilterPredicates: Int = VndbClientDefaults.MAX_FILTER_PREDICATES,
    val maxIdsInOr: Int = VndbClientDefaults.MAX_IDS_IN_OR,
    val connectTimeout: Duration = VndbClientDefaults.CONNECT_TIMEOUT,
    val socketTimeout: Duration = VndbClientDefaults.SOCKET_TIMEOUT,
    val callTimeout: Duration = VndbClientDefaults.CALL_TIMEOUT,
    val maxErrorBodyChars: Int = MAX_ERROR_BODY_CHARS,
) {
    init {
        require(bucketCapacity >= 1) { "bucketCapacity must be at least 1" }
        require(bucketRefillInterval > Duration.ZERO) { "bucketRefillInterval must be above zero" }
        require(maxRetries >= 0) { "maxRetries must be at least 0" }
        require(backoff.size >= maxRetries && backoff.all { it > Duration.ZERO }) {
            "backoff needs one positive value per retry"
        }
        require(maxRetryAfter >= Duration.ZERO) { "maxRetryAfter must be at least zero" }
        require(maxPages >= 1 && maxResultsPerPage >= 1 && maxFilterPredicates >= 1 && maxIdsInOr >= 1) {
            "maxPages, maxResultsPerPage, maxFilterPredicates and maxIdsInOr must be at least 1"
        }
        require(connectTimeout > Duration.ZERO && socketTimeout > Duration.ZERO) {
            "connectTimeout and socketTimeout must be above zero"
        }
        require(callTimeout >= Duration.ZERO) { "callTimeout must be at least zero (zero means none)" }
        require(maxErrorBodyChars >= 0) { "maxErrorBodyChars must be at least 0" }
    }
}

/**
 * The one entry to the VNDB API. It sends a typed [VndbQuery] or a `GET`, adds the `Authorization` header (the only
 * place that does), decodes the body, reports `Malformed` and `Unknown` errors once and rethrows every error unchanged
 * (`L2-I14`). It never switches dispatcher: the caller runs it on the IO dispatcher (`ARCH-STATE-18`).
 *
 * The four generic entry points take the type argument: `api.pages<UlistEntryDto>(query, auth)`. The three that read a
 * body give its `TypeInfo` to the `ContentNegotiation` plugin, which decodes it (errata E1).
 *
 * Suppressed `TooManyFunctions`: the four entry points, their four `@PublishedApi` bodies and the private steps.
 */
@Suppress("TooManyFunctions")
class VndbApi(
    private val caller: HttpCaller,
    private val config: VndbConfig,
    val settings: VndbClientSettings,
    private val errorReporter: ErrorReporter,
    private val json: Json = NetworkJson,
) {
    /** `POST <baseUrl><endpoint.path>` with the body of [query]. */
    suspend inline fun <reified T> query(
        query: VndbQuery,
        auth: VndbAuth = VndbAuth.Anonymous,
    ): VndbPage<T> = queryWith(query, typeInfo<VndbPage<T>>(), auth)

    /** The first page of [query], then the next while the last one has `more`; at most `settings.maxPages` pages. */
    inline fun <reified T> pages(
        query: VndbQuery,
        auth: VndbAuth = VndbAuth.Anonymous,
    ): Flow<VndbPage<T>> = pagesWith(query, typeInfo<VndbPage<T>>(), auth)

    /** `GET <baseUrl><path>` with [parameters] as query parameters. */
    suspend inline fun <reified T> get(
        path: String,
        parameters: Map<String, String> = emptyMap(),
        auth: VndbAuth = VndbAuth.Anonymous,
    ): T = getWith(path, typeInfo<T>(), parameters, auth)

    /** Decodes one element of a page that [query] returned as a `JsonObject`. */
    suspend inline fun <reified T> decode(
        element: JsonElement,
        endpoint: VndbEndpoint,
    ): T = decodeWith(element, serializer<T>(), endpoint)

    // The bodies. Not callable from another module: they exist only for the inline functions above.

    @PublishedApi
    internal suspend fun <T> queryWith(
        query: VndbQuery,
        pageType: TypeInfo,
        auth: VndbAuth,
    ): VndbPage<T> {
        checkLimits(query)
        return fetchPage(query, pageType, auth)
    }

    @PublishedApi
    internal fun <T> pagesWith(
        query: VndbQuery,
        pageType: TypeInfo,
        auth: VndbAuth,
    ): Flow<VndbPage<T>> {
        checkLimits(query)
        return flow {
            var page = query.page
            var emitted = 0
            while (true) {
                // `emit` is outside the reporting `try`: a failure of the collector is never a network error.
                val result = fetchPage<T>(query.withPage(page), pageType, auth)
                emit(result)
                emitted++
                if (!result.more) return@flow
                if (emitted ==
                    settings.maxPages
                ) {
                    throw reported(malformed(endpointOf(query.endpoint), PAGE_LIMIT_REASON))
                }
                page++
            }
        }
    }

    @PublishedApi
    internal suspend fun <T> getWith(
        path: String,
        type: TypeInfo,
        parameters: Map<String, String>,
        auth: VndbAuth,
    ): T {
        val endpoint = "GET $path"
        return reporting {
            val response =
                caller.execute(endpoint) {
                    method = HttpMethod.Get
                    url(config.baseUrl + path)
                    parameters.forEach { (name, value) -> parameter(name, value) }
                    authorize(auth)
                }
            readBody(endpoint, response, type)
        }
    }

    @PublishedApi
    internal suspend fun <T> decodeWith(
        element: JsonElement,
        serializer: KSerializer<T>,
        endpoint: VndbEndpoint,
    ): T =
        try {
            json.decodeFromJsonElement(serializer, element)
        } catch (failure: SerializationException) {
            throw reported(malformed(endpointOf(endpoint), reasonOf(failure)))
        }

    private fun checkLimits(query: VndbQuery) {
        require(query.results <= settings.maxResultsPerPage) {
            "results must be at most ${settings.maxResultsPerPage}, was ${query.results}"
        }
        require(query.predicateCount <= settings.maxFilterPredicates) {
            "The filter must hold at most ${settings.maxFilterPredicates} predicates, holds ${query.predicateCount}"
        }
    }

    private suspend fun <T> fetchPage(
        query: VndbQuery,
        pageType: TypeInfo,
        auth: VndbAuth,
    ): VndbPage<T> {
        val endpoint = endpointOf(query.endpoint)
        return reporting {
            val response =
                caller.execute(endpoint) {
                    method = HttpMethod.Post
                    url(config.baseUrl + query.endpoint.path)
                    authorize(auth)
                    setBody(TextContent(query.toJson().toString(), ContentType.Application.Json))
                }
            readBody(endpoint, response, pageType)
        }
    }

    private fun HttpRequestBuilder.authorize(auth: VndbAuth) {
        if (auth is VndbAuth.Token) header(HttpHeaders.Authorization, "Token ${auth.value}")
    }

    /** Reads the typed body. The message of a decoding exception is never read: it can hold a part of the body. */
    private suspend fun <T> readBody(
        endpoint: String,
        response: HttpResponse,
        type: TypeInfo,
    ): T =
        try {
            response.body(type)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (io: IOException) {
            throw NetworkException.Offline(endpoint, io)
        } catch (failure: ContentConvertException) {
            throw malformed(endpoint, reasonOf(failure))
        } catch (failure: NoTransformationFoundException) {
            throw malformed(endpoint, reasonOf(failure))
        } catch (failure: SerializationException) {
            throw malformed(endpoint, reasonOf(failure))
        }

    /** Reports a failure that is not an [ExpectedFailure] once, then rethrows the same instance (`ARCH-STATE-20`). */
    private suspend fun <R> reporting(block: suspend () -> R): R =
        try {
            block()
        } catch (failure: NetworkException) {
            throw reported(failure)
        }

    private suspend fun reported(failure: NetworkException): NetworkException {
        if (failure !is ExpectedFailure) {
            errorReporter.capture(failure)
        }
        return failure
    }

    private fun malformed(
        endpoint: String,
        reason: String,
    ): NetworkException.Malformed = NetworkException.Malformed(endpoint, reason)

    private fun endpointOf(endpoint: VndbEndpoint): String = "POST ${endpoint.path}"

    /** The class name of the cause when there is one, otherwise the class name of the failure itself. */
    private fun reasonOf(failure: Throwable): String = (failure.cause ?: failure)::class.simpleName ?: "Unknown"
}

/**
 * Builds the `VndbApi` of the app: one Ktor client on [okHttpClient], one token bucket and one retry policy from
 * [settings] (`API-CLI-2`, `API-CLI-3`, `API-CLI-4`, `API-CLI-6`).
 *
 * Suppressed `LongParameterList`: the signature is fixed by the contract, every value but two has a default.
 */
@Suppress("LongParameterList")
fun createVndbApi(
    okHttpClient: OkHttpClient,
    errorReporter: ErrorReporter,
    config: VndbConfig = VndbConfig(),
    settings: VndbClientSettings = VndbClientSettings(),
    logging: HttpLogging? = null,
    timeSource: TimeSource.WithComparableMarks = TimeSource.Monotonic,
): VndbApi {
    val client =
        org.vndba.core.network.createHttpClient(
            okHttpClient = okHttpClient,
            timeouts = HttpTimeouts(settings.connectTimeout, settings.socketTimeout, settings.callTimeout),
            encodings = setOf(HttpContentEncoding.Gzip),
            logging = logging,
        )
    val caller =
        HttpCaller(
            client = client,
            bucket = TokenBucket(settings.bucketCapacity, settings.bucketRefillInterval, timeSource),
            retryPolicy = RetryPolicy(settings.maxRetries, settings.backoff, settings.maxRetryAfter),
            maxErrorBodyChars = settings.maxErrorBodyChars,
        )
    return VndbApi(caller, config, settings, errorReporter)
}
