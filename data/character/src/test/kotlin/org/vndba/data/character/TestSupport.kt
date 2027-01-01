package org.vndba.data.character

import androidx.room3.Room
import androidx.room3.useReaderConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.request.HttpRequestData
import kotlinx.coroutines.CoroutineDispatcher
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.vndba.core.common.AppDispatchers
import org.vndba.core.testing.MutableClock
import org.vndba.core.testing.RecordingErrorReporter
import org.vndba.core.testing.TestAppDispatchers
import org.vndba.support.vndbtesting.FakeVndbServer
import java.time.Clock
import java.time.Instant

/** The instant of the fixed clock of the cache tests, plus half a second to check the truncation to the second. */
val CACHE_EPOCH: Instant = Instant.ofEpochSecond(1_700_000_000L, 500_000_000L)

/**
 * The Repository that the real [characterDataModule] builds, over fakes of its edges only: the in-memory database of
 * the module, a clock that the test moves, a recording `ErrorReporter` and a VNDB that answers with [respond]
 * (`TEST-13`). The caller closes it, which closes the Koin application (`TEST-10`).
 */
class CharacterHarness(
    dispatcher: CoroutineDispatcher,
    var respond: MockRequestHandler = { error("This test must not send a request") },
) {
    private val server = FakeVndbServer { request -> respond(this, request) }
    val clock = MutableClock(CACHE_EPOCH)
    val reporter: RecordingErrorReporter = server.reporter
    val requests: List<HttpRequestData> get() = server.requests
    private val database: CharacterTestDatabase =
        Room
            .inMemoryDatabaseBuilder<CharacterTestDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()
    val dao: CharacterDao = database.characterDao()
    private val application =
        koinApplication {
            modules(characterDataModule)
            modules(
                server.module,
                module {
                    single<CharacterDao> { dao }
                    single<Clock> { clock }
                    single<AppDispatchers> { TestAppDispatchers(dispatcher) }
                },
            )
        }
    val repository: CharacterRepository = application.koin.get()

    fun close() {
        application.close()
        database.close()
    }

    /** The number of rows, of every kind or of [kind]. */
    suspend fun rowCount(kind: Int? = null): Long {
        val filter = if (kind == null) "" else " WHERE kind = $kind"
        return database.useReaderConnection { connection ->
            connection.usePrepared("SELECT COUNT(*) FROM character_blob$filter") {
                it.step()
                it.getLong(0)
            }
        }
    }
}
