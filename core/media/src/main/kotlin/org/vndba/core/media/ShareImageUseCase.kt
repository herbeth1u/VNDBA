package org.vndba.core.media

import android.content.Context
import androidx.core.content.FileProvider
import kotlinx.coroutines.withContext
import org.vndba.core.common.AppDispatchers
import java.io.File

/** The directory of `media_shared_paths.xml`, in the cache of the app. */
private const val SHARED_DIRECTORY = "shared"

/** The end of the authority of the provider, as in the manifest of this module. */
private const val AUTHORITY_SUFFIX = ".files"

/** Prepares the original file of an image for another app. It does not open the share sheet. */
class ShareImageUseCase(
    private val context: Context,
    private val dispatchers: AppDispatchers,
) {
    /**
     * Copies the image [url] under the name [fileName] and returns its `content` address. Throws
     * [ImageExportException].
     */
    suspend operator fun invoke(
        url: String,
        fileName: String,
    ): String =
        withContext(dispatchers.io) {
            exporting {
                val directory = File(context.cacheDir, SHARED_DIRECTORY)
                directory.mkdirs()
                val file = File(directory, fileName)
                file.outputStream().use { copyOriginalImage(context, url, it) }
                FileProvider.getUriForFile(context, context.packageName + AUTHORITY_SUFFIX, file).toString()
            }
        }
}
