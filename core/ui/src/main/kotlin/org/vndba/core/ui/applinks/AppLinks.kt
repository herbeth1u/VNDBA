package org.vndba.core.ui.applinks

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.core.net.toUri

/** Whether the system has a page about the links that the app opens (API 31). */
@ChecksSdkIntAtLeast(api = Build.VERSION_CODES.S)
fun areAppLinkSettingsAvailable(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/**
 * Opens the system page about the links of this app, or the page of the app in the system settings when the device has
 * no such page. It does nothing below API 31, and when neither page exists. The receiver is an Activity context.
 */
fun Context.openAppLinkSettings() {
    if (!areAppLinkSettingsAvailable()) return
    if (!openSettings(Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS)) {
        openSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
    }
}

/** Returns false when the device has no page for [action]. */
private fun Context.openSettings(action: String): Boolean =
    try {
        startActivity(Intent(action, "package:$packageName".toUri()))
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
