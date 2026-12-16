package org.vndba.core.logging

/** Keeps what was reported, so that a test can assert on it. */
class FakeErrorReporter : ErrorReporter {
    val captured = mutableListOf<Throwable>()

    override suspend fun capture(throwable: Throwable) {
        captured += throwable
    }
}
