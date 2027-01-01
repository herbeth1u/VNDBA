package org.vndba.core.media

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import coil3.PlatformContext
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.size.Precision
import coil3.size.Scale

/** The size on which a blurred image is decoded: small enough to hide its subject, large enough to keep its colours. */
private const val BLUR_WIDTH_PX = 10
private const val BLUR_HEIGHT_PX = 15

/** Keeps the blurred version of an image apart from the sharp one in the memory cache. */
private const val BLURRED_KEY_SUFFIX = "#blurred"

/**
 * An image of the network, placed by [contentScale] and [alignment] in the size given by [modifier]. Nothing is drawn
 * while it loads, when [url] is null and when it cannot be loaded: the caller draws the background. With [isBlurred],
 * the image is decoded on 10 x 15 pixels and enlarged, so it never exists in detail on the screen or in the memory
 * cache.
 *
 * Without a [contentDescription], the text beside it names what it shows.
 */
@Suppress("LongParameterList") // What a caller of an image chooses: the last four have a default.
@Composable
fun NetworkImage(
    url: String?,
    isBlurred: Boolean,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    contentDescription: String? = null,
    alignment: Alignment = Alignment.Center,
) {
    if (url == null) {
        Box(modifier)
        return
    }
    val context = LocalPlatformContext.current
    val request = remember(context, url, isBlurred) { imageRequest(context, url, isBlurred) }
    AsyncImage(
        model = request,
        contentDescription = contentDescription,
        modifier = modifier,
        alignment = alignment,
        contentScale = contentScale,
        filterQuality = if (isBlurred) FilterQuality.High else FilterQuality.Low,
    )
}

/** The request of [NetworkImage]. */
internal fun imageRequest(
    context: PlatformContext,
    url: String,
    isBlurred: Boolean,
): ImageRequest {
    val builder = ImageRequest.Builder(context).data(url)
    if (isBlurred) {
        builder
            .size(BLUR_WIDTH_PX, BLUR_HEIGHT_PX)
            .scale(Scale.FILL)
            .precision(Precision.EXACT)
            .memoryCacheKey(url + BLURRED_KEY_SUFFIX)
    }
    return builder.build()
}
