package org.vndba.core.media

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.net.toUri
import kotlinx.coroutines.withContext
import org.vndba.core.common.AppDispatchers
import java.io.IOException

/** Writes the original file of an image in a document that the user chose. */
class DownloadImageUseCase(
    private val context: Context,
    private val dispatchers: AppDispatchers,
) {
    /** Writes the bytes of the image [url] in [target], a `content` address. Throws [ImageExportException]. */
    suspend operator fun invoke(
        url: String,
        target: String,
    ) {
        withContext(dispatchers.io) {
            val document = target.toUri()
            var isWritten = false
            try {
                exporting { write(url, document) }
                isWritten = true
            } finally {
                // Also after a cancellation: the system created the document before the first byte.
                if (!isWritten) delete(document)
            }
        }
    }

    private suspend fun write(
        url: String,
        document: Uri,
    ) {
        val output = context.contentResolver.openOutputStream(document, "wt") ?: throw IOException("No document")
        output.use { copyOriginalImage(context, url, it) }
    }

    /** A failure is ignored: the one that led here is the one to tell. */
    private fun delete(document: Uri) {
        val _ = runCatching { DocumentsContract.deleteDocument(context.contentResolver, document) }
    }
}
