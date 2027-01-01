package org.vndba.data.config.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** `LT-I8`: what each flag accepts, and that a configuration is always complete and accepted. */
class ConfigValuesTest {
    /** Each input of [cases], alone in a [ConfigValues], gives its result, and a second check changes nothing. */
    private fun <T> check(
        write: ConfigValues.(T) -> ConfigValues,
        read: (ConfigValues) -> T?,
        vararg cases: Pair<T, T?>,
    ) {
        for ((input, expected) in cases) {
            val checked = ConfigValues.Empty.write(input).checked()
            assertEquals("[$input]", expected, read(checked))
            assertEquals("[$input] alone", expected == null, checked.isEmpty)
            assertEquals("[$input] twice", checked, checked.checked())
        }
    }

    @Test
    fun theBoundsOfEachFlag() {
        checkTheNumbers()
        checkTheNumbersOfTheClient()
        checkTheTexts()
        checkTheLists()
    }

    private fun checkTheNumbers() {
        check({ copy(errorSampleRate = it) }, { it.errorSampleRate }, 0.5 to 0.5, -1.0 to 0.0, 7.0 to 1.0, Double.NaN to null)
        check({ copy(maxMessageChars = it) }, { it.maxMessageChars }, 300 to 300, 49 to 50, 1_001 to 1_000)
        check({ copy(maxErrorsPerProcess = it) }, { it.maxErrorsPerProcess }, 0 to 0, 20 to 20, -1 to null)
        check({ copy(listFreshSeconds = it) }, { it.listFreshSeconds }, 60 to 60, 59 to null)
        check({ copy(listFullReadSeconds = it) }, { it.listFullReadSeconds }, 3_600 to 3_600, 3_599 to null)
        check(
            { copy(detailsFreshSeconds = it) },
            { it.detailsFreshSeconds },
            3_600 to 3_600,
            Int.MAX_VALUE to Int.MAX_VALUE,
            3_599 to null,
            0 to null,
            -1 to null,
        )
        check(
            { copy(releasesFreshSeconds = it) },
            { it.releasesFreshSeconds },
            3_600 to 3_600,
            Int.MAX_VALUE to Int.MAX_VALUE,
            3_599 to null,
            0 to null,
            -1 to null,
        )
    }

    private fun checkTheTexts() {
        check(
            { copy(minSupportedAppVersion = it) },
            { it.minSupportedAppVersion },
            "5" to "5.0.0",
            " 5.1 " to "5.1.0",
            "5.0.1-rc1" to "5.0.1",
            "5.0.1+7" to "5.0.1",
            "v5" to null,
            "5.0.0.1" to null,
            "5." to null,
            "" to null,
        )
        check(
            { copy(privacyPolicyUrl = it) },
            { it.privacyPolicyUrl },
            "https://example.org/p" to "https://example.org/p",
            "HTTPS://example.org" to "HTTPS://example.org",
            linkOf(2_048) to linkOf(2_048),
            linkOf(2_049) to null,
            "http://example.org" to null,
            "https://" to null,
            "https://u@example.org" to null,
            "example.org" to null,
            "" to null,
        )
        check(
            { copy(tokenPageUrl = it) },
            { it.tokenPageUrl },
            "https://vndb.org/u/tokens" to "https://vndb.org/u/tokens",
            "https://beta.vndb.org/x" to "https://beta.vndb.org/x",
            "https://evilvndb.org" to null,
            "https://vndb.org.evil.org" to null,
            "https://evil.org/vndb.org" to null,
            "https://vndb.org@evil.org" to null,
            "http://vndb.org" to null,
        )
    }

    private fun checkTheLists() {
        check(
            { copy(genres = it) },
            { it.genres },
            listOf("A", " ", "B") to listOf("A", "B"),
            listOf("A\nB", "C") to listOf("C"),
            emptyList<String>() to null,
            listOf(" ") to null,
        )
        check(
            { copy(backoffSeconds = it) },
            { it.backoffSeconds },
            listOf(2.0, 4.0, 8.0) to listOf(2.0, 4.0, 8.0),
            listOf(0.5) to listOf(0.5),
            listOf(0.001) to listOf(0.001),
            emptyList<Double>() to emptyList(),
            listOf(0.0) to null,
            // The client reads it as a wait of zero, which it refuses.
            listOf(1e-12) to null,
            listOf(2.0, -1.0) to null,
            listOf(2_147_484.0) to null,
        )
    }

    private fun checkTheNumbersOfTheClient() {
        check({ copy(maxErrorBodyChars = it) }, { it.maxErrorBodyChars }, 0 to 0, -1 to null)
        check({ copy(maxRetries = it) }, { it.maxRetries }, 0 to 0, -1 to null)
        check({ copy(maxRetryAfterSeconds = it) }, { it.maxRetryAfterSeconds }, 0 to 0, -1 to null)

        check({ copy(bucketCapacity = it) }, { it.bucketCapacity }, 1 to 1, 0 to null)
        check({ copy(bucketRefillMs = it) }, { it.bucketRefillMs }, 1 to 1, 0 to null)
        check({ copy(maxPages = it) }, { it.maxPages }, 1 to 1, 0 to null)
        check({ copy(maxResultsPerPage = it) }, { it.maxResultsPerPage }, 1 to 1, 0 to null)
        check({ copy(maxFilterPredicates = it) }, { it.maxFilterPredicates }, 1 to 1, 0 to null)
        check({ copy(maxIdsInOr = it) }, { it.maxIdsInOr }, 1 to 1, 0 to null)

        val timeouts = arrayOf(0.001 to 0.001, 2_147_483.0 to 2_147_483.0, 0.0 to null, 2_147_484.0 to null, Double.NaN to null)
        check({ copy(connectTimeoutSeconds = it) }, { it.connectTimeoutSeconds }, *timeouts)
        check({ copy(socketTimeoutSeconds = it) }, { it.socketTimeoutSeconds }, *timeouts)
        check({ copy(callTimeoutSeconds = it) }, { it.callTimeoutSeconds }, 0.0 to 0.0, 0.001 to 0.001, -1.0 to null, 0.0005 to null)
    }

    private fun linkOf(length: Int): String = "https://example.org/".padEnd(length, 'a')

    @Test
    fun randomValuesGiveAConfigurationThatIsAccepted() {
        val random = Random(20261226)
        repeat(500) {
            val config = random.values().checked().toRemoteConfig()

            val client = config.vndbClient
            val message = "$config"
            assertTrue(message, config.errorSampleRate in 0.0..1.0)
            assertTrue(message, config.maxMessageChars in 50..1_000)
            assertTrue(message, config.maxErrorsPerProcess >= 0)
            assertTrue(message, config.minSupportedAppVersion?.matches(Regex("""\d+\.\d+\.\d+""")) != false)
            assertTrue(message, config.privacyPolicyUrl.startsWith("https://", ignoreCase = true))
            assertTrue(message, config.tokenPageUrl.startsWith("https://vndb.org/"))
            assertTrue(message, config.genres.isNotEmpty() && config.genres.none { it.isBlank() })
            assertTrue(message, config.listFreshSeconds >= 60 && config.listFullReadSeconds >= 3_600)
            assertTrue(message, config.detailsFreshSeconds >= 3_600)
            assertTrue(message, config.releasesFreshSeconds >= 3_600)
            assertTrue(message, listOf(client.maxRetries, client.maxRetryAfterSeconds, client.maxErrorBodyChars).all { it >= 0 })
            assertTrue(
                message,
                listOf(
                    client.bucketCapacity,
                    client.bucketRefillMs,
                    client.maxPages,
                    client.maxResultsPerPage,
                    client.maxFilterPredicates,
                    client.maxIdsInOr,
                ).all { it >= 1 },
            )
            assertTrue(message, client.backoffSeconds.size >= client.maxRetries)
            assertTrue(message, client.backoffSeconds.all { it in 0.001..2_147_483.0 })
            assertTrue(message, listOf(client.connectTimeoutSeconds, client.socketTimeoutSeconds).all { it in 0.001..2_147_483.0 })
            assertTrue(message, client.callTimeoutSeconds == 0.0 || client.callTimeoutSeconds in 0.001..2_147_483.0)
        }
    }

    @Test
    fun onlyValuesThatAreAllNullAreEmpty() {
        assertTrue(ConfigValues.Empty.isEmpty)
        assertEquals(RemoteConfig.Default, ConfigValues.Empty.toRemoteConfig())
        assertFalse(ConfigValues.Empty.copy(backoffSeconds = emptyList()).isEmpty)
    }

    private fun Random.int(): Int? = listOf(null, -1, 0, 1, nextInt(0, 6), nextInt(), Int.MAX_VALUE, Int.MIN_VALUE).random(this)

    private fun Random.double(): Double? = listOf(null, 0.0, 1e-12, nextDouble(), nextDouble(-1e7, 1e7), Double.NaN, Double.POSITIVE_INFINITY, -Double.MAX_VALUE).random(this)

    private fun Random.text(): String? = listOf(null, "", " ", "5.1", "x".repeat(nextInt(0, 9)), "https://vndb.org/a", "https://a b", "https://").random(this)

    private fun <T : Any> Random.list(entry: () -> T?): List<T>? = if (nextInt(4) == 0) null else List(nextInt(0, 5)) { entry() }.filterNotNull()

    private fun Random.values(): ConfigValues =
        ConfigValues(
            errorSampleRate = double(),
            maxMessageChars = int(),
            maxErrorsPerProcess = int(),
            minSupportedAppVersion = text(),
            privacyPolicyUrl = text(),
            tokenPageUrl = text(),
            genres = list { text() },
            listFreshSeconds = int(),
            listFullReadSeconds = int(),
            detailsFreshSeconds = int(),
            releasesFreshSeconds = int(),
            bucketCapacity = int(),
            bucketRefillMs = int(),
            maxRetries = int(),
            backoffSeconds = list { double() },
            maxRetryAfterSeconds = int(),
            maxPages = int(),
            maxResultsPerPage = int(),
            maxFilterPredicates = int(),
            maxIdsInOr = int(),
            connectTimeoutSeconds = double(),
            socketTimeoutSeconds = double(),
            callTimeoutSeconds = double(),
            maxErrorBodyChars = int(),
        )
}
