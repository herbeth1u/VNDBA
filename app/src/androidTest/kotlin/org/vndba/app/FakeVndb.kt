package org.vndba.app

import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.json.JSONArray
import org.json.JSONObject
import org.vndba.core.uitesting.TIMEOUT_MILLIS
import java.io.IOException
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** The one token that [FakeVndb] accepts. It is made up, in the shape of a VNDB token, and was never issued. */
internal const val TEST_TOKEN: String = "tttt-sssss-rrrrr-qqqq-ppppp-ooooo-nnnn"

/** Answers in place of VNDB. It never calls `chain.proceed`, so no request leaves the device. */
internal object FakeVndb : Interceptor {
    private const val LIST_READ = "listread"

    private val allPermissions = listOf(LIST_READ, "listwrite")

    /** The names of `API-PIT-26`, then one custom label. */
    private val labelNames =
        mapOf(
            0 to "No label",
            1 to "Playing",
            2 to "Finished",
            3 to "Stalled",
            4 to "Dropped",
            5 to "Wishlist",
            6 to "Blacklist",
            7 to "Voted",
            10 to "Favourites",
        )

    private val unexpected = CopyOnWriteArrayList<String>()

    /** The paths that a test asked for and that this fake does not know. */
    val unexpectedPaths: List<String> get() = unexpected

    /** One entry of the list of the account. [labels] holds ids, and [vote] is the raw vote, 10 to 100. */
    data class Entry(
        val id: Int,
        val lastmod: Long,
        val isPrivate: Boolean = false,
        val title: String = "VN $id",
        val labels: List<Int> = emptyList(),
        val vote: Int? = null,
    )

    @Volatile
    var entries: List<Entry> = emptyList()

    /** What the token allows. Without `listread`, the private entries are hidden, as VNDB does. */
    @Volatile
    var permissions: List<String> = allPermissions

    /** Every request fails as it does without a connection. */
    @Volatile
    var isOffline: Boolean = false

    /** Every request answers 401, as when the user deletes the token on VNDB. */
    @Volatile
    var isTokenRejected: Boolean = false

    /** While it is set and closed, every request waits, so a test can act during a synchronisation. */
    @Volatile
    var gate: CountDownLatch? = null

    fun reset() {
        unexpected.clear()
        entries = emptyList()
        permissions = allPermissions
        isOffline = false
        isTokenRejected = false
        gate?.countDown()
        gate = null
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        gate?.await(TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)
        if (isOffline) throw IOException("offline")
        val request = chain.request()
        val path = request.url.encodedPath
        val body: (() -> JSONObject)? =
            when {
                request.method == "GET" && path.endsWith("/authinfo") -> ::authInfo
                request.method == "GET" && path.endsWith("/ulist_labels") -> ::labels
                request.method == "POST" && path.endsWith("/ulist") -> ({ page(request) })
                else -> null
            }
        return when {
            body == null -> {
                unexpected += path
                chain.answer(code = 500, message = "Internal Server Error", body = "{}")
            }

            !isTokenRejected && request.header("Authorization") == "Token $TEST_TOKEN" -> {
                chain.answer(code = 200, message = "OK", body = body().toString())
            }

            else -> {
                chain.answer(code = 401, message = "Unauthorized", body = "{}")
            }
        }
    }

    private fun authInfo(): JSONObject =
        JSONObject()
            .put("id", "u1")
            .put("username", "alice")
            .put("permissions", JSONArray(permissions))

    private fun labels(): JSONObject {
        val json = labelNames.map { (id, label) -> JSONObject().put("id", id).put("private", false).put("label", label) }
        return JSONObject().put("labels", JSONArray(json))
    }

    /** One page of the list: the filter `["id",">","v<n>"]` when there is one, then the sort, then the page. */
    private fun page(request: Request): JSONObject {
        val query = JSONObject(Buffer().also { request.body?.writeTo(it) }.readUtf8())
        val filter = query.optJSONArray("filters")
        val after = if (filter == null || filter.length() == 0) null else filter.getString(2).removePrefix("v").toInt()
        val visible = entries.filter { (LIST_READ in permissions || !it.isPrivate) && (after == null || it.id > after) }
        val sorted =
            if (query.getString("sort") == "lastmod") {
                visible.sortedByDescending { it.lastmod }
            } else {
                visible.sortedBy { it.id }
            }
        val size = query.getInt("results")
        val number = query.getInt("page")
        val results = sorted.drop((number - 1) * size).take(size)
        return JSONObject()
            .put("results", JSONArray(results.map { it.toJson() }))
            .put("more", sorted.size > number * size)
    }

    private fun Entry.toJson(): JSONObject =
        JSONObject()
            .put("id", "v$id")
            .put("added", 1_600_000_000L)
            .put("lastmod", lastmod)
            .put("labels", JSONArray(labels.map { JSONObject().put("id", it).put("label", labelNames[it]) }))
            .put("vn", JSONObject().put("title", title))
            // A null value removes the key.
            .put("vote", vote)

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
