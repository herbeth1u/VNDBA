package org.vndba.data.vndetails

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.inject
import org.vndba.data.vndetails.remote.VnDetailsRemoteDataSource
import org.vndba.support.vndbmodel.CharacterId
import org.vndba.support.vndbmodel.ReleaseId
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbtesting.liveVndbModule

/** Runs against the real API, only by `./gradlew contractTest` (`API-TEST-3`). No token needed, one or two requests per test. */
class VnDetailsContractTest : KoinTest {
    @get:Rule
    val koinRule =
        KoinTestRule.create {
            modules(vnDetailsDataModule)
            modules(liveVndbModule())
        }

    private val remote: VnDetailsRemoteDataSource by inject()

    @Test
    fun v4DetailsStillDecode() =
        runBlocking {
            val details = remote.fetchDetails(VnId(4))

            assertNotNull(details)
            assertEquals("CLANNAD", details!!.summary.title)
            assertEquals(false, details.tags.tags.isEmpty())
        }

    @Test
    fun sparseVnStillDecodes() =
        runBlocking {
            val details = remote.fetchDetails(VnId(71586))

            assertNotNull(details)
            assertEquals(VnId(71586), details!!.summary.id)
        }

    @Test
    fun theLinkedVisualNovels() =
        runBlocking {
            val c190 = CharacterId(190)
            val ofCharacter = remote.vnsOfCharacter(c190).toList().flatMap { it.results }
            val ofRelease = remote.vnsOfRelease(ReleaseId(711)).toList().flatMap { it.results }

            assertTrue("v4 is not one of $ofCharacter", ofCharacter.any { it.id == VnId(4) })
            assertTrue("no voice of c190", ofCharacter.any { vn -> vn.va.any { it.character?.id == c190 && it.staff?.name != null } })
            assertTrue("no cover", ofRelease.isNotEmpty() && ofRelease.all { it.image?.url != null })
        }

    @Test
    fun theRelationsOfV4HaveALength() =
        runBlocking {
            val relations = remote.fetchDetails(VnId(4))!!.relations.relations

            assertTrue("no relation has a length", relations.any { it.length != null || it.lengthMinutes != null })
        }

    @Test
    fun anUnknownVnGivesNull() =
        runBlocking {
            // Seven digits: the API answers a 400 for an id of eight digits or more (errata E11).
            assertNull(remote.fetchDetails(VnId(9_999_999)))
        }
}
