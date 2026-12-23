package org.vndba.data.session

import org.junit.Assert.assertEquals
import org.junit.Test
import org.vndba.core.network.NetworkJson
import org.vndba.core.testing.fixture
import org.vndba.data.session.remote.AuthInfoDto

/**
 * `AuthInfoDto` has no nullable value (L3-I21, `docs/api/dto-nullability.md`): the three members are described and
 * not marked nullable. A `null` list decodes to the empty default because `NetworkJson` coerces it, so a response
 * that omits the permissions never fails.
 */
class DtoNullabilityTest {
    @Test
    fun aNullPermissionListDecodesAsAnEmptyList() {
        val dto = NetworkJson.decodeFromString<AuthInfoDto>(fixture("edge-authinfo-nulls.json"))

        assertEquals("u1", dto.id)
        assertEquals("someone", dto.username)
        assertEquals(emptyList<String>(), dto.permissions)
    }
}
