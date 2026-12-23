package org.vndba.data.stats

import org.junit.Assert.assertNull
import org.junit.Test
import org.vndba.core.network.NetworkJson
import org.vndba.core.testing.fixture
import org.vndba.data.stats.remote.StatsDto

/**
 * The documentation of `GET /stats` has an example and no table of members, so the seven counters are `doc silent`
 * and nullable (L3-I21, `docs/api/dto-nullability.md`).
 */
class DtoNullabilityTest {
    @Test
    fun everyCounterDecodesAsNull() {
        val dto = NetworkJson.decodeFromString<StatsDto>(fixture("edge-stats-nulls.json"))

        assertNull(dto.vn)
        assertNull(dto.chars)
        assertNull(dto.producers)
        assertNull(dto.releases)
        assertNull(dto.staff)
        assertNull(dto.tags)
        assertNull(dto.traits)
    }
}
