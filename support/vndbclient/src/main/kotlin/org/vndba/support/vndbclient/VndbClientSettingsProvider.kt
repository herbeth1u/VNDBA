package org.vndba.support.vndbclient

/** Where the client takes its settings, once, before its first request. */
fun interface VndbClientSettingsProvider {
    suspend fun settings(): VndbClientSettings
}
