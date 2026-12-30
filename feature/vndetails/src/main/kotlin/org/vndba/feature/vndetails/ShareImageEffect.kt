package org.vndba.feature.vndetails

import android.content.ClipData
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri

/** Opens the share sheet for [address], the `content` address of an image, and calls [onImageShared] first. */
@Composable
internal fun ShareImageEffect(
    address: String?,
    onImageShared: () -> Unit,
) {
    val context = LocalContext.current
    val currentOnImageShared by rememberUpdatedState(onImageShared)
    LaunchedEffect(address) {
        if (address != null) {
            currentOnImageShared()
            context.startActivity(Intent.createChooser(shareIntent(address), null))
        }
    }
}

/** The `clipData` gives the preview of the share sheet the right to read the image. */
private fun shareIntent(address: String): Intent {
    val uri = address.toUri()
    return Intent(Intent.ACTION_SEND).apply {
        type = "image/jpeg"
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newRawUri(null, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}
