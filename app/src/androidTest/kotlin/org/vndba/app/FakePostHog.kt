package org.vndba.app

import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import java.util.concurrent.CopyOnWriteArrayList

/** Answers in place of PostHog. It never calls `chain.proceed`, so no request leaves the device. */
internal object FakePostHog : Interceptor {
    private val received = CopyOnWriteArrayList<String>()

    /** The method and the path of each request, in order. */
    val requests: List<String> get() = received.toList()

    /** One per start of PostHog. */
    val configRequests: Int get() = received.count { it.endsWith("/config") }

    fun reset() = received.clear()

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        received += "${request.method} ${request.url.encodedPath}"
        return Response
            .Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body("{}".toResponseBody("application/json".toMediaType()))
            .build()
    }
}
