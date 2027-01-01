package org.vndba.domain.release

import io.mockk.every
import io.mockk.mockkClass
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.get
import org.koin.test.mock.MockProviderRule
import org.koin.test.mock.declareMock
import org.vndba.data.release.ReleaseRepository
import org.vndba.data.release.model.VnRelease
import org.vndba.data.vndetails.VnDetailsRepository
import org.vndba.data.vndetails.model.LinkedVn
import org.vndba.support.vndbmodel.ReleaseId
import org.vndba.support.vndbmodel.VnId

/** The Repositories are mocks (TEST-12), so nothing that `:app` provides is resolved. */
@OptIn(ExperimentalCoroutinesApi::class)
class ObserveReleasePageUseCaseTest : KoinTest {
    @get:Rule
    val koinRule = KoinTestRule.create { modules(releaseDomainModule) }

    @get:Rule
    val mockRule = MockProviderRule.create { mockkClass(it) }

    private val r17 = ReleaseId(17)
    private val v4 = VnId(4)
    private val own = MutableStateFlow<VnRelease?>(null)
    private val ofVn = MutableStateFlow<List<VnRelease>?>(null)
    private val vns = MutableStateFlow<List<LinkedVn>?>(null)
    private val linkedVn = LinkedVn(v4, "CLANNAD", null, null, null, null, null)

    @Before
    fun setUp() {
        declareMock<ReleaseRepository> {
            every { observeRelease(r17) } returns own
            every { observeReleases(v4) } returns ofVn
        }
        declareMock<VnDetailsRepository> { every { observeVnsOfRelease(r17) } returns vns }
    }

    @Test
    fun theCopyOfTheVisualNovelComesFirst() =
        runTest(UnconfinedTestDispatcher()) {
            val observe = get<ObserveReleasePageUseCase>()

            suspend fun assertPages(
                withFrom: ReleasePage?,
                withoutFrom: ReleasePage?,
            ) {
                assertEquals(withFrom, observe(r17, v4).first())
                assertEquals(withoutFrom, observe(r17, null).first())
            }

            assertPages(null, null)

            // The visual novel has other releases only, then this one too.
            ofVn.value = listOf(release(18, "Another"))
            assertPages(null, null)
            ofVn.value = listOf(release(18, "Another"), release(17, "Of the visual novel"))
            assertPages(ReleasePage(release(17, "Of the visual novel"), null), null)

            vns.value = listOf(linkedVn)
            assertPages(ReleasePage(release(17, "Of the visual novel"), listOf(linkedVn)), null)

            own.value = release(17, "Own")
            assertPages(ReleasePage(release(17, "Own"), listOf(linkedVn)), ReleasePage(release(17, "Own"), listOf(linkedVn)))
            vns.value = null
            assertPages(ReleasePage(release(17, "Own"), null), ReleasePage(release(17, "Own"), null))
        }

    @Test
    fun aChangeThatThePageDoesNotShowIsSilent() =
        runTest(UnconfinedTestDispatcher()) {
            own.value = release(17, "Own")
            val pages = mutableListOf<ReleasePage?>()
            backgroundScope.launch { get<ObserveReleasePageUseCase>()(r17, v4).toList(pages) }

            ofVn.value = listOf(release(17, "Of the visual novel"))

            assertEquals(1, pages.size)
        }

    private fun release(
        number: Int,
        title: String,
    ) = VnRelease(
        id = ReleaseId(number),
        title = title,
        alttitle = null,
        languages = emptyList(),
        platforms = emptyList(),
        media = emptyList(),
        released = null,
        minage = null,
        patch = null,
        freeware = null,
        uncensored = null,
        official = null,
        hasEro = null,
        voiced = null,
        resolution = null,
        engine = null,
        gtin = null,
        catalog = null,
        notes = null,
        vns = emptyList(),
        producers = emptyList(),
        extlinks = emptyList(),
        images = emptyList(),
    )
}
