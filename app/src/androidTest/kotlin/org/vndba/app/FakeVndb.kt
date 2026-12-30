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
import java.util.concurrent.atomic.AtomicInteger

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
        val notes: String? = null,
    )

    /** The details of a VN. Its images are on the host `images.invalid`, which no network resolves (RFC 2606). */
    data class Details(
        val id: Int,
        val title: String,
        val description: String = "A description.",
        /** The number of screenshots after the cover. */
        val screenshots: Int = 2,
        /** The positions of the images that are not safe: 0 is the cover. */
        val hiddenImages: Set<Int> = emptySet(),
    )

    @Volatile
    var entries: List<Entry> = emptyList()

    /** What `POST /vn` answers, with or without a token. An id that is not here is unknown to VNDB. */
    @Volatile
    var details: List<Details> = emptyList()

    private val detailsCount = AtomicInteger()

    /** The number of `POST /vn` that were answered or refused since [reset]. */
    val detailsRequests: Int get() = detailsCount.get()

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
        details = emptyList()
        detailsCount.set(0)
        permissions = allPermissions
        isOffline = false
        isTokenRejected = false
        gate?.countDown()
        gate = null
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        gate?.await(TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)
        val request = chain.request()
        val path = request.url.encodedPath
        val isDetails = request.method == "POST" && path.endsWith("/vn")
        if (isDetails) detailsCount.incrementAndGet()
        if (isOffline) throw IOException("offline")
        val body: (() -> JSONObject)? =
            when {
                request.method == "GET" && path.endsWith("/authinfo") -> ::authInfo
                request.method == "GET" && path.endsWith("/ulist_labels") -> ::labels
                request.method == "POST" && path.endsWith("/ulist") -> ({ page(request) })
                isDetails -> ({ details(request) })
                else -> null
            }
        return when {
            body == null -> {
                unexpected += path
                chain.answer(code = 500, message = "Internal Server Error", body = "{}")
            }

            isDetails || (!isTokenRejected && request.header("Authorization") == "Token $TEST_TOKEN") -> {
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
        val query = request.json()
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
            .put("notes", notes)

    /** The VN of the filter `["id","=","v<n>"]`, or no result. */
    private fun details(request: Request): JSONObject {
        val id =
            request
                .json()
                .getJSONArray("filters")
                .getString(2)
                .removePrefix("v")
                .toInt()
        val results = details.filter { it.id == id }.map { it.toJson() }
        return JSONObject().put("results", JSONArray(results)).put("more", false)
    }

    private fun Details.toJson(): JSONObject {
        val json =
            JSONObject()
                .put("id", "v$id")
                .put("title", title)
                .put("description", description)
                .put("image", imageJson(position = 0, dims = listOf(821, 1200), thumbnailDims = listOf(256, 374)))
                .put("screenshots", JSONArray((1..screenshots).map { imageJson(it, listOf(1024, 576), listOf(136, 77)) }))
                .put("rating", 87.3)
                .put("votecount", 11_748)
                .put("length_minutes", 4_694)
                .put("released", "2004-04-28")
                .put("languages", JSONArray(listOf("en", "ja")))
                .put("platforms", JSONArray(listOf("win")))
        listOf("titles", "aliases", "developers", "tags", "staff", "va", "relations", "extlinks", "editions")
            .forEach { json.put(it, JSONArray()) }
        return json
    }

    private fun Details.imageJson(
        position: Int,
        dims: List<Int>,
        thumbnailDims: List<Int>,
    ): JSONObject =
        JSONObject()
            .put("id", if (position == 0) "cv$id" else "sf$id$position")
            .put("url", "https://images.invalid/$id/$position.jpg")
            .put("thumbnail", "https://images.invalid/$id/$position.t.jpg")
            .put("dims", JSONArray(dims))
            .put("thumbnail_dims", JSONArray(thumbnailDims))
            .put("sexual", if (position in hiddenImages) 2 else 0)
            .put("violence", 0)
            .put("votecount", 1)

    private fun Request.json(): JSONObject = JSONObject(Buffer().also { body?.writeTo(it) }.readUtf8())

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
