package org.vndba.core.uitesting

import android.app.Activity
import android.os.Handler
import android.os.Looper
import androidx.test.runner.lifecycle.ActivityLifecycleCallback
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import org.junit.rules.ExternalResource

private const val FRAME_MILLIS = 16L

/**
 * For an Activity whose first frame waits for an effect of Compose, such as a splash that a collected state removes.
 * Its order is before the one of the Compose rule, which gets [effectContext] in its `ComposeUiTestConfig`.
 *
 * The queue of a `StandardTestDispatcher` runs only when the test waits, so the launch would wait for the effect, and
 * the effect for the launch. This rule runs the queue on the main thread until the Activity has drawn. An
 * `UnconfinedTestDispatcher` needs no queue, but it resumes Compose on the thread that emits: the layout is then
 * measured on a background thread while the main one draws, and a test sometimes fails.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LaunchEffectsRule(
    private val activityClass: Class<out Activity>,
) : ExternalResource() {
    val effectContext: TestDispatcher = StandardTestDispatcher()

    private val mainHandler = Handler(Looper.getMainLooper())

    /** A property: the registry only keeps a weak reference. */
    private val callback =
        ActivityLifecycleCallback { activity, stage ->
            if (stage == Stage.CREATED && activityClass.isInstance(activity)) runEffectsUntilDrawn(activity)
        }

    override fun before() = ActivityLifecycleMonitorRegistry.getInstance().addLifecycleCallback(callback)

    override fun after() = ActivityLifecycleMonitorRegistry.getInstance().removeLifecycleCallback(callback)

    private fun runEffectsUntilDrawn(activity: Activity) {
        var isDrawn = false
        activity.window.decorView.viewTreeObserver
            .addOnDrawListener { isDrawn = true }
        val runEffects =
            object : Runnable {
                override fun run() {
                    if (isDrawn || activity.isDestroyed) return
                    effectContext.scheduler.runCurrent()
                    mainHandler.postDelayed(this, FRAME_MILLIS)
                }
            }
        mainHandler.post(runEffects)
    }
}
