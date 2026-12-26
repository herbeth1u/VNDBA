package org.vndba.data.telemetry

import org.vndba.data.telemetry.datastore.TelemetryDataStoreDataSource
import org.vndba.data.telemetry.datastore.isUuid
import java.io.IOException
import java.util.UUID

/** The random identifier of the installation. It derives from nothing, and a refusal does not erase it (`LT-I9`). */
class TelemetryIdRepository internal constructor(
    private val local: TelemetryDataStoreDataSource,
) {
    /**
     * The stored random UUID, created at the first call. When the file cannot be read or written, the answer is a
     * random one for this call only. Never throws an `IOException`.
     */
    suspend fun anonymousId(): String {
        val stored = local.anonymousId()
        if (stored != null && isUuid(stored)) return stored
        val candidate = UUID.randomUUID().toString()
        return try {
            local.keepOrStore(candidate)
        } catch (_: IOException) {
            // Not reported: the report would read this file and fail again, without end.
            candidate
        }
    }
}
