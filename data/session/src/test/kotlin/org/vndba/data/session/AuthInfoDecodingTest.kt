package org.vndba.data.session

import kotlinx.serialization.decodeFromString
import org.junit.Assert.assertEquals
import org.junit.Test
import org.vndba.core.network.NetworkJson
import org.vndba.core.testing.fixture
import org.vndba.data.session.remote.AuthInfoDto

class AuthInfoDecodingTest {
    @Test
    fun decodesIdUsernameAndPermissions() {
        val dto = NetworkJson.decodeFromString<AuthInfoDto>(fixture("edge-authinfo.json"))

        assertEquals(AuthInfoDto("u0", "fixture-user", listOf("listread", "listwrite")), dto)
    }

    @Test
    fun permissionsDefaultToEmpty() {
        val dto = NetworkJson.decodeFromString<AuthInfoDto>("""{"id":"u0","username":"fixture-user"}""")

        assertEquals(emptyList<String>(), dto.permissions)
    }
}
