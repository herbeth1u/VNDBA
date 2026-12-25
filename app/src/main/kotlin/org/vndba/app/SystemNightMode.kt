package org.vndba.app

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import org.vndba.data.preferences.model.ThemeMode

/** Gives the theme of the app to the system, which draws the splash of the next start with it. */
fun interface SystemNightMode {
    fun setMode(mode: ThemeMode)
}

/**
 * The system keeps the mode after the process ends. A mode that changes the configuration recreates the Activity; the
 * same mode again does nothing, so the call at every start is harmless (ADR 0031). Below API 31 the system has no such
 * mode, and the splash keeps the theme of the system.
 */
class AndroidSystemNightMode(
    private val context: Context,
) : SystemNightMode {
    override fun setMode(mode: ThemeMode) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        context.getSystemService(UiModeManager::class.java).setApplicationNightMode(
            when (mode) {
                ThemeMode.System -> UiModeManager.MODE_NIGHT_AUTO
                ThemeMode.Light -> UiModeManager.MODE_NIGHT_NO
                ThemeMode.Dark -> UiModeManager.MODE_NIGHT_YES
            },
        )
    }
}
