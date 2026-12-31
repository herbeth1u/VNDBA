package org.vndba.app

import android.Manifest.permission
import android.content.pm.PackageManager
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasParent
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.vndba.core.uitesting.LaunchEffectsRule
import org.vndba.core.uitesting.MinSdkTest
import org.vndba.core.uitesting.TIMEOUT_MILLIS
import org.vndba.core.uitesting.button
import org.vndba.core.uitesting.click
import org.vndba.core.uitesting.pressBack
import org.vndba.core.uitesting.waitFor
import org.vndba.core.uitesting.waitForDisplayed
import org.vndba.domain.session.LogOutUseCase

private const val HIDDEN_TEXT = "This image is hidden by your content preferences."
private const val OUTDATED_TEXT = "This page may be out of date."

/** The page of a visual novel and its gallery, on the real graph, database and files, with [FakeVndb] as the network. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class VnDetailsFlowTest {
    /** The orders are those of [VnListFlowTest]. */
    @get:Rule(order = 0)
    internal val session = SessionTestRule()

    @get:Rule(order = 1)
    internal val preferences = PreferencesTestRule()

    @get:Rule(order = 2)
    internal val consent = ConsentTestRule()

    @get:Rule(order = 2)
    internal val listCriteria = ListCriteriaTestRule()

    @get:Rule(order = 3)
    val launchEffects = LaunchEffectsRule(MainActivity::class.java)

    @get:Rule(order = 4)
    val compose = createAndroidComposeRule<MainActivity>(ComposeUiTestConfig(effectContext = launchEffects.effectContext))

    @MinSdkTest
    @Test
    fun aCardOpensThePageAndBackReturns() {
        startWithASynchronisedList()

        compose.click(card("Alpha"))
        listOf("Released", "2004-04-28", "78h 14m", "8.73", "78%").forEach { compose.waitFor(hasText(it)) }
        assertEquals(1, FakeVndb.detailsRequests)

        backToTheList()
        compose.click(card("Alpha"))
        compose.waitFor(hasText("2004-04-28"))
        compose.waitForIdle()
        assertEquals("The copy is one moment old", 1, FakeVndb.detailsRequests)

        backToTheList()
        compose.click(card("Gamma"))
        compose.waitForDisplayed(hasText("Visual novel not found"))
    }

    @MinSdkTest
    @Test
    fun theHeaderFoldsAndThePullRefreshes() {
        val description = (1..60).joinToString("\n") { "Line $it" }
        startWithASynchronisedList(FakeVndb.Details(id = 17, title = "Alpha", description = description))
        openAlpha()
        val summaryTab = hasText("Summary") and isSelectable()
        val expandedTop = topOf(summaryTab)
        val titleTop = topOf(title)
        // Not a tap: on a small screen, the panel covers the button.
        compose.onNode(button("Show more")).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitFor(button("Show less"))

        compose.onNode(hasText("Line 1", substring = true)).performScrollTo()
        swipeInThePage(from = topOf(entryPanel) - 24.dp.inPixels(), to = topOf(summaryTab))
        assertTrue("The header did not fold", topOf(summaryTab) < expandedTop)
        compose.onNode(summaryTab).assertIsDisplayed()

        compose.onNode(title).performScrollTo()
        // Back to the place of the title, and 24 dp more for the touch slop: a longer swipe is also a pull.
        swipeInThePage(from = topOf(title), to = titleTop + 24.dp.inPixels())
        assertEquals(expandedTop, topOf(summaryTab), 1f)
        assertEquals("The unfolding is not a refresh", 1, FakeVndb.detailsRequests)

        pullThePage()
        compose.waitUntil("a second request", TIMEOUT_MILLIS) { FakeVndb.detailsRequests == 2 }
    }

    @MinSdkTest
    @Test
    fun theGalleryZoomsAndGoesBack() {
        startWithASynchronisedList()
        openAlpha()

        compose.click(coverOfThePage)
        compose.waitForDisplayed(inGallery("1 / 3"))
        compose.waitForDisplayed(saveButton)
        compose.onNode(galleryImage("Cover")).performTouchInput { swipeLeft() }
        compose.waitForDisplayed(inGallery("2 / 3"))
        compose.waitForIdle()

        val screenshot = galleryImage("Screenshot 1")
        compose.onNode(screenshot).performTouchInput { doubleClick() }
        compose.waitFor(screenshot and hasStateDescription("Zoom 250 %"))
        compose.onNode(screenshot).performTouchInput { swipeLeft() }
        compose.waitForIdle()
        compose.onNode(inGallery("2 / 3")).assertIsDisplayed()
        assertTheImageGoesOnAfterAFling(screenshot)

        compose.onNode(screenshot).performTouchInput { doubleClick() }
        compose.waitFor(screenshot and hasStateDescription("Zoom 500 %"))
        compose.onNode(screenshot).performTouchInput { doubleClick() }
        compose.waitFor(screenshot and isNotZoomed)

        compose.onNode(screenshot).performClick()
        compose.waitUntilDoesNotExist(saveButton, TIMEOUT_MILLIS)
        compose.onNode(screenshot).performClick()
        compose.waitForDisplayed(saveButton)

        pressBack()
        compose.waitUntilDoesNotExist(isDialog(), TIMEOUT_MILLIS)
        compose.waitForDisplayed(hasText("2 / 3"))
        assertFalse(compose.activity.isFinishing)
        assertNoStoragePermission()
    }

    @Test
    fun aHiddenImageIsShownOnRequestOnly() {
        startWithASynchronisedList(FakeVndb.Details(id = 17, title = "Alpha", hiddenImages = setOf(0)))
        openAlpha()

        compose.click(coverOfThePage)
        compose.waitForDisplayed(hasText(HIDDEN_TEXT))
        compose.onNode(saveButton).assertIsNotEnabled()
        compose.onNode(shareButton).assertIsNotEnabled()
        // Under the card, which has the button in its centre.
        compose.onNode(galleryImage("Cover")).performTouchInput { doubleClick(Offset(centerX, height * 0.85f)) }
        compose.waitForIdle()
        compose.onNode(galleryImage("Cover") and isNotZoomed).assertExists()

        compose.click(button("Show image"))
        compose.waitUntilDoesNotExist(hasText(HIDDEN_TEXT), TIMEOUT_MILLIS)
        compose.waitForDisplayed(saveButton)
        compose.onNode(saveButton).assertIsEnabled()
        compose.onNode(shareButton).assertIsEnabled()

        compose.onNode(galleryImage("Cover")).performTouchInput { swipeLeft() }
        compose.waitForDisplayed(inGallery("2 / 3"))
        compose.waitForIdle()
        compose.onNode(hasText(HIDDEN_TEXT)).assertDoesNotExist()

        pressBack()
        compose.waitUntilDoesNotExist(isDialog(), TIMEOUT_MILLIS)
        // The carousel is on the last image that was seen.
        compose.onNode(hasContentDescription("Screenshot 1") and hasClickAction()).performTouchInput { swipeRight() }
        compose.waitForDisplayed(hasText("1 / 3"))
        compose.click(coverOfThePage)
        compose.waitForDisplayed(hasText(HIDDEN_TEXT))
    }

    @Test
    fun offlineShowsTheCopyOrSaysSo() {
        startWithASynchronisedList()
        openAlpha()
        backToTheList()
        FakeVndb.isOffline = true

        compose.click(card("Beta"))
        compose.waitFor(hasText("This visual novel is not saved on this device. Connect to the internet to load it."))
        compose.waitFor(button("Retry"))

        backToTheList()
        openAlpha()
        compose.onNode(hasText(OUTDATED_TEXT)).assertDoesNotExist()
        pullThePage()
        compose.waitForDisplayed(hasText(OUTDATED_TEXT))
        assertTrue("The banner is over the title", topOf(hasText(OUTDATED_TEXT)) < topOf(title))
        compose.waitUntilDoesNotExist(refreshIndicator, TIMEOUT_MILLIS)

        FakeVndb.isOffline = false
        compose.click(button("Retry"))
        compose.waitUntilDoesNotExist(hasText(OUTDATED_TEXT), TIMEOUT_MILLIS)
        compose.waitForDisplayed(title)
    }

    @Test
    fun thePanelFollowsTheSession() {
        startWithASynchronisedList()
        openAlpha()

        compose.waitForDisplayed(entryPanel and hasText("Finished") and hasText("8.7"))
        compose.click(entryPanel)
        compose.waitFor(entryPanel and hasStateDescription("Expanded"))
        compose.onNode(hasText("Finished") and isSelectable()).assertIsSelected().assertIsNotEnabled()
        compose.onNode(hasContentDescription("Exact vote: 8.7")).assertExists()
        compose.onNode(hasText("A note")).assertExists()

        pressBack()
        compose.waitFor(entryPanel and hasStateDescription("Collapsed"))
        compose.onNode(title).assertExists()

        runBlocking { GlobalContext.get().get<LogOutUseCase>()() }
        compose.waitForDisplayed(entryPanel and hasText("Not logged in"))
        compose.onNode(title).assertExists()
        compose.click(entryPanel)
        compose.waitFor(entryPanel and hasStateDescription("Expanded"))
        compose.waitForIdle()
        compose.scrollAndClick(button("Log in to VNDB"))
        compose.waitForDisplayed(hasSetTextAction() and hasText("VNDB token"))
    }

    @Test
    fun aSpoilerIsShownThenHidden() {
        val secret = hasText("the secret", substring = true)
        val alpha = FakeVndb.Details(id = 17, title = "Alpha", description = "Before [spoiler]the secret[/spoiler] after.")
        startWithASynchronisedList(alpha)
        openAlpha()
        compose.waitFor(button("Show spoiler"))
        compose.onNode(secret).assertDoesNotExist()
        val textAtTheStart = spoilerDescription()

        // Not a tap: on a small screen, the panel can cover the buttons of the text.
        compose.onNode(button("Show spoiler")).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitFor(secret)
        compose.onNode(button("Show spoiler")).assertDoesNotExist()

        compose.onNode(button("Hide spoiler")).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitFor(button("Show spoiler"))
        compose.waitUntil("the end of the animation", TIMEOUT_MILLIS) { spoilerDescription() == textAtTheStart }
        compose.onNode(secret).assertDoesNotExist()
        compose.onNode(button("Hide spoiler")).assertDoesNotExist()
    }

    @Test
    fun aLinkOfTheDescriptionOpensItsPageAndBackReturns() {
        startWithASynchronisedList(FakeVndb.Details(id = 17, title = "Alpha", description = "See [url=/v18]the sequel[/url]."))
        openAlpha()

        compose.onNode(hasText("See the sequel.")).performScrollTo().performFirstLinkClick()
        compose.waitForDisplayed(hasText("Beta") and !hasClickAction())

        pressBack()
        compose.waitForDisplayed(hasText("See the sequel."))
        compose.onNode(title).assertExists()
    }

    private val isInGallery = hasAnyAncestor(isDialog())

    /** The window of the Activity: the gallery has its own root. */
    private val mainRoot = isRoot() and !isDialog()

    /** The title of the page, and not the one of a card. */
    private val title = hasText("Alpha") and !hasClickAction()

    private val coverOfThePage = hasContentDescription("Cover") and hasClickAction() and !isInGallery

    private val entryPanel = hasText("Edit your lists") and hasClickAction()

    private val saveButton = hasContentDescription("Save the image") and hasClickAction()

    private val shareButton = hasContentDescription("Share the image") and hasClickAction()

    private val isNotZoomed = SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription)

    private fun card(title: String): SemanticsMatcher = hasText(title) and hasClickAction()

    private fun inGallery(text: String): SemanticsMatcher = hasText(text) and isInGallery

    private fun galleryImage(description: String): SemanticsMatcher = hasContentDescription(description) and isInGallery

    /** "Alpha", "Beta" and "Gamma", in this order. VNDB knows the details of the first two only. */
    private fun startWithASynchronisedList(alpha: FakeVndb.Details = FakeVndb.Details(id = 17, title = "Alpha")) {
        FakeVndb.entries =
            listOf(
                FakeVndb.Entry(id = 17, lastmod = 1_700_000_003L, title = "Alpha", labels = listOf(2), vote = 87, notes = "A note"),
                FakeVndb.Entry(id = 18, lastmod = 1_700_000_002L, title = "Beta", labels = listOf(1)),
                FakeVndb.Entry(id = 19, lastmod = 1_700_000_001L, title = "Gamma", labels = listOf(1)),
            )
        FakeVndb.details = listOf(alpha, FakeVndb.Details(id = 18, title = "Beta"))
        session.logInAndSynchronise()
        compose.waitFor(hasText("3 visual novels found"))
    }

    private fun openAlpha() {
        compose.click(card("Alpha"))
        compose.waitForDisplayed(title)
        compose.waitForIdle()
    }

    private fun backToTheList() {
        pressBack()
        compose.waitForDisplayed(card("Alpha"))
        compose.waitForIdle()
    }

    /** The text of the description of [aSpoilerIsShownThenHidden], as the screen shows it. */
    private fun spoilerDescription(): String =
        compose
            .onNode(hasText("Before", substring = true))
            .fetchSemanticsNode()
            .config[SemanticsProperties.Text]
            .joinToString()

    private fun topOf(matcher: SemanticsMatcher): Float {
        compose.waitForIdle()
        return compose
            .onNode(matcher)
            .fetchSemanticsNode()
            .positionInRoot.y
    }

    private fun Dp.inPixels(): Float = with(compose.density) { toPx() }

    /** A vertical swipe in the middle of the page, between two heights of the window. */
    private fun swipeInThePage(
        from: Float,
        to: Float,
    ) {
        compose.onNode(mainRoot).performTouchInput {
            swipe(Offset(centerX, from), Offset(centerX, to), durationMillis = 500)
        }
        compose.waitForIdle()
    }

    /** From the title. The threshold of Material 3 is 80 dp, and the finger moves twice as far as the indicator. */
    private fun pullThePage() {
        val start = topOf(title) + 8.dp.inPixels()
        swipeInThePage(from = start, to = start + 240.dp.inPixels())
    }

    /** The image itself has no semantics but its place: it is the only child of the node that takes the gestures. */
    private fun assertTheImageGoesOnAfterAFling(image: SemanticsMatcher) {
        compose.mainClock.autoAdvance = false
        try {
            compose.onNode(image).performTouchInput {
                swipe(center, center + Offset(width * 0.3f, 0f), durationMillis = 100)
            }
            val lifted = leftOfTheChildOf(image)
            compose.mainClock.advanceTimeBy(100)
            val later = leftOfTheChildOf(image)
            assertTrue("The image stopped with the finger: $lifted, then $later", later > lifted)
        } finally {
            compose.mainClock.autoAdvance = true
        }
        compose.waitForIdle()
    }

    private fun leftOfTheChildOf(image: SemanticsMatcher): Float =
        compose
            .onNode(hasParent(image), useUnmergedTree = true)
            .fetchSemanticsNode()
            .positionInRoot.x

    private fun assertNoStoragePermission() {
        val packages = compose.activity.packageManager
        val requested =
            packages.getPackageInfo(compose.activity.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty()
        val storage =
            setOf(
                permission.READ_EXTERNAL_STORAGE,
                permission.WRITE_EXTERNAL_STORAGE,
                permission.MANAGE_EXTERNAL_STORAGE,
                permission.READ_MEDIA_IMAGES,
                permission.READ_MEDIA_VIDEO,
                permission.READ_MEDIA_VISUAL_USER_SELECTED,
            )
        assertEquals(emptyList<String>(), requested.filter { it in storage })
    }
}
