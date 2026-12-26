package org.vndba.core.logging.scrub

private const val REDACTED = "<redacted>"
private const val MASKED_QUERY = "?<query>"
private const val MESSAGE_KEY = "value"
private const val LONG_SEGMENT_CHARS = 20

/**
 * The masking of the messages of the errors, the only place that masks them (`TEL-5`, ADR 0032). The masking is
 * stable: masking a text that is already masked changes nothing.
 */
object PhScrub {
    private val afterJsonInput = Regex("""(?s)JSON input:.*""")
    private val elementName = Regex("""(element with name )'[^']*'""")
    private val fromTheFirstJson = Regex("""(?s)[\[\{]\s*["\{\[].*""")
    private val jwt = Regex("""\beyJ[A-Za-z0-9_-]{5,}\.[A-Za-z0-9_-]{5,}\.[A-Za-z0-9_-]*""")
    private val authorization = Regex("""(?i)\b(proxy-)?authorization\s*[:=]\s*[^\r\n]*""")
    private val credentialAfterItsScheme = Regex("""(?i)\b(bearer|token)\s+[A-Za-z0-9._~+/=-]{8,}""")
    private val secretParameter = Regex("""(?i)\b(access_token|api[_-]?key|token|password|secret)=[^&\s]+""")
    private val url = Regex("""https?://[^\s'")>\]]+""")
    private val email = Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""")
    private val longWord = Regex("""[A-Za-z0-9_-]{20,}""")
    private val scheme = Regex("""^[A-Za-z][A-Za-z0-9+.-]*://""")

    /**
     * Masks an exception message with the nine rules. null gives null. The order matters: each rule reads the result of
     * the one before.
     */
    fun message(
        raw: String?,
        maxChars: Int,
    ): String? {
        if (raw == null) return null
        return raw
            .replace(afterJsonInput, "JSON input: $REDACTED")
            .replace(elementName, "$1'$REDACTED'")
            .replace(fromTheFirstJson, "<json>")
            .replace(jwt, REDACTED)
            .replace(authorization, "Authorization: $REDACTED")
            .replace(credentialAfterItsScheme, "$1 $REDACTED")
            .replace(secretParameter, "$1=$REDACTED")
            .replace(url) { maskUrl(it.value) }
            .replace(email, "<email>")
            .replace(longWord, REDACTED)
            .take(maxChars.coerceAtLeast(0))
            // A cut in the middle of a pair would leave half a character.
            .dropLastWhile { it.isHighSurrogate() }
    }

    /** Masks the path, the query and the credentials of a URL. Keeps the scheme, the host and the port. */
    fun maskUrl(url: String): String {
        val parts = split(url)
        return parts.origin + parts.path + parts.query
    }

    /** The masked path of a URL, without host and without query. At least "/". */
    fun maskPath(url: String): String = split(url).path.ifEmpty { "/" }

    /** Applies [message] to the `value` of each entry of an `$exception_list`. Returns a copy. */
    fun exceptionList(
        list: Any?,
        maxChars: Int,
    ): Any? = mapMessages(list) { message(it, maxChars) }

    /** Replaces the `value` of each entry of an `$exception_list` by `<redacted>`. Returns a copy. */
    fun redactedList(list: Any?): Any? = mapMessages(list) { REDACTED }

    /** The three masked parts of a URL. [origin] is the scheme, the host and the port, empty for a path alone. */
    private class UrlParts(
        val origin: String,
        val path: String,
        val query: String,
    )

    private fun split(url: String): UrlParts {
        val withoutFragment = url.substringBefore('#')
        val beforeQuery = withoutFragment.substringBefore('?')
        val prefix = scheme.find(beforeQuery)?.value.orEmpty()
        val rest = beforeQuery.removePrefix(prefix)
        val authority = if (prefix.isEmpty()) "" else rest.substringBefore('/')
        return UrlParts(
            origin = prefix + authority.substringAfterLast('@'),
            path = rest.removePrefix(authority).split('/').joinToString("/", transform = ::maskSegment),
            query = maskQuery(withoutFragment.removePrefix(beforeQuery)),
        )
    }

    private fun maskSegment(segment: String): String =
        when {
            segment.any { it.isDigit() } -> "<id>"
            segment.length >= LONG_SEGMENT_CHARS -> REDACTED
            else -> segment
        }

    /**
     * [query] starts with its `?`, or is empty when there is none. `?` alone stays, and so does `?<query`: it is what
     * the expression of a URL finds in a masked message, because it stops at `>`.
     */
    private fun maskQuery(query: String): String =
        if (query.length <= 1 || query == MASKED_QUERY.dropLast(1)) query else MASKED_QUERY

    private fun mapMessages(
        list: Any?,
        transform: (String) -> String?,
    ): Any? {
        if (list !is List<*>) return list
        return list.map { entry ->
            val message = (entry as? Map<*, *>)?.get(MESSAGE_KEY)
            if (entry is Map<*, *> && message is String) entry + (MESSAGE_KEY to transform(message)) else entry
        }
    }
}
