package org.vndba.app

import android.app.Activity
import android.content.Intent

/**
 * Leaves the page of a link from outside and returns to the app that held the link (ARCH-NAV-15).
 *
 * The page can lie over the former screens of the app, in the same task: without [Activity.moveTaskToBack], Back would
 * show them.
 */
internal fun Activity.leaveLink() {
    val isInItsOwnTask = intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0
    if (isInItsOwnTask && !isTaskRoot) moveTaskToBack(true)
    finish()
}

/**
 * Goes up from the page of a link from outside to the start destination, and closes the former screens of the app
 * (ARCH-NAV-15). The action and the category are those of the icon, so that the icon brings back the same task.
 */
internal fun Activity.openStart() {
    startActivity(
        Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setClass(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
    )
    finish()
}
