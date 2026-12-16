package org.vndba.app

import org.vndba.core.logging.ErrorReporter

/** Keeps what was reported, so that a test can assert on it (no `android.util.Log` on the JVM). */
class FakeErrorReporter : ErrorReporter {
    val captured = mutableListOf<Throwable>()

    override suspend fun capture(throwable: Throwable) {
        captured += throwable
    }
}
