# Lot L2 - Contracts
Purpose: define exactly what lot L2 consumes and what it exposes, so that later lots depend on these names and on nothing else.
Status: draft, last reviewed 2026-12-16

## Consumes
| Source lot | Contract used | Where it is defined |
|---|---|---|
| L0 | The convention plugins `vndba.jvm.library` and `vndba.quality`, the version catalog, the task `checkModuleGraph`, the Konsist rules of `:app` | [L0](../L0.md) |
| LA | `ErrorReporter` of `:core:logging`: `suspend fun capture(throwable: Throwable)`, never throws. L2 adds the marker `ExpectedFailure` (block 8) | [LA](../LA.md) |
| LA | `AppInfo` of `:core:info`: L2 adds `versionName` (block 2 below) | [LA](../LA.md) |
| LA | `AppDispatchers` of `:core:common`: not used by L2; the caller of a suspend function owns the dispatcher | [ADR 0021](../../decisions/0021-flows-run-on-io-and-uncaught-exceptions-are-reported.md) |
| ADR 0016 | One `OkHttpClient` per library, built by one factory of `:core:network` | [ADR 0016](../../decisions/0016-one-okhttpclient-per-library.md) |

## Exposes
Every block gives the module, the file path from the repository root, the exact code, then the guarantees. Visibility is public unless the code says `internal` or `private`. Imports are written in the code only when the name is not obvious. A property that is not in the code does not exist.

### 1. Generic HTTP client: `:core:network`
Package `org.vndba.core.network`. Directory `core/network/src/main/kotlin/org/vndba/core/network/`. The module is a pure JVM module (`vndba.jvm.library`). It contains no type, package segment or file named after VN, VNDB or VNDBA (`ARCH-DEP-3`).

File `OkHttpClientFactory.kt`.
```kotlin
fun createOkHttpClient(
    userAgent: String? = null,
    connectTimeout: Duration = 10.seconds,
    readTimeout: Duration = 10.seconds,
    writeTimeout: Duration = 10.seconds,
    callTimeout: Duration = 15.seconds,
    connectionSpecs: List<ConnectionSpec> = listOf(ConnectionSpec.MODERN_TLS),
    cache: Cache? = null,
    interceptors: List<Interceptor> = emptyList(),
): OkHttpClient
```
Guarantees:
1. `connectTimeout`, `readTimeout` and `writeTimeout` must be greater than `Duration.ZERO`, and `callTimeout` must be at least `Duration.ZERO` (zero means no call timeout); otherwise the function throws `IllegalArgumentException`.
2. With the default `connectionSpecs`, a request to an `http://` URL fails with an `IOException` before any byte is sent (`SEC-3`).
3. When `userAgent` is not null, every request carries the header `User-Agent` with that value, and any value set earlier is replaced. When it is null the factory sets nothing.
4. No redirect is followed: `followRedirects(false)` and `followSslRedirects(false)`.
5. No logging interceptor and no `Authorization` header is ever added (`API-CLI-12`, `SEC-2`).
6. The factory sets no `Accept-Encoding` header and installs no compression interceptor. A client without the `ContentEncoding` plugin (Coil, PostHog) keeps the transparent gzip of OkHttp; a client with the plugin gets `Accept-Encoding: gzip` from it first, which turns the gzip of OkHttp off, so exactly one layer decodes (`API-CLI-6`).
7. The user-agent interceptor runs first, then `interceptors` in list order, all as application interceptors. `retryOnConnectionFailure` keeps its default `true`.

File `TokenBucket.kt`.
```kotlin
class TokenBucket(
    val capacity: Int,
    val refillInterval: Duration,
    timeSource: TimeSource.WithComparableMarks = TimeSource.Monotonic,
    initialTokens: Int = capacity,
) {
    suspend fun acquire()
    fun drain()
}
```
Guarantees:
1. The constructor throws `IllegalArgumentException` unless `capacity >= 1`, `refillInterval > Duration.ZERO` and `initialTokens` is in `0..capacity`.
2. `acquire()` returns at once while a token is available, and otherwise suspends with `delay` until its reserved time. Waiters are served in the order of their calls. The algorithm is in [behaviour](behaviour.md#token-bucket).
3. In any window of length `W`, at most `capacity + floor(W / refillInterval)` calls of `acquire()` return (`L2-I2`).
4. `acquire()` that is cancelled while it waits gives its token back and rethrows the cancellation.
5. `drain()` removes every available token and keeps a debt that already exists. It never suspends.
6. The class has private state and one private function, `refill()`. It is not part of the contract: no other class calls it and it has no test of its own, because `acquire()` and `drain()` call it first and every test of the class goes through them. Its exact code is in [behaviour](behaviour.md#token-bucket).

File `RetryPolicy.kt`.
```kotlin
class RetryPolicy(
    val maxRetries: Int,
    val backoff: List<Duration>,
    val maxRetryAfter: Duration,
) {
    init {
        require(maxRetries >= 0)
        require(backoff.size >= maxRetries)
        require(backoff.all { it > Duration.ZERO })
        require(maxRetryAfter >= Duration.ZERO)
    }
}
```

File `NetworkException.kt`.
```kotlin
sealed class NetworkException(
    val endpoint: String,
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause) {
    class Offline(endpoint: String, cause: Throwable) :
        NetworkException(endpoint, "No connection for $endpoint", cause), ExpectedFailure

    class Unauthorized(endpoint: String) :
        NetworkException(endpoint, "Unauthorized (401) for $endpoint"), ExpectedFailure

    class RateLimited(endpoint: String, val retryAfter: Duration?) :
        NetworkException(endpoint, "Rate limited (429) for $endpoint"), ExpectedFailure

    class Server(endpoint: String, val status: Int) :
        NetworkException(endpoint, "Server error ($status) for $endpoint"), ExpectedFailure

    class Malformed(endpoint: String, val reason: String) :
        NetworkException(endpoint, "Malformed response from $endpoint: $reason")

    class Unknown(endpoint: String, val status: Int?, val body: String?, cause: Throwable? = null) :
        NetworkException(
            endpoint,
            if (status == null) "Unexpected failure for $endpoint" else "Unexpected status $status for $endpoint: ${body.orEmpty()}",
            cause,
        )
}
```
Guarantees:
1. `endpoint` is the HTTP method, one space, and the path without its query: `POST /ulist`, `GET /ulist_labels`.
2. These are the six error types of `API-CLI-13`. No other `Throwable` leaves a call of `HttpCaller` or `VndbApi`, except `CancellationException`, which is never wrapped (`L2-I4`).
3. `Malformed` has no `cause`: its `reason` is the simple class name of the decoding exception and never a part of the response body (`L2-I12`). Amended by ADR 0032: `detail` holds the message of the decoder.
4. `Unknown.body` is at most `maxErrorBodyChars` characters of `HttpCaller` (200 by default, `MAX_ERROR_BODY_CHARS`), cut from the start of the text of the response.
5. No message, property or `toString` holds the `Authorization` header or the token (`L2-I1`). Amended by lot LT (erratum E2): the `detail` of a `Malformed` can name the `Accept` header, which is always `application/json`.
6. `Offline`, `Unauthorized`, `RateLimited` and `Server` implement `ExpectedFailure` of `:core:logging`; `Malformed` and `Unknown` do not (`L2-I17`). `:core:network` declares `api(projects.core.logging)` for it (errata E8).

File `HttpClientOptions.kt`.
```kotlin
/** `request` is the timeout of one whole request; `Duration.ZERO` means none. `connect` and `socket` are above zero. */
class HttpTimeouts(val connect: Duration, val socket: Duration, val request: Duration)

enum class HttpContentEncoding { Gzip }

/** No `Body` and no `All`: a body is never logged. */
enum class HttpLogLevel { Info, Headers }

fun interface HttpLogSink { fun log(message: String) }

class HttpLogging(val level: HttpLogLevel, val sanitizedHeaders: Set<String>, val sink: HttpLogSink)
```
Guarantees:
1. `HttpTimeouts` throws `IllegalArgumentException` when `connect` or `socket` is not above `Duration.ZERO`, or `request` is below `Duration.ZERO`.
2. The types name no VNDB word (`ARCH-DEP-3`). `HttpLogLevel` has two values so that no code of the app can ask for a body log (`API-CLI-12`).

File `HttpCaller.kt`.
```kotlin
const val MAX_ERROR_BODY_CHARS: Int = 200

fun createHttpClient(
    okHttpClient: OkHttpClient,
    timeouts: HttpTimeouts? = null,
    encodings: Set<HttpContentEncoding> = emptySet(),
    logging: HttpLogging? = null,
): HttpClient

class HttpCaller(
    private val client: HttpClient,
    private val bucket: TokenBucket,
    private val retryPolicy: RetryPolicy,
    private val maxErrorBodyChars: Int = MAX_ERROR_BODY_CHARS,   // at least 0
) {
    suspend fun execute(endpoint: String, block: HttpRequestBuilder.() -> Unit): HttpResponse
}
```
Guarantees:
1. `createHttpClient` returns `HttpClient(OkHttp)` with `engine { preconfigured = okHttpClient }`, `expectSuccess = false` and `followRedirects = false`, and always installs `ContentNegotiation` with `json(NetworkJson)` (errata E1). It installs `HttpTimeout` when `timeouts` is not null (`connectTimeoutMillis = connect`, `socketTimeoutMillis = socket`, `requestTimeoutMillis = request`, or no request timeout when `request` is zero), `ContentEncoding` with `gzip()` when `encodings` holds `Gzip`, and `Logging` when `logging` is not null (the level `INFO` or `HEADERS`, `sanitizeHeader` for every name of `sanitizedHeaders` compared without case, and a `Logger` that calls the sink). It installs nothing else. A timeout error is an `IOException`.
2. `execute` returns the response only for a status from 200 to 299. Every other outcome is a `NetworkException` of the table in [behaviour](behaviour.md#error-mapping).
3. Every attempt, including a retry, takes one token from the bucket before it is sent.

File `NetworkJson.kt`.
```kotlin
val NetworkJson: Json =
    Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
        encodeDefaults = false
    }
```
`NetworkJson` is the one `Json` configuration of every DTO of the app (`API-FLD-2`).

### 2. Application information: `:core:info`
File `core/info/src/main/kotlin/org/vndba/core/info/AppInfo.kt`, changed.
```kotlin
interface AppInfo {
    val isDebug: Boolean

    /** The `versionName` of the running application, for example `5.0.0`. Never blank. */
    val versionName: String
}
```
`:app` implements it in `app/src/main/kotlin/org/vndba/app/AndroidAppInfo.kt` from `PackageManager` (`getPackageInfo(packageName, PackageInfoFlags.of(0))` on API 33 and above, the `Int` overload below); a null or blank value gives `"unknown"`. The test double `FakeAppInfo` of `app/src/test/kotlin/org/vndba/app/TestDoubles.kt` gets `override val versionName: String = "5.0.0"` as a constructor parameter after `isDebug`.

### 3. VNDB vocabulary: `:support:vndbmodel`
Package `org.vndba.support.vndbmodel`. Directory `support/vndbmodel/src/main/kotlin/org/vndba/support/vndbmodel/`. Pure JVM module; it depends on `kotlinx-serialization-json` only (declared with `api`) and applies the plugin `kotlin.serialization`.

File `VnId.kt`.
```kotlin
@Serializable(with = VnIdSerializer::class)
@JvmInline
value class VnId(val number: Int) {
    init { require(number >= 1) }

    override fun toString(): String = "v$number"

    companion object {
        /** `v17` gives `VnId(17)`. Anything else, including `V17`, `v0`, `v017`, `17` and a number over `Int.MAX_VALUE`, gives null. */
        fun parse(value: String): VnId?
    }
}

object VnIdSerializer : KSerializer<VnId>   // a JSON string `v<number>`; an invalid string throws SerializationException
```

File `Released.kt`.
```kotlin
sealed interface Released {
    data object Tba : Released
    data class YearOnly(val year: Int) : Released
    data class YearAndMonth(val year: Int, val month: Int) : Released
    data class FullDate(val year: Int, val month: Int, val day: Int) : Released
    data class Unrecognised(val raw: String) : Released

    companion object {
        /** null for a null or blank input; the five states of `API-PIT-3` otherwise. Never throws. */
        fun parse(raw: String?): Released?
    }
}
```

File `DisplayTitles.kt`.
```kotlin
data class DisplayTitles(val romanized: String, val original: String) {
    companion object {
        /** `API-FLD-3`: romanized is `title`, original is `alttitle` unless it is null or blank, otherwise `title`. */
        fun of(title: String, alttitle: String?): DisplayTitles
    }
}

fun String?.nullIfBlank(): String?
```

File `ReleasedFilterValue.kt`. It lives here, and not in `:support:vndbclient`, because a Repository of `:data:vncards` takes it as a parameter and a feature must be able to name it (see [5](#5-data-modules) and `L2-I15`).
```kotlin
sealed interface ReleasedFilterValue {
    /** `YYYY`, `YYYY-MM` or `YYYY-MM-DD`, valid by `Released.parse` and not `TBA`. */
    class OfDate(val value: String) : ReleasedFilterValue {
        init { require(Released.parse(value).let { it is Released.YearOnly || it is Released.YearAndMonth || it is Released.FullDate }) }
    }
    data object Today : ReleasedFilterValue
    data object Unknown : ReleasedFilterValue
}
```

File `Dtos.kt`.
```kotlin
@Serializable
data class ImageDto(
    val id: String? = null,
    val url: String? = null,
    val thumbnail: String? = null,
    val dims: List<Int>? = null,
    @SerialName("thumbnail_dims") val thumbnailDims: List<Int>? = null,
    val sexual: Double? = null,
    val violence: Double? = null,
    val votecount: Int? = null,
)

@Serializable
data class TitleDto(
    val lang: String,
    val title: String,
    val latin: String? = null,
    val official: Boolean = false,
    val main: Boolean = false,
)
```
`ImageDto` is the one nested image shape of every field set: each set fills the members it selects and leaves the others null (`API-PIT-5`: the image itself is nullable where it is used).

File `Models.kt`: the agnostic models that the `:data` modules build from the DTOs. They carry no serialization annotation (`L2-I16`).
```kotlin
data class Page<T>(val items: List<T>, val hasMore: Boolean)

data class ImageSize(val width: Int, val height: Int)

data class VnImage(
    val id: String?, val url: String?, val thumbnail: String?,
    val size: ImageSize?, val thumbnailSize: ImageSize?,
    val sexual: Double?, val violence: Double?, val votecount: Int?,
)

data class VnTitle(val lang: String, val title: String, val latin: String?, val official: Boolean, val main: Boolean)

/** `ImageDto.dims` and `thumbnail_dims`: null unless the list has exactly two elements. */
fun sizeOf(dims: List<Int>?): ImageSize?

fun ImageDto.toModel(): VnImage      // dims -> size, thumbnailDims -> thumbnailSize through sizeOf; other members unchanged
fun TitleDto.toModel(): VnTitle      // latin through nullIfBlank; other members unchanged
```

### 4. VNDB protocol: `:support:vndbclient`
Package `org.vndba.support.vndbclient`. Directory `support/vndbclient/src/main/kotlin/org/vndba/support/vndbclient/`. Pure JVM module. It depends on `:core:network`, `:core:logging`, `:core:info` and `:support:vndbmodel` (all with `api`, because their types are in its signatures), `koin-core`, `kotlinx-serialization-json` and `kotlinx-coroutines-core`.

File `VndbConfig.kt`, `VndbAuth.kt`, `FieldSet.kt`, `VndbEndpoint.kt`.
```kotlin
data class VndbConfig(val baseUrl: String = "https://api.vndb.org/kana") {
    init { require(baseUrl.isNotBlank() && !baseUrl.endsWith("/")) }
}

sealed interface VndbAuth {
    data object Anonymous : VndbAuth

    /** The token must be non-blank and hold no whitespace (no header injection). */
    class Token(val value: String) : VndbAuth {
        init { require(value.isNotBlank() && value.none { it.isWhitespace() }) }
        override fun toString(): String = "VndbAuth.Token(***)"
    }
}

@JvmInline
value class FieldSet(val value: String) {
    /** A comma-separated list of dotted names: no blank, no whitespace, no empty name. */
    init {
        require(value.isNotEmpty() && value.none { it.isWhitespace() } && value.split(',').none { it.isEmpty() })
    }
}

fun fieldSetOf(vararg parts: String): FieldSet = FieldSet(parts.joinToString(","))

enum class VndbEndpoint(val path: String) {
    Vn("/vn"),
    Character("/character"),
    Release("/release"),
    Ulist("/ulist"),
}
```

File `VndbOperators.kt`.
```kotlin
enum class EqualityOperator(val symbol: String) { Equal("="), NotEqual("!=") }

enum class OrderingOperator(val symbol: String) {
    Equal("="), NotEqual("!="), GreaterOrEqual(">="), Greater(">"), LessOrEqual("<="), Less("<")
}

```
`ReleasedFilterValue` is defined in `:support:vndbmodel` ([3](#3-vndb-vocabulary-supportvndbmodel)); `ReleasedFilter` below imports it from there.

File `VndbSort.kt`: the sort keys of `Filters and sorting`, without the deprecated `popularity` (`API-PIT-19`).
```kotlin
enum class VnSort(val key: String) {
    Id("id"), Title("title"), Released("released"), Rating("rating"), VoteCount("votecount"), SearchRank("searchrank")
}
enum class UlistSort(val key: String) {
    Id("id"), Title("title"), Released("released"), Rating("rating"), VoteCount("votecount"), Voted("voted"),
    Vote("vote"), Added("added"), LastMod("lastmod"), Started("started"), Finished("finished"), SearchRank("searchrank")
}
enum class ReleaseSort(val key: String) { Id("id"), Title("title"), Released("released"), SearchRank("searchrank") }
enum class CharacterSort(val key: String) { Id("id"), Name("name"), SearchRank("searchrank") }
```

File `VndbFilter.kt`. A filter is a closed type: the typed builder of `API-FLT-1`. There is no operator to negate a filter (`API-PIT-21`).
```kotlin
sealed class VndbFilter {
    /** The endpoints on which the filter is accepted (the verified tables of `API-FLT-2`). */
    abstract val endpoints: Set<VndbEndpoint>
    internal abstract val predicateCount: Int
    internal abstract fun toJson(): JsonElement
}

class IdFilter(val id: VnId) : VndbFilter()                                        // Vn
class SearchFilter(val text: String) : VndbFilter()                                // Vn, Ulist; text not blank
class LanguageFilter(val code: String) : VndbFilter()                              // Vn, Ulist; code not blank and not "zh"
class OriginalLanguageFilter(val code: String) : VndbFilter()                      // Vn; same rule
class PlatformFilter(val code: String) : VndbFilter()                              // Vn; code not blank
class TagFilter(val tagId: String, val maxSpoiler: Int = 0, val minLevel: Double = 0.0) : VndbFilter() // Vn
class LengthFilter(val operator: EqualityOperator, val category: Int) : VndbFilter()        // Vn, Ulist; 1..5
class ReleasedFilter(val operator: OrderingOperator, val value: ReleasedFilterValue) : VndbFilter() // Vn
class RatingFilter(val operator: OrderingOperator, val value: Int) : VndbFilter()           // Vn, Ulist; 10..100
class VoteCountFilter(val operator: OrderingOperator, val value: Int) : VndbFilter()        // Vn; at least 0
class DevStatusFilter(val operator: EqualityOperator, val value: Int) : VndbFilter()        // Vn; 0..2
class LabelFilter(val labelId: Int, val operator: EqualityOperator = EqualityOperator.Equal) : VndbFilter() // Ulist; at least 0
class VnOfFilter(val id: VnId) : VndbFilter()                                      // Character, Release
class AndFilter(val operands: List<VndbFilter>) : VndbFilter()                     // at least 2 operands
class OrFilter(val operands: List<VndbFilter>) : VndbFilter()                      // at least 2 operands

fun anyOfIds(ids: List<VnId>, maxIds: Int = VndbClientDefaults.MAX_IDS_IN_OR): VndbFilter
```
Guarantees:
1. A constructor that receives a value outside the stated range throws `IllegalArgumentException`. `TagFilter` needs `tagId` of the form `g` and digits, `maxSpoiler` in `0..2` and `minLevel` in `0.0..3.0`.
2. `AndFilter` and `OrFilter` throw `IllegalArgumentException` for fewer than 2 operands, and when the intersection of the `endpoints` of the operands is empty. Their `endpoints` is that intersection.
3. `anyOfIds` returns `IdFilter` for one id, `OrFilter` of `IdFilter` for 2 to `maxIds` ids, and throws `IllegalArgumentException` for no id or more than `maxIds` (`API-CLI-9`). `maxIds` must be at least 1. A caller passes `VndbApi.settings.maxIdsInOr`.
4. The JSON of each filter is in [behaviour](behaviour.md#filter-json).

File `VndbQuery.kt`.
```kotlin
class VndbQuery internal constructor(
    val endpoint: VndbEndpoint,
    val fields: FieldSet,
    val filters: VndbFilter?,
    val sortKey: String,
    val reverse: Boolean,
    val results: Int,
    val page: Int,
) {
    fun withPage(page: Int): VndbQuery
    fun toJson(): JsonObject
}

fun vnQuery(
    fields: FieldSet, filters: VndbFilter? = null, sort: VnSort = VnSort.Id,
    reverse: Boolean = false, results: Int = 10, page: Int = 1,
): VndbQuery

fun ulistQuery(
    fields: FieldSet, filters: VndbFilter? = null, sort: UlistSort = UlistSort.Id,
    reverse: Boolean = false, results: Int = 10, page: Int = 1,
): VndbQuery

fun releaseQuery(
    fields: FieldSet, filters: VndbFilter? = null, sort: ReleaseSort = ReleaseSort.Id,
    reverse: Boolean = false, results: Int = 10, page: Int = 1,
): VndbQuery

fun characterQuery(
    fields: FieldSet, filters: VndbFilter? = null, sort: CharacterSort = CharacterSort.Id,
    reverse: Boolean = false, results: Int = 10, page: Int = 1,
): VndbQuery
```
Guarantees: a query that the API rejects cannot be built or sent (`L2-I6`). The factories and `withPage` throw `IllegalArgumentException` when: `results` is below 1; `page` is below 1; the filter does not accept the endpoint; the sort is `SearchRank` and the filter is not a `SearchFilter`, or an `AndFilter` whose operands hold exactly one `SearchFilter` at its top level (`API-PIT-17`). The two numeric limits are not in the factories because they are settings (`VndbClientSettings`): `VndbApi.query` and `VndbApi.pages` throw `IllegalArgumentException`, before any request and without reporting, when `results` is above `settings.maxResultsPerPage` or the filter holds more than `settings.maxFilterPredicates` predicates (the count is in [behaviour](behaviour.md#filter-json)).

File `VndbPage.kt`.
```kotlin
@Serializable
data class VndbPage<T>(
    val results: List<T> = emptyList(),
    val more: Boolean = false,
    val count: Int? = null,
)

/** `Page(results.map(transform), more)`. Used by the Repositories. */
fun <D, M> VndbPage<D>.toPage(transform: (D) -> M): Page<M>
```

File `VndbApi.kt`.
```kotlin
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
        require(bucketCapacity >= 1)
        require(bucketRefillInterval > Duration.ZERO)
        require(maxRetries >= 0)
        require(backoff.size >= maxRetries && backoff.all { it > Duration.ZERO })
        require(maxRetryAfter >= Duration.ZERO)
        require(maxPages >= 1 && maxResultsPerPage >= 1 && maxFilterPredicates >= 1 && maxIdsInOr >= 1)
        require(connectTimeout > Duration.ZERO && socketTimeout > Duration.ZERO)
        require(callTimeout >= Duration.ZERO)
        require(maxErrorBodyChars >= 0)
    }
}

class VndbApi(
    private val caller: HttpCaller,
    private val config: VndbConfig,
    val settings: VndbClientSettings,
    private val errorReporter: ErrorReporter,
    private val json: Json = NetworkJson, // used by `decode` only (errata E1)
) {
    // The four generic entry points take the type argument: `api.pages<UlistEntryDto>(query, auth)`.
    // The three that read a body give its `TypeInfo` to the `ContentNegotiation` plugin, which decodes it.
    suspend inline fun <reified T> query(query: VndbQuery, auth: VndbAuth = VndbAuth.Anonymous): VndbPage<T> =
        queryWith(query, typeInfo<VndbPage<T>>(), auth)

    inline fun <reified T> pages(query: VndbQuery, auth: VndbAuth = VndbAuth.Anonymous): Flow<VndbPage<T>> =
        pagesWith(query, typeInfo<VndbPage<T>>(), auth)

    suspend inline fun <reified T> get(
        path: String, parameters: Map<String, String> = emptyMap(), auth: VndbAuth = VndbAuth.Anonymous,
    ): T = getWith(path, typeInfo<T>(), parameters, auth)

    suspend inline fun <reified T> decode(element: JsonElement, endpoint: VndbEndpoint): T =
        decodeWith(element, serializer<T>(), endpoint)

    // The bodies. Not callable from another module: they exist only for the inline functions above.
    // `TypeInfo` is `io.ktor.util.reflect.TypeInfo`, reachable through `api(projects.core.network)`.
    @PublishedApi internal suspend fun <T> queryWith(query: VndbQuery, pageType: TypeInfo, auth: VndbAuth): VndbPage<T>
    @PublishedApi internal fun <T> pagesWith(query: VndbQuery, pageType: TypeInfo, auth: VndbAuth): Flow<VndbPage<T>>
    @PublishedApi internal suspend fun <T> getWith(path: String, type: TypeInfo, parameters: Map<String, String>, auth: VndbAuth): T
    @PublishedApi internal suspend fun <T> decodeWith(element: JsonElement, serializer: KSerializer<T>, endpoint: VndbEndpoint): T
}

fun createVndbApi(
    okHttpClient: OkHttpClient,
    errorReporter: ErrorReporter,
    config: VndbConfig = VndbConfig(),
    settings: VndbClientSettings = VndbClientSettings(),
    logging: HttpLogging? = null,
    timeSource: TimeSource.WithComparableMarks = TimeSource.Monotonic,
): VndbApi
```
Guarantees:
1. `query` sends `POST <baseUrl><endpoint.path>` with the body `query.toJson()`; `get` sends `GET <baseUrl><path>` with the query parameters in `parameters`; `decode` decodes one element of a page that `query` returned with `JsonObject.serializer()`.
2. The header `Authorization: Token <value>` is sent if and only if `auth` is a `VndbAuth.Token`. No other module writes that header (`L2-I5`).
3. `pages` emits the first page of the query, then the next page while the last one has `more == true`, and stops after `settings.maxPages` pages with a `Malformed` error (`L2-I11`).
4. A failure is reported to `ErrorReporter` only when it is not an `ExpectedFailure` (today `Malformed` or `Unknown`), once per failed call, and is then rethrown unchanged (`L2-I14`).
5. `VndbApi` never switches dispatcher: the caller runs it on the IO dispatcher (`ARCH-STATE-18`).
6. `createVndbApi` builds `HttpCaller(createHttpClient(okHttpClient, HttpTimeouts(settings.connectTimeout, settings.socketTimeout, settings.callTimeout), setOf(HttpContentEncoding.Gzip), logging), TokenBucket(settings.bucketCapacity, settings.bucketRefillInterval, timeSource), RetryPolicy(settings.maxRetries, settings.backoff, settings.maxRetryAfter), settings.maxErrorBodyChars)`.
7. The four inline functions are the only generic entry points, and a DataSource always has a concrete type to give. No public function takes a `KSerializer` or a `TypeInfo`. The four `*With` members are `@PublishedApi internal`, so no other module can call them. `queryWith`, `pagesWith` and `getWith` read the body with `response.body<T>(type)`, which makes the plugin decode it with `NetworkJson`; `decodeWith` calls `json.decodeFromJsonElement(serializer, element)`.
8. `VndbClientSettings` is a plain Kotlin object: it holds no Android type and is read once when `createVndbApi` is called. Changing a value takes a new `VndbApi`, hence a new process start with the Koin binding of [Parameters](behaviour.md#parameters).
9. The `Malformed` rule of [behaviour](behaviour.md#error-mapping) applies to the three body reads and to `decodeWith`: the `reason` is a class name, never a message. Amended by ADR 0032: `detail` holds the message of the decoder.

File `VndbClientModule.kt`.
```kotlin
const val VNDB_OKHTTP_CLIENT: String = "vndb"

val vndbClientModule: Module =
    module {
        single { VndbConfig() }
        single { VndbClientSettings() }
        single(named(VNDB_OKHTTP_CLIENT)) {
            val settings = get<VndbClientSettings>()
            // The timeouts of `settings` are carried by the Ktor plugin; the call timeout of the client is zero (none).
            createOkHttpClient(
                userAgent = "VNDBA/${get<AppInfo>().versionName}",
                callTimeout = Duration.ZERO,
            )
        }
        single {
            createVndbApi(
                okHttpClient = get(named(VNDB_OKHTTP_CLIENT)),
                errorReporter = get(),
                config = get(),
                settings = get(),
                logging = get<AppInfo>().takeIf { it.isDebug }?.let {
                    HttpLogging(HttpLogLevel.Headers, setOf("Authorization"), get<HttpLogSink>())
                },
            )
        }
    }
```
Telemetry lot T5 replaces the binding `single { VndbClientSettings() }` by one that reads the remote configuration; how it does so without blocking startup is the first open point of the [README](README.md#open-points).
The `User-Agent` is `VNDBA/` followed by `versionName` and nothing else (`API-OVR-8`), for example `VNDBA/5.0.0`.

### 5. Data modules
Each module is a pure JVM module (`vndba.jvm.library`) with the plugin `kotlin.serialization` and these dependencies: `api(projects.support.vndbmodel)` (its types are in the public signatures, and a consumer of the module reaches it through this `api`, the only way an `:app`, `:feature` or `:domain` module reaches a `:support` module: `ARCH-DEP-10` as amended by step 1), `api(libs.kotlinx.coroutines.core)` (`Flow` is in public signatures), `implementation(projects.support.vndbclient)` (never `api`: no consumer sees `VndbApi`, a filter or a query), `implementation(libs.kotlinx.serialization.json)` and `implementation(libs.koin.core)`. Each Koin module is public, declares `singleOf` for its RemoteDataSource and Repository (for `:data:vnlist`, `singleOf(::VnListRepository)` already exists and its constructor changes), and `includes(vndbClientModule)`.

Visibility and packages, valid for the whole of section 5 although the code blocks omit the keyword:
- Every `*Dto` class, every field-set constant, every mapping function and every `*RemoteDataSource` is `internal`, in the directory `remote/` and the package `<module package>.remote`. A DTO never leaves its module.
- Every model of [5.6](#56-models-mapping-and-repositories) is public, in the package `<module package>.model`. A model has no serialization annotation.
- Every Repository is public, in the module package, with an `internal` constructor (its parameter is internal). A Repository returns models and `Page<T>` only, and takes plain Kotlin types and the types of `:support:vndbmodel` (`String`, `Int`, `VnId`, `ReleasedFilterValue`) only. This is `L2-I16`.
- The types of `:support:vndbmodel` (`VnId`, `Released`, `DisplayTitles`, `Page`, `VnImage`, `VnTitle`, `ImageSize`, `ReleasedFilterValue`) are the shared vocabulary of the application. A feature uses them without declaring a dependency, through the `api` of the `:data` module it already depends on. No type of `:support:vndbclient` appears in a public signature of a `:data` module.

#### 5.1 `:data:session`
Package `org.vndba.data.session`, directory `data/session/src/main/kotlin/org/vndba/data/session/`.
```kotlin
// remote/AuthInfoDto.kt
@Serializable
data class AuthInfoDto(val id: String, val username: String, val permissions: List<String> = emptyList())

// remote/SessionRemoteDataSource.kt
class SessionRemoteDataSource(private val api: VndbApi) {
    /** `GET /authinfo` with the token. */
    suspend fun fetchAuthInfo(token: String): AuthInfoDto
}

// SessionRepository.kt
class SessionRepository internal constructor(private val remote: SessionRemoteDataSource) {
    suspend fun fetchAuthInfo(token: String): AuthInfo = remote.fetchAuthInfo(token).toModel()
}

// SessionDataModule.kt
val sessionDataModule: Module
```

#### 5.2 `:data:stats`
Package `org.vndba.data.stats`, directory `data/stats/src/main/kotlin/org/vndba/data/stats/`.
```kotlin
// remote/StatsDto.kt
@Serializable
data class StatsDto(
    val vn: Int? = null, val chars: Int? = null, val producers: Int? = null, val releases: Int? = null,
    val staff: Int? = null, val tags: Int? = null, val traits: Int? = null,
)

// remote/StatsRemoteDataSource.kt
class StatsRemoteDataSource(private val api: VndbApi) {
    /** `GET /stats`, no token. */
    suspend fun fetchStats(): StatsDto
}

// StatsRepository.kt
class StatsRepository internal constructor(private val remote: StatsRemoteDataSource) {
    suspend fun fetchStats(): Stats = remote.fetchStats().toModel()
}

// StatsDataModule.kt
val statsDataModule: Module
```

#### 5.3 `:data:vnlist` (existing module, remote part added)
Package `org.vndba.data.vnlist.remote`, directory `data/vnlist/src/main/kotlin/org/vndba/data/vnlist/remote/`. `VnListRepository.kt` is rewritten: the placeholder (`observeTitles`, `add`, and its constructor on `VnListDataSource`) is deleted, and the class below takes its place under the same name. The placeholder Room classes (`VnListDataSource`, `VnListDao`, the sample entities) are not changed: lot L3 replaces them, and `VnListDataSource` keeps the module valid for `ARCH-MOD-4` until then. `vnListDataModule` keeps its lines for `VnListDataSource` and `VnListRepository` and gains `singleOf(::VnListRemoteDataSource)` and `includes(vndbClientModule)`. The Room code of L3 and the synchronisation of L5 are not part of L2; L3 gives `VnListRepository` its local source.
```kotlin
// remote/UlistFieldSets.kt
val LIST_CARD: FieldSet    // value in the table of field sets below
val LIST_SWEEP: FieldSet

// remote/UlistDtos.kt
@Serializable
data class UlistLabelsDto(val labels: List<UlistLabelDto> = emptyList())

@Serializable
data class UlistLabelDto(
    val id: Int,
    @SerialName("private") val isPrivate: Boolean = false,
    val label: String,
    val count: Int? = null,
)

@Serializable
data class UlistEntryDto(
    val id: VnId,
    val added: Long,
    val lastmod: Long,
    val voted: Long? = null,
    val vote: Int? = null,
    val notes: String? = null,
    val labels: List<UlistEntryLabelDto> = emptyList(),
    val vn: UlistVnDto,
)

@Serializable
data class UlistEntryLabelDto(val id: Int, val label: String? = null)

@Serializable
data class UlistVnDto(
    val title: String,
    val alttitle: String? = null,
    val titles: List<TitleDto> = emptyList(),
    val olang: String? = null,
    val image: ImageDto? = null,
    val released: String? = null,
    val length: Int? = null,
    @SerialName("length_minutes") val lengthMinutes: Int? = null,
    @SerialName("length_votes") val lengthVotes: Int? = null,
    val rating: Double? = null,
    val votecount: Int? = null,
)

@Serializable
data class UlistSweepDto(val id: VnId, val lastmod: Long)

// remote/VnListRemoteDataSource.kt
class VnListRemoteDataSource(private val api: VndbApi) {
    /** `GET /ulist_labels?fields=count`. */
    suspend fun fetchLabels(token: String): UlistLabelsDto   // the Repository returns its `labels` as `List<UlistLabel>`

    /** `LIST_CARD`, sort `id` ascending, 100 results per page (first synchronisation). */
    fun entryPages(token: String): Flow<VndbPage<UlistEntryDto>>

    /** `LIST_CARD`, sort `lastmod` descending, 100 results per page (incremental synchronisation). */
    fun recentEntryPages(token: String): Flow<VndbPage<UlistEntryDto>>

    /** `LIST_SWEEP`, sort `id` ascending, 100 results per page (deletion sweep). */
    fun sweepPages(token: String): Flow<VndbPage<UlistSweepDto>>
}
```
```kotlin
// VnListRepository.kt (package org.vndba.data.vnlist), replaces the whole file of the placeholder
class VnListRepository internal constructor(private val remote: VnListRemoteDataSource) {
    suspend fun fetchLabels(token: String): List<UlistLabel>
    fun entryPages(token: String): Flow<Page<UlistEntry>>
    fun recentEntryPages(token: String): Flow<Page<UlistEntry>>
    fun sweepPages(token: String): Flow<Page<UlistSweepEntry>>
}
```
Guarantees: the three page flows read every page until `more` is false and never stop early: the stop at a lower `lastmod` is the work of lot L5. Each emitted `Page` is the mapping of one `VndbPage`, in the same order.

#### 5.4 `:data:vncards`
Package `org.vndba.data.vncards`, directory `data/vncards/src/main/kotlin/org/vndba/data/vncards/`. One module for the cards of Search and of the four rankings, because both use `RANK_CARD`.
```kotlin
// remote/VnCardFieldSets.kt
val RANK_CARD: FieldSet

// remote/VnCardDto.kt
@Serializable
data class VnCardDto(
    val id: VnId,
    val title: String,
    val alttitle: String? = null,
    val olang: String? = null,
    val image: ImageDto? = null,
    val released: String? = null,
    val rating: Double? = null,
    val votecount: Int? = null,
    @SerialName("length_minutes") val lengthMinutes: Int? = null,
    val length: Int? = null,
)

// remote/VnCardsRemoteDataSource.kt
class VnCardsRemoteDataSource(private val api: VndbApi) {
    /** `["search","=",text]`, sort `searchrank`, 20 results per page. */
    suspend fun search(text: String, page: Int = 1): VndbPage<VnCardDto>

    /** No filter, sort `rating` descending, 25 results per page. */
    suspend fun top(page: Int = 1): VndbPage<VnCardDto>

    /** No filter, sort `votecount` descending, 25 results per page. */
    suspend fun mostVoted(page: Int = 1): VndbPage<VnCardDto>

    /** No filter, sort `id` descending, 25 results per page. */
    suspend fun newlyAdded(page: Int = 1): VndbPage<VnCardDto>

    /** `["released","<=",until]`, sort `released` descending, 25 results per page. */
    suspend fun newlyReleased(until: ReleasedFilterValue, page: Int = 1): VndbPage<VnCardDto>
}

// VnCardsRepository.kt
class VnCardsRepository internal constructor(private val remote: VnCardsRemoteDataSource) {
    suspend fun search(text: String, page: Int = 1): Page<VnCard>
    suspend fun top(page: Int = 1): Page<VnCard>
    suspend fun mostVoted(page: Int = 1): Page<VnCard>
    suspend fun newlyAdded(page: Int = 1): Page<VnCard>
    suspend fun newlyReleased(until: ReleasedFilterValue, page: Int = 1): Page<VnCard>
}   // each: remote call, then toPage { it.toModel() }
// VnCardsDataModule.kt
val vnCardsDataModule: Module
```

#### 5.5 `:data:vndetails`
Package `org.vndba.data.vndetails`, directory `data/vndetails/src/main/kotlin/org/vndba/data/vndetails/`.
```kotlin
// remote/VnDetailsFieldSets.kt
val VN_SUMMARY: FieldSet
val VN_TAGS: FieldSet
val VN_SCREENSHOTS: FieldSet
val VN_STAFF: FieldSet
val VN_RELATIONS: FieldSet
val VN_LINKS: FieldSet
val VN_DETAILS: FieldSet        // the six sets above joined with commas, in that order
val CHARACTER_DETAILS: FieldSet
val RELEASE_DETAILS: FieldSet

// remote/VnDetailsDtos.kt
@Serializable
data class VnSummaryDto(
    val id: VnId,
    val title: String,
    val alttitle: String? = null,
    val titles: List<TitleDto> = emptyList(),
    val olang: String? = null,
    val aliases: List<String> = emptyList(),
    val description: String? = null,
    val image: ImageDto? = null,
    val released: String? = null,
    val languages: List<String> = emptyList(),
    val platforms: List<String> = emptyList(),
    val devstatus: Int? = null,
    val length: Int? = null,
    @SerialName("length_minutes") val lengthMinutes: Int? = null,
    @SerialName("length_votes") val lengthVotes: Int? = null,
    val rating: Double? = null,
    val votecount: Int? = null,
    val average: Double? = null,
    val developers: List<DeveloperDto> = emptyList(),
)

@Serializable
data class DeveloperDto(val id: String, val name: String, val original: String? = null, val type: String? = null)

@Serializable
data class VnTagsDto(val tags: List<TagDto> = emptyList())

@Serializable
data class TagDto(
    val id: String, val name: String, val rating: Double? = null, val spoiler: Int? = null,
    val lie: Boolean? = null, val category: String? = null,
)

@Serializable
data class VnScreenshotsDto(val screenshots: List<ScreenshotDto> = emptyList())

@Serializable
data class ScreenshotDto(
    val id: String? = null,
    val url: String? = null,
    val thumbnail: String? = null,
    val dims: List<Int>? = null,
    @SerialName("thumbnail_dims") val thumbnailDims: List<Int>? = null,
    val sexual: Double? = null,
    val violence: Double? = null,
    val votecount: Int? = null,
    val release: ScreenshotReleaseDto? = null,
)

@Serializable
data class ScreenshotReleaseDto(val id: String, val title: String? = null)

@Serializable
data class VnStaffDto(val staff: List<StaffEntryDto> = emptyList(), val va: List<VoiceActorDto> = emptyList())

@Serializable
data class StaffEntryDto(
    val id: String, val aid: Int? = null, val eid: Int? = null, val name: String? = null,
    val original: String? = null, val role: String? = null, val note: String? = null,
)

@Serializable
data class VoiceActorDto(
    val note: String? = null,
    val character: VoiceActorCharacterDto? = null,
    val staff: VoiceActorStaffDto? = null,
)

@Serializable
data class VoiceActorCharacterDto(
    val id: String, val name: String? = null, val original: String? = null, val image: ImageDto? = null,
)

@Serializable
data class VoiceActorStaffDto(
    val id: String, val aid: Int? = null, val name: String? = null, val original: String? = null,
)

@Serializable
data class VnRelationsDto(val relations: List<RelationDto> = emptyList())

@Serializable
data class RelationDto(
    val id: VnId,
    val title: String,
    val alttitle: String? = null,
    val relation: String,
    @SerialName("relation_official") val relationOfficial: Boolean? = null,
    val released: String? = null,
    val rating: Double? = null,
    val olang: String? = null,
    val devstatus: Int? = null,
    val image: ImageDto? = null,
)

@Serializable
data class VnLinksDto(val extlinks: List<ExtLinkDto> = emptyList(), val editions: List<EditionDto> = emptyList())

@Serializable
data class ExtLinkDto(
    val url: String, val label: String? = null, val name: String? = null, val id: JsonPrimitive? = null,
)

@Serializable
data class EditionDto(val eid: Int, val lang: String? = null, val name: String, val official: Boolean? = null)

@Serializable
data class CharacterDto(
    val id: String,
    val name: String,
    val original: String? = null,
    val aliases: List<String> = emptyList(),
    val description: String? = null,
    val image: ImageDto? = null,
    val sex: List<String> = emptyList(),
    val gender: List<String> = emptyList(),
    val age: Int? = null,
    val birthday: List<Int>? = null,
    @SerialName("blood_type") val bloodType: String? = null,
    val height: Int? = null,
    val weight: Int? = null,
    val bust: Int? = null,
    val waist: Int? = null,
    val hips: Int? = null,
    val cup: String? = null,
    val traits: List<CharacterTraitDto> = emptyList(),
    val vns: List<CharacterVnDto> = emptyList(),
)

@Serializable
data class CharacterTraitDto(
    val id: String,
    val name: String,
    @SerialName("group_id") val groupId: String? = null,
    @SerialName("group_name") val groupName: String? = null,
    val spoiler: Int? = null,
    val lie: Boolean? = null,
)

@Serializable
data class CharacterVnDto(
    val id: VnId, val role: String? = null, val spoiler: Int? = null, val release: CharacterReleaseRefDto? = null,
)

@Serializable
data class CharacterReleaseRefDto(val id: String)

@Serializable
data class ReleaseDto(
    val id: String,
    val title: String,
    val alttitle: String? = null,
    val languages: List<ReleaseLanguageDto> = emptyList(),
    val platforms: List<String> = emptyList(),
    val media: List<ReleaseMediumDto> = emptyList(),
    val released: String? = null,
    val minage: Int? = null,
    val patch: Boolean? = null,
    val freeware: Boolean? = null,
    val uncensored: Boolean? = null,
    val official: Boolean? = null,
    @SerialName("has_ero") val hasEro: Boolean? = null,
    val voiced: Int? = null,
    val resolution: JsonElement? = null,
    val engine: String? = null,
    val gtin: String? = null,
    val catalog: String? = null,
    val notes: String? = null,
    val vns: List<ReleaseVnDto> = emptyList(),
    val producers: List<ReleaseProducerDto> = emptyList(),
    val extlinks: List<ExtLinkDto> = emptyList(),
)

@Serializable
data class ReleaseLanguageDto(
    val lang: String, val title: String? = null, val latin: String? = null,
    val mtl: Boolean? = null, val main: Boolean? = null,
)

@Serializable
data class ReleaseMediumDto(val medium: String, val qty: Int? = null)

@Serializable
data class ReleaseVnDto(val id: VnId, val rtype: String? = null)

@Serializable
data class ReleaseProducerDto(
    val id: String, val name: String? = null, val original: String? = null,
    val developer: Boolean? = null, val publisher: Boolean? = null,
)

// remote/VnDetailsDto.kt
internal data class VnDetailsDto(
    val summary: VnSummaryDto,
    val tags: VnTagsDto,
    val screenshots: VnScreenshotsDto,
    val staff: VnStaffDto,
    val relations: VnRelationsDto,
    val links: VnLinksDto,
)   // not @Serializable: built by the DataSource from the six decodings

// remote/VnDetailsRemoteDataSource.kt
class VnDetailsRemoteDataSource(private val api: VndbApi) {
    /** One `POST /vn` with `VN_DETAILS`, filter `["id","=",id]`, 1 result; null when `results` is empty. */
    suspend fun fetchDetails(id: VnId): VnDetailsDto?

    /** `CHARACTER_DETAILS`, filter `["vn","=",["id","=",id]]`, sort `id`, 100 results per page. */
    fun characterPages(id: VnId): Flow<VndbPage<CharacterDto>>

    /** `RELEASE_DETAILS`, filter `["vn","=",["id","=",id]]`, sort `released`, 100 results per page. */
    fun releasePages(id: VnId): Flow<VndbPage<ReleaseDto>>
}

// VnDetailsRepository.kt
class VnDetailsRepository internal constructor(private val remote: VnDetailsRemoteDataSource) {
    suspend fun fetchDetails(id: VnId): VnDetails?                  // remote.fetchDetails(id)?.toModel()
    fun characterPages(id: VnId): Flow<Page<VnCharacter>>            // remote.characterPages(id).map { it.toPage { c -> c.toModel() } }
    fun releasePages(id: VnId): Flow<Page<VnRelease>>                // remote.releasePages(id).map { it.toPage { r -> r.toModel() } }
}
// VnDetailsDataModule.kt
val vnDetailsDataModule: Module
```

#### 5.6 Models, mapping and Repositories
The rule of mapping, applied to every DTO of 5.1 to 5.5. The model of `XDto` is `X`: same members, same names, same order, same nullability, and only the type changes below. No other transformation exists (no trimming, no sorting, no filtering, no default value invented). A mapping never throws and is not a source of `Malformed`.
1. The model name is the DTO name without `Dto`, except `CharacterDto` is `VnCharacter`, `ReleaseDto` is `VnRelease`, `TagDto` is `VnTag`, `UlistSweepDto` is `UlistSweepEntry`.
2. `released: String?` becomes `released: Released?` through `Released.parse`.
3. `alttitle` and `latin` go through `nullIfBlank()`. No other string is changed.
4. `added`, `lastmod` and `voted` (epoch seconds, `Long`) become `java.time.Instant` through `Instant.ofEpochSecond`.
5. `image: ImageDto?` becomes `VnImage?` and `titles: List<TitleDto>` becomes `List<VnTitle>` through the functions of `:support:vndbmodel`. In `ScreenshotDto`, `dims` and `thumbnailDims` become `size` and `thumbnailSize` of type `ImageSize?` through `sizeOf`.
6. `ExtLinkDto.id: JsonPrimitive?` becomes `id: String?`: the `content` of the primitive, and null for null and for `JsonNull`.
7. `ReleaseDto.resolution: JsonElement?` becomes `resolution: Resolution?`: a `JsonArray` of exactly two elements that are both JSON integers gives `Resolution(width, height)`; every other value (a string, a different count, a decimal, null) gives null. `CharacterDto.birthday: List<Int>?` becomes `birthday: Birthday?`: exactly two elements give `Birthday(month = first, day = second)`; every other value gives null.
8. A nested DTO becomes its model; a list of DTOs becomes a list of models in the same order.
9. The wrappers of the six detail parts disappear: `VnDetails(summary, tags, screenshots, staff, voiceActors, relations, extlinks, editions)` is built from `VnDetailsDto` as `VnSummary`, `VnTagsDto.tags`, `VnScreenshotsDto.screenshots`, `VnStaffDto.staff`, `VnStaffDto.va`, `VnRelationsDto.relations`, `VnLinksDto.extlinks` and `VnLinksDto.editions`. `UlistLabelsDto` disappears: `fetchLabels` returns its `labels` as a list.
10. `UlistVn`, `VnCard`, `VnSummary` and `Relation` have the computed property `val displayTitles: DisplayTitles get() = DisplayTitles.of(title, alttitle)` in their body (`API-FLD-3`).

The models that are not the result of the rule alone:
```kotlin
// :data:vndetails, package org.vndba.data.vndetails.model
data class Resolution(val width: Int, val height: Int)
data class Birthday(val month: Int, val day: Int)
data class VnDetails(
    val summary: VnSummary,
    val tags: List<VnTag>,
    val screenshots: List<Screenshot>,
    val staff: List<StaffEntry>,
    val voiceActors: List<VoiceActor>,
    val relations: List<Relation>,
    val extlinks: List<ExtLink>,
    val editions: List<Edition>,
)
```
The mapping functions are `internal fun XDto.toModel(): X`, in the file `remote/<Module>Mappers.kt` of the module (`SessionMappers.kt`, `StatsMappers.kt`, `UlistMappers.kt`, `VnCardMappers.kt`, `VnDetailsMappers.kt`), and `VnDetailsDto.toModel(): VnDetails`. The models of a module are all in one file `model/<Module>Models.kt` (`SessionModels.kt`, `StatsModels.kt`, `UlistModels.kt`, `VnCardModels.kt`, `VnDetailsModels.kt`) of the module directory. The models of `:data:session` are `AuthInfo`, of `:data:stats` `Stats`, of `:data:vncards` `VnCard`, of `:data:vnlist` `UlistLabel`, `UlistEntry`, `UlistEntryLabel`, `UlistVn` and `UlistSweepEntry` (package `org.vndba.data.vnlist.model`), and of `:data:vndetails` every other model named by rule 1 (`VnSummary`, `Developer`, `VnTag`, `Screenshot`, `ScreenshotRelease`, `StaffEntry`, `VoiceActor`, `VoiceActorCharacter`, `VoiceActorStaff`, `Relation`, `ExtLink`, `Edition`, `VnCharacter`, `CharacterTrait`, `CharacterVn`, `CharacterReleaseRef`, `VnRelease`, `ReleaseLanguage`, `ReleaseMedium`, `ReleaseVn`, `ReleaseProducer`).

#### Field sets
Each value is the exact `fields` string, one line, no space. The constants are written with `fieldSetOf(...)` in parts of at most 100 characters, so that no line goes over 120 columns; the test `FieldSetsTest` of each module compares the joined value with this table. The sources are [field sets](../../api/field-sets.md) and [rankings and stats](../../api/rankings-and-stats.md).

| Constant | Value |
|---|---|
| `LIST_CARD` | `id,added,lastmod,voted,vote,labels.id,labels.label,notes,vn.title,vn.alttitle,vn.titles.lang,vn.titles.title,vn.titles.latin,vn.titles.official,vn.titles.main,vn.olang,vn.image.thumbnail,vn.image.sexual,vn.image.violence,vn.image.dims,vn.released,vn.length,vn.length_minutes,vn.length_votes,vn.rating,vn.votecount` |
| `LIST_SWEEP` | `id,lastmod` |
| `RANK_CARD` | `id,title,alttitle,olang,image.thumbnail,image.sexual,image.violence,released,rating,votecount,length_minutes,length` |
| `VN_SUMMARY` | `title,alttitle,titles.lang,titles.title,titles.latin,titles.official,titles.main,olang,aliases,description,image.id,image.url,image.thumbnail,image.dims,image.thumbnail_dims,image.sexual,image.violence,image.votecount,released,languages,platforms,devstatus,length,length_minutes,length_votes,rating,votecount,average,developers.id,developers.name,developers.original,developers.type` |
| `VN_TAGS` | `tags.id,tags.name,tags.rating,tags.spoiler,tags.lie,tags.category` |
| `VN_SCREENSHOTS` | `screenshots.id,screenshots.url,screenshots.thumbnail,screenshots.dims,screenshots.thumbnail_dims,screenshots.sexual,screenshots.violence,screenshots.votecount,screenshots.release.id,screenshots.release.title` |
| `VN_STAFF` | `staff.id,staff.aid,staff.eid,staff.name,staff.original,staff.role,staff.note,va.note,va.character.id,va.character.name,va.character.original,va.character.image.url,va.character.image.sexual,va.character.image.violence,va.staff.id,va.staff.aid,va.staff.name,va.staff.original` |
| `VN_RELATIONS` | `relations.id,relations.title,relations.alttitle,relations.relation,relations.relation_official,relations.released,relations.rating,relations.olang,relations.devstatus,relations.image.thumbnail,relations.image.sexual,relations.image.violence` |
| `VN_LINKS` | `extlinks.url,extlinks.label,extlinks.name,extlinks.id,editions.eid,editions.lang,editions.name,editions.official` |
| `CHARACTER_DETAILS` | `id,name,original,aliases,description,image.url,image.dims,image.sexual,image.violence,sex,gender,age,birthday,blood_type,height,weight,bust,waist,hips,cup,traits.id,traits.name,traits.group_id,traits.group_name,traits.spoiler,traits.lie,vns.id,vns.role,vns.spoiler,vns.release.id` |
| `RELEASE_DETAILS` | `id,title,alttitle,languages.lang,languages.title,languages.latin,languages.mtl,languages.main,platforms,media.medium,media.qty,released,minage,patch,freeware,uncensored,official,has_ero,voiced,resolution,engine,gtin,catalog,notes,vns.id,vns.rtype,producers.id,producers.name,producers.original,producers.developer,producers.publisher,extlinks.url,extlinks.label,extlinks.name,extlinks.id` |

`VN_SUMMARY` has no `popularity`: the question is deferred to lot L8 (see the open points of the [README](README.md#open-points)).

### 6. Contract-test task: `build-logic`
File `build-logic/convention/src/main/kotlin/ContractTestConventionPlugin.kt`, created, registered as the plugin `vndba.contract.test` in `build-logic/convention/build.gradle.kts` and applied by `JvmLibraryConventionPlugin` (errata E3). Every module that applies `vndba.jvm.library` gets:
- the task `test` excludes every test class whose name ends with `ContractTest`;
- a task `contractTest` of type `Test`, group `verification`, that runs only the test classes whose name ends with `ContractTest`, with the classes and classpath of the `test` source set, and that no other task depends on (`check` does not run it).
`./gradlew contractTest` runs the contract tests of every module that has a `*ContractTest` class. A contract test that needs the token reads the environment variable `VNDB_TOKEN` and, when it is missing, is skipped by `Assume.assumeTrue` with the message `VNDB_TOKEN is not set` (`API-TEST-4`).

### 7. Module graph exception: `build-logic`
File `build-logic/convention/src/main/kotlin/ModuleGraphRules.kt`, changed. `ModuleGraphRules` gets a constant and one condition in `matrixViolations`:
```kotlin
/** The one `:support` module that `:app`, `:feature` and `:domain` may reach, and only through the `api` of another module (`ARCH-DEP-10`). */
const val EXPOSED_VOCABULARY_MODULE: String = ":support:vndbmodel"
```
An edge is allowed, whatever the matrix says, when all of these hold: `edge.kind == ModuleEdge.Kind.EXPOSED`, `edge.to == EXPOSED_VOCABULARY_MODULE`, and the root of `edge.from` is `app`, `feature` or `domain`. Every other edge is judged by the matrix as before: a `DECLARED` edge to `:support:vndbmodel` from these roots is still forbidden, and an `EXPOSED` edge to any other `:support` module is still forbidden. The message of a forbidden edge to a `:support` module becomes `only :data and :support modules may depend on :support, and :app, :feature and :domain reach :support:vndbmodel only through the api of a :data module (ARCH-DEP-10)`.

### 8. Expected failures and the single report: `:core:logging`, `:core:network` and `:app`
Pull request 5. Rule `ARCH-STATE-20`, [ADR 0023](../../decisions/0023-expected-failures-are-never-reported-unexpected-ones-once.md).

File `core/logging/src/main/kotlin/org/vndba/core/logging/ExpectedFailure.kt` (package `org.vndba.core.logging`).
```kotlin
/**
 * Marks a failure that is a normal outcome of an operation (no connection, an expired token, a rate limit, a server
 * error). An [ErrorReporter] implementation never reports it (`ARCH-STATE-20`).
 */
interface ExpectedFailure
```

File `app/src/main/kotlin/org/vndba/app/AppErrorReporter.kt` (changed).
```kotlin
private val captured: MutableSet<Throwable> = Collections.synchronizedSet(Collections.newSetFromMap(WeakHashMap()))

override suspend fun capture(throwable: Throwable) {
    if (throwable is ExpectedFailure || !captured.add(throwable)) return
    // the existing debug and release branches, unchanged
}
```
File `support/vndbclient/src/main/kotlin/org/vndba/support/vndbclient/VndbApi.kt` (changed): `reported` calls `errorReporter.capture(failure)` when `failure !is ExpectedFailure`. It is the same set of types as before.

Guarantees:
1. An `ExpectedFailure` handed to `capture` reaches no backend and no `Log.e`, whatever the build and whoever calls (`VndbApi`, `onEachReporting`, the exception handler). `L2-I18`.
2. The same instance handed twice reaches the backends once; two instances of the same class are two reports. `L2-I19`.
3. The first `capture` of an instance is decided by `captured.add`, so two coroutines that report the same instance at once give one report.
4. `ErrorReporter` itself does not change: the filter is the behaviour of the implementation that `:app` binds. A fake `ErrorReporter` in a test records everything it receives.
5. No exception type of the app overrides `equals` or `hashCode`: the set would count two failures as one.
## Invariants
| ID | Invariant (always true) | Tested by |
|---|---|---|
| L2-I1 | The token appears in no log, no exception message, no `toString` and no report: `VndbAuth.Token.toString()` is masked and no `NetworkException` holds the `Authorization` header. Amended by lot LT (erratum E2) | `VndbAuthTest.tokenToStringIsMasked`, `VndbApiTest.noErrorTextContainsTheToken` in [tests](tests.md#tests) |
| L2-I2 | In any window of 300 seconds, the client sends at most `bucketCapacity` plus the number of whole refills of that window: 197 requests with the defaults (capacity 10 plus 187 refills of 1,600 ms). A retry takes a token like any request | `TokenBucketTest.neverExceedsTheLimitInAnyWindow`, `HeavySessionTest.fourHundredRequestsStayUnderTheLimit` in [tests](tests.md#tests) |
| L2-I3 | Exactly one layer negotiates and decodes gzip: the Ktor `ContentEncoding` plugin asks for `gzip` once, OkHttp does not decode, and `HttpCaller` receives plain text | `GzipOnTheWireTest.ktorAsksForGzipAndDecodesTheBody` in [tests](tests.md#tests) |
| L2-I4 | Every failure of a call is one of the six `NetworkException` types and nothing else, except a `CancellationException`, which is never wrapped | `HttpCallerTest.everyFailureIsOneOfTheSixTypes`, `VndbApiTest.cancellationIsNotWrapped` in [tests](tests.md#tests) |
| L2-I5 | The `Authorization` header is sent only with a `VndbAuth.Token`, only to the host of `VndbConfig.baseUrl`, never after a redirect, and only `:support:vndbclient` writes it | `AuthorizationWireTest.tokenGoesOnlyToTheConfiguredHost`, `ArchitectureTest.authorizationHeaderIsWrittenOnlyByTheVndbClient` in [tests](tests.md#tests) |
| L2-I6 | A query that the API rejects cannot be built or sent: wrong operator, value out of range, filter on the wrong endpoint, `searchrank` without a search filter, `results` or `page` out of range, too many predicates or identifiers | `VndbFilterRulesTest`, `VndbQueryRulesTest` in [tests](tests.md#tests) |
| L2-I7 | Every field set equals the string of the table above, and every request body equals the documented JSON document | `FieldSetsTest` of each data module, `VndbQueryJsonTest`, the `RemoteDataSourceTest` of each data module in [tests](tests.md#tests) |
| L2-I8 | Every field set decodes its public fixture, and every decoding pitfall of [pitfalls](../../api/pitfalls.md) decodes on a fixture that contains it | The `DecodingTest` of each data module in [tests](tests.md#tests) |
| L2-I9 | `Released.parse` gives the five states without throwing, the title rule gives the same result as the measured rule, and `VnId` accepts only `v` and a positive number | `ReleasedParseTest`, `DisplayTitlesTest`, `VnIdTest` in [tests](tests.md#tests) |
| L2-I10 | The default client refuses cleartext, follows no redirect, and sends the `User-Agent` `VNDBA/<versionName>` on every request | `OkHttpClientFactoryTest` in [tests](tests.md#tests) |
| L2-I11 | `pages` follows `more` until it is false, emits every page in order, and stops with `Malformed` after 500 pages | `VndbApiTest.pagesFollowMoreAndStopAtTheEnd`, `VndbApiTest.pagesStopWithMalformedAfterTheCap` in [tests](tests.md#tests) |
| L2-I12 | A `Malformed` error holds no part of the response body, and `Unknown.body` holds at most 200 characters. Amended by ADR 0032: `detail` holds the message of the decoder. | `VndbApiTest.malformedCarriesNoPartOfTheBody`, `HttpCallerTest.unknownBodyIsCutAt200Characters` in [tests](tests.md#tests) |
| L2-I13 | The task `test` never runs a `*ContractTest`, and `check` never runs `contractTest` | `ContractTestTaskTest` in [tests](tests.md#tests) |
| L2-I14 | `VndbApi` reports a failure only when it is not an `ExpectedFailure` (today `Malformed` and `Unknown`), once per failed call, and rethrows the same instance | `VndbApiTest.onlyMalformedAndUnknownAreReported`, `VndbApiTest.aFailedCallIsReportedOnce` in [tests](tests.md#tests) |
| L2-I15 | `:core:network` is generic, the new module edges follow the matrix, no `:app`, `:feature` or `:domain` module declares a dependency on a `:support` module, and the only `:support` module they reach is `:support:vndbmodel`, through the `api` of a `:data` module | `ArchitectureTest.coreContainsNothingNamedAfterVndb`, `ModuleGraphRulesTest`, `ModuleGraphTaskTest`, `checkModuleGraph` in [tests](tests.md#tests) |
| L2-I16 | No DTO, serializer annotation or `kotlinx.serialization` type is visible outside the `remote` package of a `:data` module: a Repository takes plain types and returns models and `Page` only, and a model is built from its DTO by the mapping rule of 5.6 without an exception. The one use of `kotlinx.serialization` outside `remote` is the `@Serializable` of a `NavKey`, which `rememberNavBackStack` needs (errata E12) | `*MappingTest` and `*RepositoryTest` of each data module, `VnModelMappingTest`, `ArchitectureTest.dtoStaysInTheRemotePackage` in [tests](tests.md#tests) |
| L2-I17 | The four expected `NetworkException` types implement `ExpectedFailure` and the two unexpected ones do not | `NetworkExceptionTest.onlyTheFourExpectedTypesAreExpectedFailures` in [tests](tests.md#tests) |
| L2-I18 | An expected failure is never reported, on any path: `AppErrorReporter` ignores an `ExpectedFailure` handed to `capture`, in a debug build and in any other | `AppErrorReporterTest.anExpectedFailureIsNeverReported`, `VndbApiTest.onlyUnexpectedFailuresAreReported` in [tests](tests.md#tests) |
| L2-I19 | An unexpected failure is reported once, on any path: `AppErrorReporter` ignores an instance that it already captured | `AppErrorReporterTest.anUnexpectedFailureIsReportedOnce`, `AppErrorReporterTest.twoInstancesAreTwoReports` in [tests](tests.md#tests) |
