package org.vndba.domain.telemetry

import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockkClass
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.get
import org.koin.test.mock.MockProviderRule
import org.koin.test.mock.declareMock
import org.vndba.core.logging.TelemetrySettings
import org.vndba.data.config.RemoteConfigRepository
import org.vndba.data.config.model.RemoteConfig
import org.vndba.data.preferences.PreferencesRepository
import org.vndba.data.preferences.model.Consent
import org.vndba.data.preferences.model.UserPreferences
import org.vndba.data.telemetry.TelemetryIdRepository

/** `LT-I1`. The three Repositories are mocks (TEST-12). */
class AppTelemetrySettingsTest : KoinTest {
    @get:Rule
    val koinRule = KoinTestRule.create { modules(telemetryDomainModule) }

    @get:Rule
    val mockRule = MockProviderRule.create { mockkClass(it) }

    private val stored = MutableStateFlow(UserPreferences.Default)
    private val remote = MutableStateFlow(RemoteConfig.Default)

    @Before
    fun setUp() {
        declareMock<PreferencesRepository> { every { preferences } returns stored }
        declareMock<RemoteConfigRepository> { every { config } returns remote }
        declareMock<TelemetryIdRepository> { coEvery { anonymousId() } returns "the stored identifier" }
    }

    @Test
    fun eachReadIsNew() =
        runTest {
            val settings = get<TelemetrySettings>()

            for (consent in listOf(Consent.Unknown, Consent.Granted, Consent.Denied, Consent.Granted)) {
                stored.value = UserPreferences.Default.copy(crashReports = consent)
                assertEquals("$consent", consent == Consent.Granted, settings.isConsentGranted())
            }

            val changed = RemoteConfig.Default.copy(errorSampleRate = 0.25, maxMessageChars = 70, maxErrorsPerProcess = 3)
            for (config in listOf(RemoteConfig.Default, changed)) {
                remote.value = config
                assertEquals(config.errorSampleRate, settings.errorSampleRate(), 0.0)
                assertEquals(config.maxMessageChars, settings.maxMessageChars())
                assertEquals(config.maxErrorsPerProcess, settings.maxErrorsPerProcess())
            }
            assertEquals("the stored identifier", settings.anonymousId())
        }
}
