package org.vndba.domain.web

import android.content.ActivityNotFoundException
import android.content.Context
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.net.toUri

/**
 * Opens [link], an `https` or `http` address in any case, in a custom tab (`SEC-12`). The receiver is an Activity
 * context.
 *
 * An address with another scheme (`file`, `content`, `intent`) is ignored, and nothing happens when no browser can
 * open the link.
 */
fun Context.openCustomTab(link: String) {
    // Android compares schemes with their case: no browser would match `HTTPS`.
    val uri = link.toUri().normalizeScheme()
    if (uri.scheme != "https" && uri.scheme != "http") return
    try {
        CustomTabsIntent.Builder().build().launchUrl(this, uri)
    } catch (_: ActivityNotFoundException) {
        // No browser on the device: a normal outcome, so nothing is reported.
    }
}
