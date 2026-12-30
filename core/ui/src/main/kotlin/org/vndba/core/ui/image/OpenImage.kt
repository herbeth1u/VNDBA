package org.vndba.core.ui.image

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri

/**
 * Opens [address], the `content` address of an image of type [mimeType], in the app that the system chooses. Returns
 * `false` when no app can show it.
 */
fun Context.openImage(
    address: String,
    mimeType: String,
): Boolean {
    val intent =
        Intent(Intent.ACTION_VIEW)
            .setDataAndType(address.toUri(), mimeType)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    return try {
        startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}
