@file:Suppress("TooManyFunctions") // One function per layer of the gallery, and its previews.

package org.vndba.domain.designsystem.gallery

import android.content.ActivityNotFoundException
import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.content.getSystemService
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.vndba.core.media.NetworkImage
import org.vndba.core.ui.glass.GlassBackdrop
import org.vndba.core.ui.glass.glassSource
import org.vndba.core.ui.glass.rememberGlassBackdrop
import org.vndba.core.ui.zoom.ZoomState
import org.vndba.core.ui.zoom.rememberZoomState
import org.vndba.core.ui.zoom.zoomGestures
import org.vndba.core.ui.zoom.zoomed
import org.vndba.domain.designsystem.R
import org.vndba.domain.designsystem.components.GlassCounter
import org.vndba.domain.designsystem.components.RoundIconButton
import org.vndba.domain.designsystem.components.TopFade
import org.vndba.domain.designsystem.icons.AppIcon
import org.vndba.domain.designsystem.message.MessageEffect
import org.vndba.domain.designsystem.message.UiText
import org.vndba.domain.designsystem.message.asString
import org.vndba.domain.designsystem.theme.VndbaTheme
import kotlin.math.roundToInt

/** The images of VNDB. */
const val JPEG = "image/jpeg"

private const val HIDDEN_CARD_ALPHA = 0.6f
private const val PERCENT = 100

/** What the user does in the gallery. */
@Immutable
class GalleryActions(
    val onClose: () -> Unit,
    val onSave: (GalleryImageUi) -> Unit,
    val onShare: (GalleryImageUi) -> Unit,
)

/**
 * The images over the whole window, from the one at [initialPage]. It is a dialog and not a destination (ADR 0036).
 * [onPageShown] is called with the position of each image that is reached.
 */
@Suppress("LongParameterList") // What the page shares with its gallery.
@Composable
fun ImageGallery(
    images: ImmutableList<GalleryImageUi>,
    initialPage: Int,
    message: GalleryMessageUiState?,
    actions: GalleryActions,
    onPageShown: (Int) -> Unit,
    onMessageShown: () -> Unit,
    onOpenSavedImage: (address: String) -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val pagerState = rememberPagerState(initialPage) { images.size }
    val currentOnPageShown by rememberUpdatedState(onPageShown)
    var areCommandsShown by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(pagerState) { snapshotFlow { pagerState.settledPage }.collect { currentOnPageShown(it) } }
    GalleryMessageEffect(message, snackbarHostState, onMessageShown, onOpenSavedImage)
    Dialog(
        onDismissRequest = actions.onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        GalleryBars(isStatusBarShown = areCommandsShown)
        Box(modifier = Modifier.fillMaxSize()) {
            GalleryContent(
                images = images,
                pagerState = pagerState,
                areCommandsShown = areCommandsShown,
                actions = actions,
                onToggleCommands = { areCommandsShown = !areCommandsShown },
            )
            SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
        }
    }
}

/** Light icons in both bars, over the black background. The status bar follows the commands. */
@Composable
private fun GalleryBars(isStatusBarShown: Boolean) {
    val view = LocalView.current
    val window = (view.parent as DialogWindowProvider).window
    LaunchedEffect(window, view, isStatusBarShown) {
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false
        val statusBars = WindowInsetsCompat.Type.statusBars()
        if (isStatusBarShown) controller.show(statusBars) else controller.hide(statusBars)
    }
}

/** Outside the dialog, so that a preview draws it. */
@Suppress("LongParameterList") // The images, and the state that the gallery holds.
@Composable
private fun GalleryContent(
    images: ImmutableList<GalleryImageUi>,
    pagerState: PagerState,
    areCommandsShown: Boolean,
    actions: GalleryActions,
    onToggleCommands: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var revealed by rememberSaveable { mutableStateOf(emptyList<Int>()) }
    // The zoom of each page that is composed: an image that leaves the screen loses its own.
    val zooms = remember { mutableStateMapOf<Int, ZoomState>() }
    val isZoomed by remember { derivedStateOf { zooms[pagerState.currentPage]?.isZoomed == true } }
    val backdrop =
        rememberGlassBackdrop {
            val zoom = zooms[pagerState.currentPage]
            listOf(pagerState.currentPage, pagerState.currentPageOffsetFraction, zoom?.scale, zoom?.offset)
        }
    val toggle = rememberCommandsToggle(onToggleCommands)
    Box(modifier = modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            modifier =
                Modifier
                    .fillMaxSize()
                    .glassSource(backdrop)
                    .background(VndbaTheme.colors.galleryBackground),
            userScrollEnabled = !isZoomed,
        ) { page ->
            val image = images.getOrNull(page) ?: return@HorizontalPager
            if (image.isHidden && page !in revealed) {
                HiddenImage(image, onTap = toggle, onReveal = { revealed = revealed + page })
            } else {
                val zoom = rememberZoomState()
                DisposableEffect(page, zoom) {
                    zooms[page] = zoom
                    onDispose { zooms.remove(page) }
                }
                ZoomableImage(image, zoom, actions, onTap = toggle)
            }
        }
        AnimatedVisibility(visible = areCommandsShown, enter = fadeIn(), exit = fadeOut()) {
            images.getOrNull(pagerState.currentPage)?.let { image ->
                GalleryCommands(
                    image = image,
                    counter = pagerState.currentPage + 1 to images.size,
                    isRevealed = !image.isHidden || pagerState.currentPage in revealed,
                    backdrop = backdrop,
                    actions = actions,
                )
            }
        }
    }
}

/** The commands never hide while TalkBack explores the screen by touch. */
@Composable
private fun rememberCommandsToggle(onToggle: () -> Unit): () -> Unit {
    val accessibility = LocalContext.current.getSystemService<AccessibilityManager>()
    val currentOnToggle by rememberUpdatedState(onToggle)
    return remember(accessibility) { { if (accessibility?.isTouchExplorationEnabled != true) currentOnToggle() } }
}

@Composable
private fun ZoomableImage(
    image: GalleryImageUi,
    zoom: ZoomState,
    actions: GalleryActions,
    onTap: () -> Unit,
) {
    val resources = LocalResources.current
    val description = image.description.asString()
    val commands =
        listOf(
            commandAction(stringResource(R.string.ds_navigate_back), actions.onClose),
            commandAction(stringResource(R.string.ds_download)) { actions.onSave(image) },
            commandAction(stringResource(R.string.ds_share)) { actions.onShare(image) },
        )
    zoom.aspectRatio = image.aspectRatio
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .clipToBounds()
                .zoomGestures(zoom, onTap)
                .semantics {
                    contentDescription = description
                    customActions = commands
                    if (zoom.isZoomed) {
                        val percent = (zoom.scale * PERCENT).roundToInt()
                        stateDescription = resources.getString(R.string.ds_zoom, "$percent")
                    }
                },
    ) {
        NetworkImage(
            url = image.url,
            isBlurred = false,
            modifier = Modifier.fillMaxSize().zoomed(zoom),
            contentScale = ContentScale.Fit,
        )
    }
}

/** A command of the gallery, in the menu of TalkBack. */
private fun commandAction(
    label: String,
    onAction: () -> Unit,
) = CustomAccessibilityAction(label) {
    onAction()
    true
}

/** The image is decoded on a few pixels only: nothing of it is sharp before a tap on the button (`L8-I4`). */
@Composable
private fun HiddenImage(
    image: GalleryImageUi,
    onTap: () -> Unit,
    onReveal: () -> Unit,
) {
    val colors = VndbaTheme.colors
    Box(
        modifier = Modifier.fillMaxSize().pointerInput(onTap) { detectTapGestures { onTap() } },
        contentAlignment = Alignment.Center,
    ) {
        NetworkImage(
            url = image.url,
            isBlurred = true,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
            contentDescription = image.description.asString(),
        )
        Column(
            modifier =
                Modifier
                    .padding(24.dp)
                    .background(
                        colors.galleryBackground.copy(alpha = HIDDEN_CARD_ALPHA),
                        RoundedCornerShape(16.dp),
                    ).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(painter = AppIcon.VisibilityOff.painter(), contentDescription = null, tint = colors.onGallery)
            Text(
                text = stringResource(R.string.ds_hidden_image),
                color = colors.onGallery,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
            )
            Button(onClick = onReveal) { Text(stringResource(R.string.ds_show_image)) }
        }
    }
}

/** Back, "2 / 11", save and share. [counter] is the position of the image, from 1, and the number of images. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GalleryCommands(
    image: GalleryImageUi,
    counter: Pair<Int, Int>,
    isRevealed: Boolean,
    backdrop: GlassBackdrop,
    actions: GalleryActions,
) {
    val colors = VndbaTheme.colors
    val (position, count) = counter
    Box(modifier = Modifier.fillMaxWidth()) {
        TopFade(color = colors.galleryBackground)
        Row(
            modifier =
                Modifier
                    // Also while the status bar is hidden, so that the row never moves.
                    .windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility.union(WindowInsets.displayCutout))
                    .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GalleryButton(
                AppIcon.Back,
                stringResource(R.string.ds_navigate_back),
                backdrop,
                actions.onClose,
            )
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                GlassCounter(
                    text = stringResource(R.string.ds_counter, "$position", "$count"),
                    contentDescription = stringResource(R.string.ds_counter_description, "$position", "$count"),
                    backdrop = backdrop,
                    containerColor = colors.galleryControl,
                    contentColor = colors.onGallery,
                )
            }
            GalleryButton(
                icon = AppIcon.Download,
                contentDescription = stringResource(R.string.ds_download),
                backdrop = backdrop,
                onClick = { actions.onSave(image) },
                enabled = isRevealed,
            )
            GalleryButton(
                icon = AppIcon.Share,
                contentDescription = stringResource(R.string.ds_share),
                backdrop = backdrop,
                onClick = { actions.onShare(image) },
                enabled = isRevealed,
            )
        }
    }
}

@Composable
private fun GalleryButton(
    icon: AppIcon,
    contentDescription: String,
    backdrop: GlassBackdrop,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    RoundIconButton(
        icon = icon,
        contentDescription = contentDescription,
        backdrop = backdrop,
        onClick = onClick,
        enabled = enabled,
        containerColor = VndbaTheme.colors.galleryControl,
        contentColor = VndbaTheme.colors.onGallery,
    )
}

/**
 * Asks the user for a document, then calls [onSaveImage]. The address waits in the saved state, because Android can end
 * the process behind the system screen. Without an app for documents, the empty target gives the message of a failure.
 */
@Composable
fun rememberImageSaver(onSaveImage: (url: String, target: String) -> Unit): (GalleryImageUi) -> Unit {
    var pendingUrl by rememberSaveable { mutableStateOf<String?>(null) }
    val currentOnSaveImage by rememberUpdatedState(onSaveImage)
    val launcher =
        rememberLauncherForActivityResult(CreateDocument(JPEG)) { target ->
            val url = pendingUrl
            pendingUrl = null
            if (url != null && target != null) currentOnSaveImage(url, target.toString())
        }
    return remember(launcher) {
        { image ->
            pendingUrl = image.url
            try {
                launcher.launch(image.fileName)
            } catch (_: ActivityNotFoundException) {
                pendingUrl = null
                currentOnSaveImage(image.url, "")
            }
        }
    }
}

/** The page and the gallery each have a host, and the messages are the same. */
@Composable
fun GalleryMessageEffect(
    message: GalleryMessageUiState?,
    snackbarHostState: SnackbarHostState,
    onMessageShown: () -> Unit,
    onOpenSavedImage: (address: String) -> Unit,
) {
    MessageEffect(message, snackbarHostState, onMessageShown) { shown ->
        if (shown is GalleryMessageUiState.ImageSaved) onOpenSavedImage(shown.address)
    }
}

private val previewActions = GalleryActions(onClose = {}, onSave = {}, onShare = {})

private fun previewImages(isHidden: Boolean): ImmutableList<GalleryImageUi> =
    persistentListOf(
        GalleryImageUi(
            url = "",
            fileName = "v4-1.jpg",
            description = UiText.Plain("Cover"),
            aspectRatio = 2f / 3f,
            isHidden = isHidden,
        ),
    )

@PreviewLightDark
@Composable
private fun GalleryContentPreview() = PreviewOfGallery(isHidden = false)

@PreviewLightDark
@Composable
private fun GalleryHiddenPreview() = PreviewOfGallery(isHidden = true)

@Composable
private fun PreviewOfGallery(isHidden: Boolean) {
    VndbaTheme(dynamicColor = false) {
        GalleryContent(
            images = previewImages(isHidden),
            pagerState = rememberPagerState { 1 },
            areCommandsShown = true,
            actions = previewActions,
            onToggleCommands = {},
        )
    }
}
