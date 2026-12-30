package org.vndba.domain.designsystem.message

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MessageEffectTest {
    @Test
    fun showsTheTextWithADismissActionAndNoActionByDefault() =
        runTest(UnconfinedTestDispatcher()) {
            val host = SnackbarHostState()

            postMessage(host, "Refresh failed", actionLabel = null, onMessageShown = {}, onAction = {})

            val visuals = host.currentSnackbarData?.visuals
            assertEquals("Refresh failed", visuals?.message)
            assertTrue(visuals?.withDismissAction == true)
            assertNull(visuals?.actionLabel)
            assertEquals(SnackbarDuration.Short, visuals?.duration)

            host.currentSnackbarData?.dismiss()
        }

    @Test
    fun consumesTheMessageBeforeTheSnackbarIsShownAndKeepsTheSnackbarOnScreen() =
        runTest(UnconfinedTestDispatcher()) {
            val host = SnackbarHostState()
            var snackbarVisibleWhenConsumed: Boolean? = null

            postMessage(
                host,
                "Saved",
                actionLabel = null,
                onMessageShown = { snackbarVisibleWhenConsumed = host.currentSnackbarData != null },
                onAction = {},
            )

            assertEquals(false, snackbarVisibleWhenConsumed)
            // The snackbar stays until the user or the host removes it: consuming the message did not cancel it.
            assertNotNull(host.currentSnackbarData)

            host.currentSnackbarData?.dismiss()
        }

    @Test
    fun callsOnActionWhenTheUserTapsTheAction() =
        runTest(UnconfinedTestDispatcher()) {
            val host = SnackbarHostState()
            var actions = 0

            val job = postMessage(host, "Deleted", actionLabel = "Undo", onMessageShown = {}, onAction = { actions++ })

            assertEquals("Undo", host.currentSnackbarData?.visuals?.actionLabel)
            assertEquals(SnackbarDuration.Long, host.currentSnackbarData?.visuals?.duration)
            host.currentSnackbarData?.performAction()
            job.join()
            assertEquals(1, actions)
        }

    @Test
    fun doesNotCallOnActionWhenTheSnackbarIsDismissed() =
        runTest(UnconfinedTestDispatcher()) {
            val host = SnackbarHostState()
            var actions = 0

            val job = postMessage(host, "Deleted", actionLabel = "Undo", onMessageShown = {}, onAction = { actions++ })
            host.currentSnackbarData?.dismiss()
            job.join()

            assertEquals(0, actions)
            assertFalse(job.isActive)
        }

    @Test
    fun aNewMessageReplacesTheOneOnScreen() =
        runTest(UnconfinedTestDispatcher()) {
            val host = SnackbarHostState()
            var firstActions = 0

            val first =
                postMessage(host, "First", actionLabel = "Undo", onMessageShown = {}, onAction = { firstActions++ })
            postMessage(host, "Second", actionLabel = null, onMessageShown = {}, onAction = {})
            first.join()

            assertEquals("Second", host.currentSnackbarData?.visuals?.message)
            assertEquals(0, firstActions)

            host.currentSnackbarData?.dismiss()
        }
}
