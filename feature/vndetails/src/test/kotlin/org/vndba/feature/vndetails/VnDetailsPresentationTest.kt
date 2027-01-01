package org.vndba.feature.vndetails

import androidx.annotation.StringRes
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.data.preferences.model.SexualLevel
import org.vndba.data.preferences.model.TitlesLanguage
import org.vndba.data.preferences.model.UserPreferences
import org.vndba.data.preferences.model.ViolenceLevel
import org.vndba.data.vndetails.model.DevStatus
import org.vndba.data.vndetails.model.Developer
import org.vndba.data.vndetails.model.Screenshot
import org.vndba.data.vndetails.model.VnDetails
import org.vndba.data.vndetails.model.VnSummary
import org.vndba.domain.descriptionparser.DescriptionPart
import org.vndba.domain.descriptionparser.DescriptionStyle
import org.vndba.domain.designsystem.gallery.GalleryImageUi
import org.vndba.domain.designsystem.message.UiText
import org.vndba.domain.designsystem.page.LinkUi
import org.vndba.domain.designsystem.text.TextPassageUi
import org.vndba.domain.designsystem.text.TextRunUi
import org.vndba.domain.designsystem.text.TextStyleUi
import org.vndba.domain.designsystem.vote.VoteTone
import org.vndba.domain.vnformatting.nameText
import org.vndba.domain.vnformatting.yearText
import org.vndba.support.vndbmodel.ExtLink
import org.vndba.support.vndbmodel.ImageSize
import org.vndba.support.vndbmodel.Language
import org.vndba.support.vndbmodel.LengthBand
import org.vndba.support.vndbmodel.Released
import org.vndba.support.vndbmodel.VnId
import org.vndba.support.vndbmodel.VnImage
import org.vndba.support.vndbmodel.VnTitle

private const val RELEASE_TILE = 0
private const val LENGTH_TILE = 1
private const val VOTES_TILE = 2
private const val POPULARITY_TILE = 3

class VnDetailsPresentationTest {
    private val romanized = UserPreferences.Default.copy(titlesLanguage = TitlesLanguage.Romanized)
    private val original = UserPreferences.Default.copy(titlesLanguage = TitlesLanguage.Original)
    private val fullDate = Released.FullDate(2004, 4, 28)
    private val noDescription = emptyList<DescriptionPart>()

    private fun summaryUi(
        details: VnDetails,
        preferences: UserPreferences = romanized,
        description: List<DescriptionPart> = noDescription,
    ) = pageOf(VnId(17), details, description, preferences).summary

    private fun tile(
        index: Int,
        summary: VnSummary,
    ) = summaryUi(detailsOf(summary)).tiles[index]

    private fun text(
        @StringRes id: Int,
        vararg args: String,
    ) = UiText.Resource(id, persistentListOf(*args))

    @Test
    fun theTitles() {
        val titles = listOf("CLANNAD -クラナド-", "Clannad", "클라나드", "클라나드", " ").map(::title)
        val developers =
            listOf(
                Developer(id = "p24", name = "Key", original = "鍵", type = null),
                Developer(id = "p25", name = "VisualArt's", original = null, type = null),
            )
        val summary =
            summaryOf(title = "Clannad", alttitle = "CLANNAD -クラナド-", titles = titles, developers = developers)
                .copy(aliases = listOf("クラナド", "", "団子大家族"))

        val inRomaji = summaryUi(detailsOf(summary))
        assertEquals("Clannad", inRomaji.title)
        assertEquals("CLANNAD -クラナド- • 클라나드", inRomaji.otherTitles)
        assertEquals(text(R.string.vndetails_aliases, "クラナド, 団子大家族"), inRomaji.aliases)
        assertEquals(text(R.string.vndetails_developers, "Key, VisualArt's"), inRomaji.developers)

        val inOriginal = summaryUi(detailsOf(summary), original)
        assertEquals("CLANNAD -クラナド-", inOriginal.title)
        assertEquals("Clannad • 클라나드", inOriginal.otherTitles)
        assertEquals(text(R.string.vndetails_developers, "鍵, VisualArt's"), inOriginal.developers)

        val bare = summaryUi(detailsOf(summaryOf(title = "Clannad", titles = listOf(title("Clannad")))))
        assertNull(bare.otherTitles)
        assertNull(bare.aliases)
        assertNull(bare.developers)
    }

    @Test
    fun theReleaseDate() {
        val released = text(R.string.vndetails_released)
        val expected =
            mapOf(
                fullDate to UiText.Plain("2004-04-28"),
                Released.YearAndMonth(2004, 4) to UiText.Plain("2004-04"),
                Released.YearOnly(2004) to UiText.Plain("2004"),
                Released.Tba to Released.Tba.yearText(),
                Released.Unrecognised("soon") to text(R.string.vndetails_unknown),
                null to text(R.string.vndetails_unknown),
            )
        for ((date, value) in expected) {
            assertEquals("$date", InfoTileUi(value!!, released), tile(RELEASE_TILE, summaryOf(released = date)))
        }
    }

    @Test
    fun theDevelopmentStatus() {
        val dates = listOf(fullDate, Released.YearOnly(2030), Released.Tba, Released.Unrecognised("soon"), null)
        val texts = listOf(UiText.Plain("2004-04-28"), UiText.Plain("2030"), Released.Tba.yearText()!!, null, null)
        val labels =
            mapOf(
                DevStatus.Known.InDevelopment to R.string.vndetails_in_development,
                DevStatus.Known.Cancelled to R.string.vndetails_cancelled,
                DevStatus.Known.Finished to R.string.vndetails_released,
                DevStatus.Unrecognised(9) to R.string.vndetails_released,
                null to R.string.vndetails_released,
            )
        for ((status, label) in labels) {
            val noDate =
                if (label == R.string.vndetails_released) R.string.vndetails_unknown else R.string.vndetails_no_release_date
            dates.zip(texts).forEach { (date, value) ->
                assertEquals(
                    "$status, $date",
                    InfoTileUi(value ?: text(noDate), text(label)),
                    tile(RELEASE_TILE, summaryOf(released = date, devstatus = status)),
                )
            }
        }
    }

    @Test
    fun theLength() {
        val times =
            mapOf(
                45 to text(R.string.vndetails_minutes, "45"),
                59 to text(R.string.vndetails_minutes, "59"),
                60 to text(R.string.vndetails_hours, "1"),
                61 to text(R.string.vndetails_hours_minutes, "1", "1"),
                120 to text(R.string.vndetails_hours, "2"),
                4_694 to text(R.string.vndetails_hours_minutes, "78", "14"),
            )
        for ((minutes, value) in times) {
            val name = LengthBand.of(length = null, lengthMinutes = minutes)!!.nameText()
            assertEquals("$minutes", InfoTileUi(value, name), tile(LENGTH_TILE, summaryOf(lengthMinutes = minutes)))
        }

        val length = text(R.string.vndetails_length)
        assertEquals(
            InfoTileUi(LengthBand.Medium.nameText(), length),
            tile(LENGTH_TILE, summaryOf(length = 3)),
        )
        val noMinutes = summaryOf(length = 3, lengthMinutes = 0)
        assertEquals(InfoTileUi(LengthBand.Medium.nameText(), length), tile(LENGTH_TILE, noMinutes))
        for (category in listOf(null, 0, 6)) {
            assertEquals(
                "$category",
                InfoTileUi(text(R.string.vndetails_unknown), length),
                tile(LENGTH_TILE, summaryOf(length = category)),
            )
        }
    }

    /** `ARCH-STATE-24`: the page has its own types. */
    @Test
    fun theDescription() {
        fun shown(vararg parts: DescriptionPart) = summaryUi(detailsOf(), description = parts.toList()).description?.passages

        fun part(
            text: String,
            vararg styles: DescriptionStyle,
        ) = DescriptionPart.Text(text, styles.toSet())

        fun passage(vararg runs: TextRunUi) = TextPassageUi(persistentListOf(*runs))

        fun spoiler(vararg runs: TextRunUi) = TextPassageUi(persistentListOf(*runs), isSpoiler = true)

        assertNull(shown())
        assertEquals(listOf(passage(TextRunUi("a"))), shown(part("a")))
        assertEquals(
            listOf(
                passage(TextRunUi("a", persistentSetOf(TextStyleUi.Bold)), TextRunUi(" b ")),
                spoiler(TextRunUi("c"), TextRunUi("d", persistentSetOf(TextStyleUi.Italic))),
                spoiler(TextRunUi("e")),
                passage(TextRunUi(" z")),
            ),
            shown(
                part("a", DescriptionStyle.Bold),
                part(" b "),
                DescriptionPart.Spoiler(listOf(part("c"), part("d", DescriptionStyle.Italic))),
                DescriptionPart.Spoiler(listOf(part("e"))),
                part(" z"),
            ),
        )

        val styles =
            mapOf(
                DescriptionStyle.Bold to TextStyleUi.Bold,
                DescriptionStyle.Italic to TextStyleUi.Italic,
                DescriptionStyle.Underline to TextStyleUi.Underline,
                DescriptionStyle.Strikethrough to TextStyleUi.Strikethrough,
                DescriptionStyle.Quote to TextStyleUi.Quote,
                DescriptionStyle.Code to TextStyleUi.Code,
            )
        assertEquals(DescriptionStyle.entries.toSet(), styles.keys)
        for ((style, expected) in styles) {
            assertEquals(listOf(passage(TextRunUi("a", persistentSetOf(expected)))), shown(part("a", style)))
        }

        val link = "https://vndb.org/v17"
        assertEquals(listOf(passage(TextRunUi("a", link = link))), shown(DescriptionPart.Text("a", link = link)))
    }

    @Test
    fun theVotes() {
        val shown =
            mapOf(
                87.3 to ("8.73" to VoteTone.High),
                39.96 to ("4.00" to VoteTone.Medium),
                39.94 to ("3.99" to VoteTone.Low),
                69.94 to ("6.99" to VoteTone.Medium),
                69.96 to ("7.00" to VoteTone.High),
            )
        for ((rating, expected) in shown) {
            val tile = tile(VOTES_TILE, summaryOf(rating = rating))
            assertEquals("$rating", UiText.Plain(expected.first), tile.value)
            assertEquals("$rating", expected.second, tile.level?.tone)
            assertEquals("$rating", (rating / 100).toFloat(), tile.level?.fraction)
        }

        val noRating = tile(VOTES_TILE, summaryOf(rating = null))
        assertEquals(text(R.string.vndetails_no_rating), noRating.value)
        assertNull(noRating.level)

        val counts = mapOf(null to (0 to "0"), 1 to (1 to "1"), 11_748 to (11_748 to "11,748"))
        for ((votes, expected) in counts) {
            val (quantity, number) = expected
            assertEquals(
                UiText.Plural(R.plurals.vndetails_votes, quantity, persistentListOf(number)),
                tile(VOTES_TILE, summaryOf(votecount = votes)).label,
            )
        }
    }

    @Test
    fun thePopularity() {
        val exact = R.string.vndetails_percent
        val below = R.string.vndetails_percent_below
        val shown =
            listOf(
                Triple(null, text(exact, "0"), null),
                Triple(0, text(exact, "0"), null),
                Triple(1, text(below, "1"), null),
                Triple(149, text(below, "1"), null),
                Triple(150, text(exact, "1"), VoteTone.Medium),
                Triple(1_424, text(exact, "9"), VoteTone.Medium),
                Triple(1_425, text(exact, "10"), VoteTone.High),
                Triple(11_748, text(exact, "78"), VoteTone.High),
                Triple(15_000, text(exact, "100"), VoteTone.High),
                Triple(20_000, text(exact, "100"), VoteTone.High),
            )
        for ((votes, value, tone) in shown) {
            val tile = tile(POPULARITY_TILE, summaryOf(votecount = votes))
            assertEquals("$votes", value, tile.value)
            assertEquals("$votes", tone, tile.level?.tone)
            assertTrue("$votes", tile.level!!.fraction in 0f..1f)
        }
        assertEquals(1f, tile(POPULARITY_TILE, summaryOf(votecount = 20_000)).level?.fraction)
        assertEquals(0f, tile(POPULARITY_TILE, summaryOf(votecount = null)).level?.fraction)
    }

    @Test
    fun theLinks() {
        fun link(
            url: String,
            label: String? = null,
            name: String? = null,
        ) = ExtLink(url = url, label = label, name = name, id = null)

        val links =
            listOf(
                link("https://a.example/1", label = "Steam", name = "steam"),
                link("https://b.example/2", label = " ", name = "wikidata"),
                link("HTTP://user@c.example:8080/3"),
                link("https://d.example/4", label = "Steam"),
                link("https://e.example/5", label = "Steam"),
                link("ftp://f.example/6", label = "FTP"),
                link("javascript:alert(1)", label = "Script"),
            )
        assertEquals(
            listOf(
                LinkUi("Steam", "https://a.example/1"),
                LinkUi("wikidata", "https://b.example/2"),
                LinkUi("c.example", "HTTP://user@c.example:8080/3"),
                LinkUi("Steam 2", "https://d.example/4"),
                LinkUi("Steam 3", "https://e.example/5"),
            ),
            summaryUi(detailsOf(extlinks = links)).links,
        )
    }

    @Test
    fun theImages() {
        val cover = coverOf(url = "cover", size = ImageSize(200, 400), sexual = 2.0)
        val screenshots =
            listOf(
                screenshotOf(url = "one", size = ImageSize(800, 600)),
                screenshotOf(url = null, size = null),
                screenshotOf(url = "two", size = ImageSize(800, 0), violence = 2.0),
            )
        val details = detailsOf(summaryOf(image = cover), screenshots)
        val strict = romanized.copy(sexualLevel = SexualLevel.Safe, violenceLevel = ViolenceLevel.Safe)
        val coverText = text(R.string.vndetails_cover)

        assertEquals(
            listOf(
                GalleryImageUi("cover", "v17-1.jpg", coverText, 0.5f, isHidden = true),
                GalleryImageUi("one", "v17-2.jpg", text(R.string.vndetails_screenshot, "1"), 800f / 600f, isHidden = false),
                GalleryImageUi("two", "v17-3.jpg", text(R.string.vndetails_screenshot, "2"), 16f / 9f, isHidden = true),
            ),
            pageOf(VnId(17), details, noDescription, strict).images,
        )

        val open = romanized.copy(sexualLevel = SexualLevel.Explicit, violenceLevel = ViolenceLevel.Brutal)
        assertTrue(pageOf(VnId(17), details, noDescription, open).images.none { it.isHidden })

        val noSize = detailsOf(summaryOf(image = coverOf(url = "cover", size = null)))
        assertEquals(2f / 3f, pageOf(VnId(17), noSize, noDescription, open).images.single().aspectRatio)
        val noAddress = detailsOf(summaryOf(image = coverOf(url = null)))
        assertTrue(pageOf(VnId(17), noAddress, noDescription, open).images.isEmpty())
    }
}

private fun title(text: String) = VnTitle(Language.of("ja"), text, latin = null, official = true, main = false)

internal fun coverOf(
    url: String?,
    size: ImageSize? = null,
    sexual: Double? = 0.0,
) = VnImage(
    id = null,
    url = url,
    thumbnail = null,
    size = size,
    thumbnailSize = null,
    sexual = sexual,
    violence = 0.0,
    votecount = null,
)

private fun screenshotOf(
    url: String?,
    size: ImageSize?,
    violence: Double? = 0.0,
) = Screenshot(
    id = null,
    url = url,
    thumbnail = null,
    size = size,
    thumbnailSize = null,
    sexual = 0.0,
    violence = violence,
    votecount = null,
    release = null,
)

/** A VN that has only its title, and what the test gives. */
@Suppress("LongParameterList") // One parameter per datum that a test changes.
internal fun summaryOf(
    title: String = "Clannad",
    alttitle: String? = null,
    titles: List<VnTitle> = emptyList(),
    image: VnImage? = null,
    released: Released? = null,
    devstatus: DevStatus? = null,
    length: Int? = null,
    lengthMinutes: Int? = null,
    rating: Double? = null,
    votecount: Int? = null,
    developers: List<Developer> = emptyList(),
) = VnSummary(
    id = VnId(17),
    title = title,
    alttitle = alttitle,
    titles = titles,
    olang = null,
    aliases = emptyList(),
    description = null,
    image = image,
    released = released,
    languages = emptyList(),
    platforms = emptyList(),
    devstatus = devstatus,
    length = length,
    lengthMinutes = lengthMinutes,
    lengthVotes = null,
    rating = rating,
    votecount = votecount,
    average = null,
    developers = developers,
)

internal fun detailsOf(
    summary: VnSummary = summaryOf(),
    screenshots: List<Screenshot> = emptyList(),
    extlinks: List<ExtLink> = emptyList(),
) = VnDetails(
    summary = summary,
    tags = emptyList(),
    screenshots = screenshots,
    staff = emptyList(),
    voiceActors = emptyList(),
    relations = emptyList(),
    extlinks = extlinks,
    editions = emptyList(),
)
