package org.vndba.domain.character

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
import org.vndba.data.character.CharacterRepository
import org.vndba.data.character.model.VnCharacter
import org.vndba.data.vndetails.VnDetailsRepository
import org.vndba.data.vndetails.model.CharacterVns
import org.vndba.data.vndetails.model.CharacterVoice
import org.vndba.data.vndetails.model.LinkedVn
import org.vndba.support.vndbmodel.CharacterId
import org.vndba.support.vndbmodel.VnId

/** The Repositories are mocks (TEST-12), so nothing that `:app` provides is resolved. */
@OptIn(ExperimentalCoroutinesApi::class)
class ObserveCharacterPageUseCaseTest : KoinTest {
    @get:Rule
    val koinRule = KoinTestRule.create { modules(characterDomainModule) }

    @get:Rule
    val mockRule = MockProviderRule.create { mockkClass(it) }

    private val c17 = CharacterId(17)
    private val v4 = VnId(4)
    private val own = MutableStateFlow<VnCharacter?>(null)
    private val ofVn = MutableStateFlow<List<VnCharacter>?>(null)
    private val vns = MutableStateFlow<CharacterVns?>(null)
    private val linkedVn = LinkedVn(v4, "CLANNAD", null, null, null, null, null)
    private val voice = CharacterVoice(v4, "Actor", null, null)

    @Before
    fun setUp() {
        declareMock<CharacterRepository> {
            every { observeCharacter(c17) } returns own
            every { observeCharacters(v4) } returns ofVn
        }
        declareMock<VnDetailsRepository> { every { observeVnsOfCharacter(c17) } returns vns }
    }

    @Test
    fun theCopyOfTheVisualNovelComesFirst() =
        runTest(UnconfinedTestDispatcher()) {
            val observe = get<ObserveCharacterPageUseCase>()

            suspend fun assertPages(
                withFrom: CharacterPage?,
                withoutFrom: CharacterPage?,
            ) {
                assertEquals(withFrom, observe(c17, v4).first())
                assertEquals(withoutFrom, observe(c17, null).first())
            }

            assertPages(null, null)

            // The visual novel has other characters only, then this one too.
            ofVn.value = listOf(character(18, "Another"))
            assertPages(null, null)
            ofVn.value = listOf(character(18, "Another"), character(17, "Of the visual novel"))
            assertPages(CharacterPage(character(17, "Of the visual novel"), null, emptyList()), null)

            vns.value = CharacterVns(listOf(linkedVn), listOf(voice))
            assertPages(CharacterPage(character(17, "Of the visual novel"), listOf(linkedVn), listOf(voice)), null)

            own.value = character(17, "Own")
            assertPages(CharacterPage(character(17, "Own"), listOf(linkedVn), listOf(voice)), CharacterPage(character(17, "Own"), listOf(linkedVn), listOf(voice)))
            vns.value = null
            assertPages(CharacterPage(character(17, "Own"), null, emptyList()), CharacterPage(character(17, "Own"), null, emptyList()))
        }

    @Test
    fun aChangeThatThePageDoesNotShowIsSilent() =
        runTest(UnconfinedTestDispatcher()) {
            own.value = character(17, "Own")
            val pages = mutableListOf<CharacterPage?>()
            backgroundScope.launch { get<ObserveCharacterPageUseCase>()(c17, v4).toList(pages) }

            ofVn.value = listOf(character(17, "Of the visual novel"))

            assertEquals(1, pages.size)
        }

    private fun character(
        number: Int,
        name: String,
    ) = VnCharacter(
        id = CharacterId(number),
        name = name,
        original = null,
        aliases = emptyList(),
        description = null,
        image = null,
        sex = emptyList(),
        gender = emptyList(),
        age = null,
        birthday = null,
        bloodType = null,
        height = null,
        weight = null,
        bust = null,
        waist = null,
        hips = null,
        cup = null,
        traits = emptyList(),
        vns = emptyList(),
    )
}
