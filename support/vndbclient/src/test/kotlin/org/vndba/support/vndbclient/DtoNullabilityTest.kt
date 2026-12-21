package org.vndba.support.vndbclient

import kotlinx.serialization.json.JsonElement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.vndba.core.network.NetworkJson

/**
 * `VndbPage` declares `count` nullable: the documentation says it is present only when the query asked for it
 * (L3-I21, `docs/api/dto-nullability.md`).
 */
class DtoNullabilityTest {
    @Test
    fun aNullCountDecodesAsNull() {
        val page = NetworkJson.decodeFromString<VndbPage<JsonElement>>("""{"results":[],"more":false,"count":null}""")

        assertNull(page.count)
        assertEquals(emptyList<JsonElement>(), page.results)
    }

    @Test
    fun anAbsentCountDecodesAsNull() {
        val page = NetworkJson.decodeFromString<VndbPage<JsonElement>>("""{"results":[],"more":true}""")

        assertNull(page.count)
        assertEquals(true, page.more)
    }

    @Test
    fun aNullResultsListDecodesAsAnEmptyList() {
        val page = NetworkJson.decodeFromString<VndbPage<JsonElement>>("""{"results":null,"more":null}""")

        assertEquals(emptyList<JsonElement>(), page.results)
        assertEquals(false, page.more)
    }
}
