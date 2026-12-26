package org.vndba.core.testing

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.vndba.core.common.AppDispatchers
import org.vndba.core.info.AppInfo
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.logging.ExpectedFailure
import org.vndba.core.logging.FeatureFlagReader
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.coroutines.CoroutineContext
import kotlin.reflect.KClass
import kotlin.reflect.KType

/** Keeps what was reported. It ignores an [ExpectedFailure], as every [ErrorReporter] does (`ARCH-STATE-20`). */
class RecordingErrorReporter : ErrorReporter {
    val captured = mutableListOf<Throwable>()

    var reloads: Int = 0
        private set

    override suspend fun capture(throwable: Throwable) {
        if (throwable !is ExpectedFailure) captured += throwable
    }

    override suspend fun reload() {
        reloads++
    }
}

/**
 * The flags of [answer], by key. A null [answer] is a server that gave no usable one. It converts nothing: a value that
 * is not an instance of the class that the caller wants is null.
 */
class FakeFeatureFlagReader(
    var answer: Map<String, Any>? = null,
) : FeatureFlagReader {
    override suspend fun reload(): Boolean = answer != null

    @Suppress("UNCHECKED_CAST") // `isInstance` checks the class. The arguments of a generic type are not checked.
    override fun <T : Any> flag(
        key: String,
        type: KType,
    ): T? = answer?.get(key)?.takeIf { (type.classifier as? KClass<*>)?.isInstance(it) == true } as T?
}

/**
 * Both dispatchers are [dispatcher]. The default value shares the scheduler of `Dispatchers.Main`: a ViewModel test
 * creates this class after [MainDispatcherRule] has started (TEST-3), never in a field of the test class.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TestAppDispatchers(
    dispatcher: CoroutineDispatcher = UnconfinedTestDispatcher(),
) : AppDispatchers {
    override val io: CoroutineDispatcher = dispatcher
    override val default: CoroutineDispatcher = dispatcher
}

/** A release build unless a test asks for a debug build. */
@Suppress("LongParameterList") // One parameter per member of `AppInfo`, each with a default.
class FakeAppInfo(
    override val isDebug: Boolean = false,
    override val versionName: String = "5.0.0",
    override val dataStoreDirectory: File = File(System.getProperty("java.io.tmpdir"), "fake-datastore"),
    override val versionCode: Long = 50_000L,
    override val packageName: String = "org.vndba.app",
    override val osVersion: String = "16",
    override val deviceModel: String = "Fake device",
    override val noBackupDirectory: File = File(System.getProperty("java.io.tmpdir"), "fake-no-backup"),
) : AppInfo

/** Counts how many times a block was dispatched on it, and runs the block at once. */
class CountingDispatcher : CoroutineDispatcher() {
    var count = 0
        private set

    override fun dispatch(
        context: CoroutineContext,
        block: Runnable,
    ) {
        count++
        block.run()
    }
}

/** A clock that the test moves. Its zone is UTC. */
class MutableClock(
    var instant: Instant,
) : Clock() {
    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this

    override fun instant(): Instant = instant
}
