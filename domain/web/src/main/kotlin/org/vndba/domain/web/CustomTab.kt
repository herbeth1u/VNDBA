package org.vndba.domain.web

import android.content.ActivityNotFoundException
import android.content.Context
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent

/**
 * Opens [link], an `https` address, in a custom tab (`SEC-12`). The receiver is the context of an Activity.
 *
 * An address with another scheme (`file`, `content`, `intent`) is ignored, and nothing happens when no browser can
 * open the link.
 */
fun Context.openCustomTab(link: String) {
    val uri = Uri.parse(link)
    if (uri.scheme != "https") return
    try {
        CustomTabsIntent.Builder().build().launchUrl(this, uri)
    } catch (_: ActivityNotFoundException) {
        // No browser on the device: a normal outcome, so nothing is reported.
    }
}
