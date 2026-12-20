package org.vndba.core.network

import okhttp3.Cache
import okhttp3.ConnectionSpec
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.toJavaDuration

private val DEFAULT_TIMEOUT = 10.seconds
private val DEFAULT_CALL_TIMEOUT = 15.seconds

/**
 * The one factory of `OkHttpClient` (ADR 0016). The platform defaults apply (`SEC-3`): no pinning, no custom DNS, no
 * proxy, no logging interceptor and no `Authorization` header (`API-CLI-12`, `SEC-2`). No redirect is followed.
 *
 * The factory sets no `Accept-Encoding` header: a client without the Ktor `ContentEncoding` plugin keeps the
 * transparent gzip of OkHttp, and a client with the plugin gets its own header first, so one layer decodes
 * (`API-CLI-6`). A [callTimeout] of zero means no call timeout.
 */
@Suppress("LongParameterList") // The signature is the contract of lot L2: every parameter has a default.
fun createOkHttpClient(
    userAgent: String? = null,
    connectTimeout: Duration = DEFAULT_TIMEOUT,
    readTimeout: Duration = DEFAULT_TIMEOUT,
    writeTimeout: Duration = DEFAULT_TIMEOUT,
    callTimeout: Duration = DEFAULT_CALL_TIMEOUT,
    connectionSpecs: List<ConnectionSpec> = listOf(ConnectionSpec.MODERN_TLS),
    cache: Cache? = null,
    interceptors: List<Interceptor> = emptyList(),
): OkHttpClient {
    require(connectTimeout > Duration.ZERO) { "connectTimeout must be above zero" }
    require(readTimeout > Duration.ZERO) { "readTimeout must be above zero" }
    require(writeTimeout > Duration.ZERO) { "writeTimeout must be above zero" }
    require(callTimeout >= Duration.ZERO) { "callTimeout must be at least zero" }

    val builder =
        OkHttpClient
            .Builder()
            .connectTimeout(connectTimeout.toJavaDuration())
            .readTimeout(readTimeout.toJavaDuration())
            .writeTimeout(writeTimeout.toJavaDuration())
            .callTimeout(callTimeout.toJavaDuration())
            .connectionSpecs(connectionSpecs)
            .followRedirects(false)
            .followSslRedirects(false)
    if (cache != null) builder.cache(cache)
    if (userAgent != null) {
        // `header` replaces a value set earlier (Ktor adds its own `User-Agent`); `addHeader` would append.
        builder.addInterceptor { chain ->
            chain.proceed(
                chain
                    .request()
                    .newBuilder()
                    .header("User-Agent", userAgent)
                    .build(),
            )
        }
    }
    interceptors.forEach { builder.addInterceptor(it) }
    return builder.build()
}
