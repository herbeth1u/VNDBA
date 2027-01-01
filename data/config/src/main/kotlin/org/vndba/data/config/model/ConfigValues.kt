package org.vndba.data.config.model

import java.net.URI
import java.net.URISyntaxException

private const val MIN_MESSAGE_CHARS = 50
private const val MAX_MESSAGE_CHARS = 1_000
private const val MIN_FRESH_SECONDS = 60
private const val MIN_FULL_READ_SECONDS = 3_600
private const val MIN_DETAILS_FRESH_SECONDS = 3_600
private const val MIN_RELEASES_FRESH_SECONDS = 3_600

/** One millisecond: a smaller duration becomes zero, which the VNDB client refuses. */
private const val MIN_SECONDS = 0.001

/** In milliseconds, a larger one does not fit in an `Int`. */
private const val MAX_SECONDS = 2_147_483.0

private const val MAX_LINK_CHARS = 2_048
private const val VERSION_PARTS = 3
private val VERSION = Regex("""\d{1,9}(\.\d{1,9}){0,2}""")

/** The 24 values of an answer or of the file, one per flag. Null: no usable value. */
internal data class ConfigValues(
    val errorSampleRate: Double?,
    val maxMessageChars: Int?,
    val maxErrorsPerProcess: Int?,
    val minSupportedAppVersion: String?,
    val privacyPolicyUrl: String?,
    val tokenPageUrl: String?,
    val genres: List<String>?,
    val listFreshSeconds: Int?,
    val listFullReadSeconds: Int?,
    val detailsFreshSeconds: Int?,
    val releasesFreshSeconds: Int?,
    val bucketCapacity: Int?,
    val bucketRefillMs: Int?,
    val maxRetries: Int?,
    val backoffSeconds: List<Double>?,
    val maxRetryAfterSeconds: Int?,
    val maxPages: Int?,
    val maxResultsPerPage: Int?,
    val maxFilterPredicates: Int?,
    val maxIdsInOr: Int?,
    val connectTimeoutSeconds: Double?,
    val socketTimeoutSeconds: Double?,
    val callTimeoutSeconds: Double?,
    val maxErrorBodyChars: Int?,
) {
    /** True when every member is null. */
    val isEmpty: Boolean get() = this == Empty

    /** The same values, null in place of each one that is out of its bounds. */
    fun checked(): ConfigValues =
        ConfigValues(
            errorSampleRate = errorSampleRate?.takeUnless { it.isNaN() }?.coerceIn(0.0, 1.0),
            maxMessageChars = maxMessageChars?.coerceIn(MIN_MESSAGE_CHARS, MAX_MESSAGE_CHARS),
            maxErrorsPerProcess = maxErrorsPerProcess?.atLeast(0),
            minSupportedAppVersion = minSupportedAppVersion?.let(::versionOf),
            privacyPolicyUrl = privacyPolicyUrl?.takeIf { hostOfLink(it) != null },
            tokenPageUrl = tokenPageUrl?.takeIf { isOnVndb(hostOfLink(it)) },
            genres = genres?.filter { it.isNotBlank() && '\n' !in it }?.takeIf { it.isNotEmpty() },
            listFreshSeconds = listFreshSeconds?.atLeast(MIN_FRESH_SECONDS),
            listFullReadSeconds = listFullReadSeconds?.atLeast(MIN_FULL_READ_SECONDS),
            detailsFreshSeconds = detailsFreshSeconds?.atLeast(MIN_DETAILS_FRESH_SECONDS),
            releasesFreshSeconds = releasesFreshSeconds?.atLeast(MIN_RELEASES_FRESH_SECONDS),
            bucketCapacity = bucketCapacity?.atLeast(1),
            bucketRefillMs = bucketRefillMs?.atLeast(1),
            maxRetries = maxRetries?.atLeast(0),
            backoffSeconds = backoffSeconds?.takeIf { waits -> waits.all(::isDuration) },
            maxRetryAfterSeconds = maxRetryAfterSeconds?.atLeast(0),
            maxPages = maxPages?.atLeast(1),
            maxResultsPerPage = maxResultsPerPage?.atLeast(1),
            maxFilterPredicates = maxFilterPredicates?.atLeast(1),
            maxIdsInOr = maxIdsInOr?.atLeast(1),
            connectTimeoutSeconds = connectTimeoutSeconds?.takeIf(::isDuration),
            socketTimeoutSeconds = socketTimeoutSeconds?.takeIf(::isDuration),
            callTimeoutSeconds = callTimeoutSeconds?.takeIf { it == 0.0 || isDuration(it) },
            maxErrorBodyChars = maxErrorBodyChars?.atLeast(0),
        )

    /** A complete configuration: the default in place of each null. */
    fun toRemoteConfig(): RemoteConfig {
        val default = RemoteConfig.Default
        return RemoteConfig(
            errorSampleRate = errorSampleRate ?: default.errorSampleRate,
            maxMessageChars = maxMessageChars ?: default.maxMessageChars,
            maxErrorsPerProcess = maxErrorsPerProcess ?: default.maxErrorsPerProcess,
            minSupportedAppVersion = minSupportedAppVersion ?: default.minSupportedAppVersion,
            privacyPolicyUrl = privacyPolicyUrl ?: default.privacyPolicyUrl,
            tokenPageUrl = tokenPageUrl ?: default.tokenPageUrl,
            genres = genres ?: default.genres,
            listFreshSeconds = listFreshSeconds ?: default.listFreshSeconds,
            listFullReadSeconds = listFullReadSeconds ?: default.listFullReadSeconds,
            detailsFreshSeconds = detailsFreshSeconds ?: default.detailsFreshSeconds,
            releasesFreshSeconds = releasesFreshSeconds ?: default.releasesFreshSeconds,
            vndbClient = toVndbClientConfig(default.vndbClient),
        )
    }

    @Suppress("CyclomaticComplexMethod") // One default per value.
    private fun toVndbClientConfig(default: VndbClientConfig): VndbClientConfig {
        val retries = maxRetries ?: default.maxRetries
        val waits = backoffSeconds ?: default.backoffSeconds
        // Each of the two flags can change alone, and the client refuses a retry without a wait: both fall back.
        val isPair = waits.size >= retries
        return VndbClientConfig(
            bucketCapacity = bucketCapacity ?: default.bucketCapacity,
            bucketRefillMs = bucketRefillMs ?: default.bucketRefillMs,
            maxRetries = if (isPair) retries else default.maxRetries,
            backoffSeconds = if (isPair) waits else default.backoffSeconds,
            maxRetryAfterSeconds = maxRetryAfterSeconds ?: default.maxRetryAfterSeconds,
            maxPages = maxPages ?: default.maxPages,
            maxResultsPerPage = maxResultsPerPage ?: default.maxResultsPerPage,
            maxFilterPredicates = maxFilterPredicates ?: default.maxFilterPredicates,
            maxIdsInOr = maxIdsInOr ?: default.maxIdsInOr,
            connectTimeoutSeconds = connectTimeoutSeconds ?: default.connectTimeoutSeconds,
            socketTimeoutSeconds = socketTimeoutSeconds ?: default.socketTimeoutSeconds,
            callTimeoutSeconds = callTimeoutSeconds ?: default.callTimeoutSeconds,
            maxErrorBodyChars = maxErrorBodyChars ?: default.maxErrorBodyChars,
        )
    }

    companion object {
        val Empty: ConfigValues =
            ConfigValues(
                errorSampleRate = null,
                maxMessageChars = null,
                maxErrorsPerProcess = null,
                minSupportedAppVersion = null,
                privacyPolicyUrl = null,
                tokenPageUrl = null,
                genres = null,
                listFreshSeconds = null,
                listFullReadSeconds = null,
                detailsFreshSeconds = null,
                releasesFreshSeconds = null,
                bucketCapacity = null,
                bucketRefillMs = null,
                maxRetries = null,
                backoffSeconds = null,
                maxRetryAfterSeconds = null,
                maxPages = null,
                maxResultsPerPage = null,
                maxFilterPredicates = null,
                maxIdsInOr = null,
                connectTimeoutSeconds = null,
                socketTimeoutSeconds = null,
                callTimeoutSeconds = null,
                maxErrorBodyChars = null,
            )
    }
}

private fun Int.atLeast(minimum: Int): Int? = takeIf { it >= minimum }

private fun isDuration(seconds: Double): Boolean = seconds in MIN_SECONDS..MAX_SECONDS

/** [text] as `major.minor.patch`, without a qualifier, or null when it is not a version. */
private fun versionOf(text: String): String? {
    val number = text.trim().substringBefore('-').substringBefore('+')
    if (!VERSION.matches(number)) return null
    val parts = number.split('.')
    return (parts + List(VERSION_PARTS - parts.size) { "0" }).joinToString(".")
}

/** The host of [link], or null when [link] is not an absolute `https` address without user information. */
private fun hostOfLink(link: String): String? {
    val uri =
        try {
            URI(link)
        } catch (_: URISyntaxException) {
            return null
        }
    val isSafe = uri.scheme.equals("https", ignoreCase = true) && uri.rawUserInfo == null
    return uri.host?.takeIf { isSafe && link.length <= MAX_LINK_CHARS }
}

private fun isOnVndb(host: String?): Boolean = host != null && ".$host".endsWith(".vndb.org", ignoreCase = true)
