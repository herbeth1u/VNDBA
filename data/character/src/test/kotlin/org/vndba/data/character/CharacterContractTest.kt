package org.vndba.data.character

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.inject
import org.vndba.data.character.remote.CHARACTER_DETAILS
import org.vndba.data.character.remote.CharacterDto
import org.vndba.data.character.remote.CharacterRemoteDataSource
import org.vndba.support.vndbclient.CharacterSort
import org.vndba.support.vndbclient.VnOfFilter
import org.vndba.support.vndbclient.VndbApi
import org.vndba.support.vndbclient.characterQuery
import org.vndba.support.vndbmodel.CharacterId
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbtesting.liveVndbModule

/** Runs against the real API, only by `./gradlew contractTest` (`API-TEST-3`). No token needed, 1 request per test. */
class CharacterContractTest : KoinTest {
    @get:Rule
    val koinRule =
        KoinTestRule.create {
            modules(characterDataModule)
            modules(liveVndbModule())
        }

    private val api: VndbApi by inject()
    private val remote: CharacterRemoteDataSource by inject()

    @Test
    fun charactersOfV4StillDecode() =
        runBlocking {
            val query = characterQuery(CHARACTER_DETAILS, VnOfFilter(VnId(4)), CharacterSort.Id, results = 3)

            val page = api.query<CharacterDto>(query)

            assertEquals(3, page.results.size)
        }

    @Test
    fun aCharacter() =
        runBlocking {
            val character = remote.fetchCharacter(CharacterId(190))!!

            assertEquals(CharacterId(190), character.id)
            assertTrue("no trait", character.traits.isNotEmpty())
            assertTrue("a trait without `sexual`", character.traits.all { it.sexual != null })
        }
}
