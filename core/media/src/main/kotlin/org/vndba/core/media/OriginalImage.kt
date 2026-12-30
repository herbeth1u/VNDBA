// The file holds what the two use cases share: the exception is only its public part.
@file:Suppress("MatchingDeclarationName")

package org.vndba.core.media

import android.content.Context
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.request.CachePolicy
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import okio.buffer
import okio.sink
import org.vndba.core.logging.ExpectedFailure
import java.io.IOException
import java.io.OutputStream

/** The image could not be read or written: no connection, no space left. A normal outcome, so it is not reported. */
class ImageExportException(
    cause: Throwable?,
) : IOException("The image could not be exported", cause),
    ExpectedFailure

/**
 * Writes the original bytes of the image [url] in [output], from the disk cache, or after a download into it. Nothing
 * is compressed again.
 */
internal suspend fun copyOriginalImage(
    context: Context,
    url: String,
    output: OutputStream,
) {
    val loader = SingletonImageLoader.get(context)
    if (loader.copyFromDisk(url, output)) return
    // Decoded on one pixel: only the file that the request leaves in the disk cache is needed.
    val request =
        ImageRequest
            .Builder(context)
            .data(url)
            .size(1, 1)
            .memoryCachePolicy(CachePolicy.DISABLED)
            .build()
    val result = loader.execute(request)
    if (result is ErrorResult) throw ImageExportException(result.throwable)
    if (!loader.copyFromDisk(url, output)) throw ImageExportException(null)
}

/** False when the disk cache does not have the image. The snapshot holds the entry while it is read. */
private fun ImageLoader.copyFromDisk(
    url: String,
    output: OutputStream,
): Boolean {
    val cache = diskCache
    val snapshot = cache?.openSnapshot(url) ?: return false
    snapshot.use { entry ->
        cache.fileSystem
            .source(entry.data)
            .buffer()
            .use { it.readAll(output.sink()) }
    }
    return true
}

/** Runs [block] and turns the failures of a file or of an address into an [ImageExportException]. */
internal suspend fun <T> exporting(block: suspend () -> T): T =
    runCatching { block() }.getOrElse { throw it.toExportFailure() }

/** Every other failure passes unchanged, a cancellation included. */
private fun Throwable.toExportFailure(): Throwable =
    when (this) {
        is ImageExportException -> this
        is IOException, is SecurityException, is IllegalArgumentException -> ImageExportException(this)
        else -> this
    }
