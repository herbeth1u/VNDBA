package org.vndba.core.logging.scrub

/** The messages of the errors and what the masking makes of them, with 300 characters at most (lot LT, tests.md). */
internal object ScrubCorpus {
    const val MAX_CHARS = 300

    private const val TOKEN = "tttt-sssss-rrrrr-qqqq-ppppp-ooooo-nnnn"

    /** The input, then the result. */
    val pairs: List<Pair<String, String>> =
        listOf(
            "" to "",
            unchanged("Failed to connect"),
            "mail bob@example.org now" to "mail <email> now",
            "Authorization: Token $TOKEN" to "Authorization: <redacted>",
            "proxy-authorization=Basic abc" to "Authorization: <redacted>",
            "bad Token $TOKEN sent" to "bad Token <redacted> sent",
            "Bearer abcdefgh" to "Bearer <redacted>",
            unchanged("Bearer abcdefg"),
            "password=hunter2&x=1" to "password=<redacted>&x=1",
            "api_key=abc" to "api_key=<redacted>",
            "jwt eyJhbGciOi.eyJzdWIiOi.c2ln end" to "jwt <redacted> end",
            "GET https://api.vndb.org/kana/vn?q=clannad failed" to "GET https://api.vndb.org/kana/vn?<query> failed",
            "https://bob:pw@example.org/a" to "https://example.org/a",
            """Unexpected JSON token at offset 5 JSON input: {"id":"u1"}""" to
                "Unexpected JSON token at offset 5 JSON input: <redacted>",
            """got {"id":"u1"} here""" to "got <json>",
            "got [[1,2]]" to "got <json>",
            unchanged("index [3] out of bounds"),
            "MyEnum does not contain element with name 'secret title'" to
                "MyEnum does not contain element with name '<redacted>'",
            "id 0123456789abcdefghij end" to "id <redacted> end",
            unchanged("id 0123456789abcdefghi end"),
            unchanged("Unexpected status 418 for POST /vn"),
            unchanged("""Unable to resolve host "api.vndb.org""""),
            "line one\nAuthorization: x\nline three" to "line one\nAuthorization: <redacted>\nline three",
            "é".repeat(301) to "é".repeat(300),
            " ".repeat(299) + "\uD83D\uDE00" to " ".repeat(299),
            // Accepted leaks (TEL-5): a search term, and a body that is not JSON.
            unchanged("no result for clannad"),
            """Unexpected status 418 for POST /vn: {"id":"u1"}""" to "Unexpected status 418 for POST /vn: <json>",
            "Malformed response from POST /vn: JsonDecodingException: " +
                "Unexpected symbol 'S' in numeric literal at path: \$.id\nJSON input: {\"id\":\"SECRET\"}" to
                "Malformed response from POST /vn: <redacted>: " +
                "Unexpected symbol 'S' in numeric literal at path: \$.id\nJSON input: <redacted>",
            unchanged("Unexpected status 502 for GET /stats: Bad gateway"),
        )

    private fun unchanged(message: String): Pair<String, String> = message to message
}
