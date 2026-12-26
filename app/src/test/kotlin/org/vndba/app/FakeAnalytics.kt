package org.vndba.app

import org.vndba.core.logging.Analytics

/** A backend that keeps what it received. */
class FakeAnalytics : Analytics {
    val captured = mutableListOf<Throwable>()

    var reloads: Int = 0
        private set

    override suspend fun capture(throwable: Throwable) {
        captured += throwable
    }

    override suspend fun reload() {
        reloads++
    }
}
