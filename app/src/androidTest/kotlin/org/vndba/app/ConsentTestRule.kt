package org.vndba.app

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.rules.ExternalResource
import org.koin.core.context.GlobalContext
import org.koin.core.context.loadKoinModules
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.vndba.core.logging.ErrorReporter
import org.vndba.core.logging.posthog.POSTHOG_OKHTTP_CLIENT
import org.vndba.data.preferences.PreferencesRepository
import org.vndba.data.preferences.model.Consent

/**
 * Starts each test with [initial] as the stored consent and with [FakePostHog] in place of the network. Ends with
 * PostHog stopped and no choice. Every test that starts `MainActivity` uses it at the order 2: without a choice, the app
 * shows the Welcome screen.
 */
internal class ConsentTestRule(
    private val initial: Consent = Consent.Denied,
) : ExternalResource() {
    val repository: PreferencesRepository get() = GlobalContext.get().get()

    fun stored(): Consent = runBlocking { repository.preferences.first().crashReports }

    override fun before() {
        installFakePostHog
        FakePostHog.reset()
        runBlocking { repository.setCrashReports(initial) }
    }

    override fun after() =
        runBlocking {
            repository.setCrashReports(Consent.Denied)
            GlobalContext.get().get<ErrorReporter>().reload()
            repository.setCrashReports(Consent.Unknown)
        }

    private companion object {
        /** Runs once per process, before anything creates the client: PostHog reads it at its first start. */
        val installFakePostHog: Unit by lazy {
            loadKoinModules(
                module {
                    single(named(POSTHOG_OKHTTP_CLIENT)) { OkHttpClient.Builder().addInterceptor(FakePostHog).build() }
                },
            )
        }
    }
}
