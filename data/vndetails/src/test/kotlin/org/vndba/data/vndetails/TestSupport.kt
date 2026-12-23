package org.vndba.data.vndetails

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
 * The Repository that the real [vnDetailsDataModule] builds, over fakes of its edges only: the in-memory database of
 * the module, a clock that the test moves, a recording `ErrorReporter` and a VNDB that answers with [respond]
 * (`TEST-13`). The caller closes it, which closes the Koin application (`TEST-10`).
 */
class DetailsHarness(
    dispatcher: CoroutineDispatcher,
    var respond: MockRequestHandler = { error("This test must not send a request") },
) {
    private val server = FakeVndbServer { request -> respond(this, request) }
    val clock = MutableClock(CACHE_EPOCH)
    val reporter: RecordingErrorReporter = server.reporter
    val requests: List<HttpRequestData> get() = server.requests
    val database: DetailsTestDatabase =
        Room
            .inMemoryDatabaseBuilder<DetailsTestDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()
    val dao: VnDetailsDao = database.vnDetailsDao()
    private val application =
        koinApplication {
            modules(vnDetailsDataModule)
            modules(
                server.module,
                module {
                    single<VnDetailsDao> { dao }
                    single<Clock> { clock }
                    single<AppDispatchers> { TestAppDispatchers(dispatcher) }
                },
            )
        }
    val repository: VnDetailsRepository = application.koin.get()

    fun close() {
        application.close()
        database.close()
    }

    /** The first column of the first row of [sql], for the checks that the DAO has no function for. */
    suspend fun scalar(sql: String): Long =
        database.useReaderConnection { connection ->
            connection.usePrepared(sql) {
                it.step()
                it.getLong(0)
            }
        }

    suspend fun blobCount(): Long = scalar("SELECT COUNT(*) FROM vn_details_blob")

    suspend fun accessCount(): Long = scalar("SELECT COUNT(*) FROM vn_details_access")
}
