package org.vndba.app

import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import java.util.concurrent.CopyOnWriteArrayList

/** The one token that [FakeVndb] accepts. It is made up, in the shape of a VNDB token, and was never issued. */
internal const val TEST_TOKEN: String = "tttt-sssss-rrrrr-qqqq-ppppp-ooooo-nnnn"

/** Answers in place of VNDB. It never calls `chain.proceed`, so no request leaves the device. */
internal object FakeVndb : Interceptor {
    private const val AUTH_INFO = """{"id":"u1","username":"alice","permissions":["listread","listwrite"]}"""

    private val unexpected = CopyOnWriteArrayList<String>()

    /** The paths that a test asked for and that this fake does not know. */
    val unexpectedPaths: List<String> get() = unexpected

    fun reset() {
        unexpected.clear()
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val path = request.url.encodedPath
        val isAuthInfo = request.method == "GET" && path.endsWith("/authinfo")
        return when {
            !isAuthInfo -> {
                unexpected += path
                chain.answer(code = 500, message = "Internal Server Error", body = "{}")
            }

            request.header("Authorization") == "Token $TEST_TOKEN" -> {
                chain.answer(code = 200, message = "OK", body = AUTH_INFO)
            }

            else -> {
                chain.answer(code = 401, message = "Unauthorized", body = "{}")
            }
        }
    }

    private fun Interceptor.Chain.answer(
        code: Int,
        message: String,
        body: String,
    ): Response =
        Response
            .Builder()
            .request(request())
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message(message)
            // Ktor reads the header, not the media type of the body.
            .header("Content-Type", "application/json")
            .body(body.toResponseBody("application/json".toMediaType()))
            .build()
}
