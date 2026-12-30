package org.vndba.core.media

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.vndba.core.logging.ExpectedFailure
import java.io.IOException

class OriginalImageTest {
    private suspend fun failureOf(thrown: Throwable): Throwable? = runCatching { exporting { throw thrown } }.exceptionOrNull()

    @Test
    fun aFailureIsAnExpectedFailure() =
        runTest {
            for (thrown in listOf(IOException(), SecurityException(), IllegalArgumentException())) {
                val failure = failureOf(thrown)

                assertTrue("$thrown", failure is ImageExportException)
                assertTrue("$thrown", failure is ExpectedFailure)
                assertSame(thrown, failure?.cause)
            }
            // The last one is already the failure to give: it is not wrapped a second time.
            for (thrown in listOf(CancellationException(), IllegalStateException(), ImageExportException(null))) {
                assertSame(thrown, failureOf(thrown))
            }
            assertEquals("done", exporting { "done" })
        }
}
