package org.vndba.domain.descriptionparser

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.inject
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

private const val API = "https://api.vndb.org/kana"
private const val HTTP_OK = 200
private const val RESULTS = 100
private const val MIN_DESCRIPTIONS = 300
private val CONNECT_TIMEOUT = Duration.ofSeconds(10)
private val REQUEST_TIMEOUT = Duration.ofSeconds(15)

/** The ids of the texts whose page on `vndb.org` shows the same tag. Skips only the check on the visible tags. */
private val MALFORMED: Set<String> = emptySet()

private val VERBATIM = Regex("\\[(?:raw|code)]", RegexOption.IGNORE_CASE)

/**
 * `LP-I4`. Runs against the real API, only by `./gradlew contractTest` (`API-TEST-3`). No token needed.
 *
 * When an id fails, compare the text with its page on `vndb.org`: if VNDB shows the same tag, the id goes to
 * [MALFORMED], else the parser is wrong.
 */
class DescriptionContractTest : KoinTest {
    @get:Rule
    val koinRule = KoinTestRule.create { modules(descriptionParserDomainModule) }

    private val parse: ParseDescriptionUseCase by inject()

    private val client = HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build()

    @Test
    fun theRealDescriptionsAreReadWhole() {
        val entries =
            (1..3).flatMap { page ->
                post(
                    "/vn",
                    """{"fields":"description","sort":"votecount","reverse":true,"results":$RESULTS,"page":$page}""",
                )
            } + post("/character", """{"fields":"description","sort":"id","results":$RESULTS,"page":1}""")

        val descriptions =
            entries.mapNotNull { entry ->
                val description = entry["description"]?.jsonPrimitive?.contentOrNull
                description?.let { entry.getValue("id").jsonPrimitive.content to it }
            }
        println("${entries.size} entries, ${descriptions.size} descriptions")
        assertTrue("${descriptions.size} descriptions", descriptions.size >= MIN_DESCRIPTIONS)

        val failures =
            descriptions.mapNotNull { (id, raw) ->
                runCatching { assertIsReadWhole(id, raw) }.exceptionOrNull()?.let { "$id: $it" }
            }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    private fun assertIsReadWhole(
        id: String,
        raw: String,
    ) {
        val parts = parse(raw)
        assertKeepsTheText(raw, parts)
        assertIsTidy(parts)
        if (id !in MALFORMED && !VERBATIM.containsMatchIn(raw)) {
            assertFalse("a visible tag: $parts", parts.allTexts().any { TAGS.containsMatchIn(it.text) })
        }
    }

    private fun post(
        path: String,
        body: String,
    ): List<JsonObject> {
        val request =
            HttpRequest
                .newBuilder(URI.create(API + path))
                .timeout(REQUEST_TIMEOUT)
                .header("Content-Type", "application/json")
                .header("User-Agent", "VNDBA-contract-test")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build()
        val response = client.send(request, HttpResponse.BodyHandlers.ofString())
        assertEquals("POST $path", HTTP_OK, response.statusCode())
        val results =
            Json
                .parseToJsonElement(response.body())
                .jsonObject
                .getValue("results")
                .jsonArray
        assertEquals("POST $path", RESULTS, results.size)
        return results.map { it.jsonObject }
    }
}
