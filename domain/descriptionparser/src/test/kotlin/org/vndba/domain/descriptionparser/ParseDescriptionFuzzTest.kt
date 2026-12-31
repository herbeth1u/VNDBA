package org.vndba.domain.descriptionparser

import org.junit.Rule
import org.junit.Test
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.inject
import kotlin.random.Random

private const val TEXTS = 20_000
private const val SEED = 2026
private const val MAX_FRAGMENTS = 30

private val TAG_FRAGMENTS =
    (
        "[b] [/b] [i] [/i] [u] [/u] [s] [/s] [B] [/B] [spoiler] [/spoiler] [quote] [/quote] [code] [/code] " +
            "[raw] [/raw] [url=/c1] [url=https://a.org/b] [url= [/url] [url] [From [ ]"
    ).split(" ")

private val TEXT_FRAGMENTS =
    listOf(" ", "  ", "\n", "\n\n\n", "\r\n", "a", "é", "_", "-", ".") +
        listOf("v17", "v0", "d9#4.2", "https://vndb.org/v17", "http://a.org.")

/** `LP-I1`, `LP-I2` and `LP-I3`. The seed is fixed: the texts are the same on every machine. */
class ParseDescriptionFuzzTest : KoinTest {
    @get:Rule
    val koinRule = KoinTestRule.create { modules(descriptionParserDomainModule) }

    private val parse: ParseDescriptionUseCase by inject()

    @Test
    fun anyTextIsParsed() {
        val random = Random(SEED)
        val fragments = TAG_FRAGMENTS + TEXT_FRAGMENTS
        repeat(TEXTS) {
            val raw =
                List(random.nextInt(1, MAX_FRAGMENTS + 1)) { fragments.random(random) }.joinToString("")
            // Any failure, an exception included, says which text it comes from.
            runCatching {
                val parts = parse(raw)
                assertKeepsTheText(raw, parts)
                assertIsTidy(parts)
            }.onFailure { throw AssertionError("Source: $raw", it) }
        }
    }
}
