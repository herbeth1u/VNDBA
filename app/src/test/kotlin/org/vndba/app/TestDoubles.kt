package org.vndba.app

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.vndba.core.common.AppDispatchers
import org.vndba.core.info.AppInfo
import org.vndba.core.logging.Analytics
import org.vndba.core.logging.ErrorReporter
import java.io.File

/** A fake [AppInfo]: a release build unless a test asks for a debug build. */
class FakeAppInfo(
    override val isDebug: Boolean = false,
    override val versionName: String = "5.0.0",
    override val dataStoreDirectory: File = File(System.getProperty("java.io.tmpdir"), "vndba-fake-datastore"),
) : AppInfo

/** Keeps what was reported. */
class FakeErrorReporter : ErrorReporter {
    val captured = mutableListOf<Throwable>()

    override suspend fun capture(throwable: Throwable) {
        captured += throwable
    }
}

/** A backend that keeps what it received. */
class FakeAnalytics : Analytics {
    val captured = mutableListOf<Throwable>()

    override suspend fun capture(throwable: Throwable) {
        captured += throwable
    }
}

/**
 * Both dispatchers are unconfined test dispatchers that share the scheduler of `Dispatchers.Main`: create this class
 * after `Dispatchers.setMain(UnconfinedTestDispatcher())` (TEST-3), never in a field of the test class.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TestAppDispatchers : AppDispatchers {
    override val io: CoroutineDispatcher = UnconfinedTestDispatcher()
    override val default: CoroutineDispatcher = UnconfinedTestDispatcher()
}
