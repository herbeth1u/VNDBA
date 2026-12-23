package org.vndba.app

import org.vndba.core.logging.Analytics

/** A backend that keeps what it received. */
class FakeAnalytics : Analytics {
    val captured = mutableListOf<Throwable>()

    override suspend fun capture(throwable: Throwable) {
        captured += throwable
    }
}
