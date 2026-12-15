package org.vndba.domain.designsystem.message

import androidx.compose.material3.SnackbarHostState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MessageEffectTest {
    @Test
    fun showsTheTextThenCallsOnMessageShownWhenTheSnackbarIsDismissed() =
        runTest(UnconfinedTestDispatcher()) {
            val host = SnackbarHostState()
            var shown = 0

            val job = launch { host.showMessage("Refresh failed") { shown++ } }

            assertEquals("Refresh failed", host.currentSnackbarData?.visuals?.message)
            assertEquals(0, shown)
            host.currentSnackbarData?.dismiss()
            job.join()
            assertEquals(1, shown)
            assertNull(host.currentSnackbarData)
        }

    @Test
    fun doesNotCallOnMessageShownWhenANewerMessageCancelsTheOldOne() =
        runTest(UnconfinedTestDispatcher()) {
            val host = SnackbarHostState()
            var firstShown = 0
            var secondShown = 0

            val first = launch { host.showMessage("First") { firstShown++ } }
            assertNotNull(host.currentSnackbarData)
            first.cancel()
            first.join()
            val second = launch { host.showMessage("Second") { secondShown++ } }
            assertEquals("Second", host.currentSnackbarData?.visuals?.message)
            host.currentSnackbarData?.dismiss()
            second.join()

            assertEquals(0, firstShown)
            assertEquals(1, secondShown)
        }
}
