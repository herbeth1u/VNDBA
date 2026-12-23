package org.vndba.support.vndbtesting

import org.junit.Assume.assumeTrue
import org.vndba.core.network.createOkHttpClient
import org.vndba.core.testing.RecordingErrorReporter
import org.vndba.support.vndbclient.VndbApi
import org.vndba.support.vndbclient.createVndbApi

/** The real client of the contract tests (`API-TEST-3`): the same code as the app, a test `User-Agent`. */
fun liveApi(): VndbApi = createVndbApi(createOkHttpClient(userAgent = "VNDBA-contract-test"), RecordingErrorReporter())

/** The token of the environment, or a skipped test (`API-TEST-4`). It is never printed or put in a message. */
fun requireToken(): String {
    val token = System.getenv("VNDB_TOKEN")
    assumeTrue("VNDB_TOKEN is not set", !token.isNullOrBlank())
    return token
}
