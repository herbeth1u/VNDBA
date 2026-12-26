# Lot LT - Contracts
Purpose: define exactly what the lot consumes and what it exposes, so that later lots depend on these names and on nothing else.
Status: draft, last reviewed 2026-12-26

## Consumes
| Source lot | Contract used | Where it is defined |
|---|---|---|
| LA | `AppViewModel`, `AppScreen`, `ErrorReporter`, `Analytics`, `onEachReporting`, `errorReportingExceptionHandler`, `AppErrorReporter` | [LA](../LA.md), and the code in `core/logging/src/main/kotlin/org/vndba/core/logging/` |
| L1 | `VndbaTheme`, `MessageEffect`, `MessageUiState`, `UiText`, `PreviewLightDark` usage | [L1](../L1.md), and the code in `domain/designsystem/src/main/kotlin/org/vndba/domain/designsystem/` |
| L2 | `createOkHttpClient`, `NetworkException`, `VndbApi`, `VndbClientSettings`, `vndbClientModule` | [L2](../L2/contracts.md#exposes) |
| L4 | `LoginRoute`, `LoginUiState`, `LoginViewModel` | [L4](../L4/contracts.md#exposes) |
| L5 | `VnListRepository.sync`, `SyncVnListUseCase`, `Context.openCustomTab`, `VnListUiState` | [L5](../L5/contracts.md#exposes) |
| L6 | `PreferencesRepository`, `UserPreferences`, `PreferencesViewModel`, `PreferencesScreen`, `SwitchPreference`, `PreferenceSection`, the DataStore pattern of `:data:preferences`, `LaunchEffectsRule`, `PreferencesTestRule` | [L6](../L6/contracts.md#exposes) |

## Exposes
One block per contract. The behaviour of each function is in [behaviour](behaviour.md). A file named here without "changed" is new. Every new module applies `id("vndba.jvm.library")`, except `:feature:welcome` (`id("vndba.android.library")` and `id("vndba.compose")`).

### 1. The application facts of `:core:info`
Module `:core:info`, file `core/info/src/main/kotlin/org/vndba/core/info/AppInfo.kt` (changed). The three members that exist stay. These five are added:
```kotlin
interface AppInfo {
    /** The `versionCode` of the running application, for example `50000`. */
    val versionCode: Long

    /** The application id, for example `org.vndba.app`. */
    val packageName: String

    /** The version of the operating system, for example `16`. Never blank. */
    val osVersion: String

    /** The model of the device, never the name that the user gave to it. Never blank. */
    val deviceModel: String

    /** A private directory that is never part of a backup. */
    val noBackupDirectory: File
}
```
The same file gets this extension property:
```kotlin
/** `<packageName>@<versionName>+<versionCode>`: tells which `mapping.txt` reads a trace. */
val AppInfo.releaseIdentifier: String get() = "$packageName@$versionName+$versionCode"
```
Guarantees:
1. `AndroidAppInfo` of `:app` implements them: `PackageInfo.longVersionCode` from API 28 and `PackageInfo.versionCode.toLong()` below, `context.packageName`, `Build.VERSION.RELEASE`, `Build.MODEL`, `context.noBackupFilesDir`. A blank `RELEASE` or `MODEL` gives `unknown`.
2. `FakeAppInfo` of `:core:testing` gets the five members as constructor parameters after the three that exist, with the defaults `50_000L`, `"org.vndba.app"`, `"16"`, `"Fake device"` and `File(System.getProperty("java.io.tmpdir"), "fake-no-backup")`.

### 2. The generic telemetry contracts of `:core:logging`
Module `:core:logging`, files in `core/logging/src/main/kotlin/org/vndba/core/logging/`: `ErrorReporter.kt` (changed), `Analytics.kt` (changed), `TelemetrySettings.kt`, `FeatureFlagReader.kt`.
```kotlin
interface ErrorReporter {
    suspend fun capture(throwable: Throwable)

    /** Makes every backend follow the stored consent: started when it is granted, stopped otherwise. Idempotent. */
    suspend fun reload()
}

interface Analytics {
    suspend fun capture(throwable: Throwable)

    /** Reads the stored consent, then starts or stops this backend. Idempotent. */
    suspend fun reload()
}

/** The parameters of a telemetry backend, read again at every use. No function throws an `IOException`. */
interface TelemetrySettings {
    suspend fun isConsentGranted(): Boolean

    /** From 0.0 to 1.0. */
    suspend fun errorSampleRate(): Double

    /** From 50 to 1000. */
    suspend fun maxMessageChars(): Int

    /** At least 0. */
    suspend fun maxErrorsPerProcess(): Int

    /** A random UUID, the same at every call. */
    suspend fun anonymousId(): String
}

/** The flags of the server, already converted to the type that the caller wants. */
interface FeatureFlagReader {
    /** Asks the server for every flag, in one request. False when no usable answer came, or when the backend is stopped. Never throws, except a cancellation. */
    suspend fun reload(): Boolean

    /** What the extension [flag] calls. */
    fun <T : Any> flag(key: String, type: KType): T?
}

/**
 * The value of the flag [key] in the last answer, as a [T]: `Boolean`, `Int`, `Double`, `String`, a `List` of them, or a
 * `@Serializable` class for a JSON object. Null when the flag is absent or when its value is not a [T]. Never throws.
 */
inline fun <reified T : Any> FeatureFlagReader.flag(key: String): T? = flag(key, typeOf<T>())
```
Guarantees:
1. `AppErrorReporter.reload()` of `:app` calls `reload()` of every bound `Analytics`, in the order of the list, in a debug build too. `AppErrorReporter.capture` does not change.
2. The call is `reader.flag<Int>("my_number")`, `reader.flag<MySettings>("my_object")` or `reader.flag<Boolean>("my_feature") == true`. The function with the reified type is an extension, because Kotlin does not allow `inline` on a member of an interface.
3. `FakeFeatureFlagReader(var answer: Map<String, Any>? = null)` is added to `:core:testing`, in `TestDoubles.kt`: `reload()` returns `answer != null`, and `flag` returns the value of the key when it is an instance of the class of `type`, null otherwise.
4. `RecordingErrorReporter` of `:core:testing` gets `var reloads: Int = 0` (private setter), increased by `reload()`. `FakeAnalytics` of `:app` gets the same.
5. The KDoc sentences "`reload()` is not here yet: it arrives with the telemetry lot that needs it." are deleted.

### 3. The masking of `:core:logging`
Module `:core:logging`, package `org.vndba.core.logging.scrub`, files `core/logging/src/main/kotlin/org/vndba/core/logging/scrub/PhScrub.kt` and `PhThrottle.kt`.
```kotlin
object PhScrub {
    /** Masks an exception message with the nine rules. null gives null. */
    fun message(raw: String?, maxChars: Int): String?

    /** Masks the path, the query and the credentials of a URL. Keeps the scheme, the host and the port. */
    fun maskUrl(url: String): String

    /** The masked path of a URL, without host and without query. At least "/". */
    fun maskPath(url: String): String

    /** Applies [message] to the `value` of each entry of an `$exception_list`. Returns a copy. */
    fun exceptionList(list: Any?, maxChars: Int): Any?

    /** Replaces the `value` of each entry of an `$exception_list` by `<redacted>`. Returns a copy. */
    fun redactedList(list: Any?): Any?
}

/** The volume guard of the non-fatal errors. Thread-safe. The count starts at 0 with the instance and never goes down. */
class PhThrottle {
    fun allow(
        fatal: Boolean,
        sampleRate: Double,
        maxPerProcess: Int,
        random: Double = kotlin.random.Random.nextDouble(),
    ): Boolean
}
```

### 4. The messages of the network errors (`:core:network`, `:support:vndbclient`)
The network code masks nothing: the message of an exception is complete, whatever its type, and `PhScrub` is the only place that masks (owner, Q18).

Module `:core:network`, file `core/network/src/main/kotlin/org/vndba/core/network/NetworkException.kt` (changed). `NetworkException.Unknown` does not change: its message still ends with the first characters of the body. `Malformed` gets the message of the decoder:
```kotlin
/** [reason] is the simple class name of the decoding exception, [detail] its message. The detail can quote the body. */
class Malformed(
    endpoint: String,
    val reason: String,
    val detail: String? = null,
) : NetworkException(endpoint, "Malformed response from $endpoint: $reason" + detail?.let { ": $it" }.orEmpty())
```
Module `:support:vndbclient`, file `VndbApi.kt` (changed): the four places that build a `Malformed` from an exception give it `detail = (failure.cause ?: failure).message`, from the exception that gives `reason`. `PageLimitExceeded` has no detail. The KDoc of `readBody` no longer says that the message is never read.

Guarantees:
1. `Malformed` still has no `cause`, and no `NetworkException` holds the `Authorization` header or the token (L2, invariant L2-I1). The detail of a `NoTransformationFoundException` names the `Accept` header of the request, which is always `application/json`.
2. `VndbClientSettings.maxErrorBodyChars` still cuts `Unknown.body`. The detail of `Malformed` is cut by `PhScrub` only.

### 5. The PostHog backend, `:core:logging-posthog` (new module)
Path `core/logging-posthog`, accessor `projects.core.loggingPosthog`, package `org.vndba.core.logging.posthog`, files in `core/logging-posthog/src/main/kotlin/org/vndba/core/logging/posthog/`.
```kotlin
// PostHogOptions.kt
class PostHogOptions(
    val token: String,
    val host: String = "https://eu.i.posthog.com",
    /** The longest wait for the queue to be sent when the backend stops. */
    val drainTimeout: Duration = 3.seconds,
)

// PostHogModule.kt
/** The name under which the `OkHttpClient` of PostHog is registered (ADR 0016). */
const val POSTHOG_OKHTTP_CLIENT: String = "posthog"

val postHogModule: Module =
    module {
        single(named(POSTHOG_OKHTTP_CLIENT)) { createOkHttpClient() }
        single {
            PostHogAnalytics(
                options = get(),
                appInfo = get(),
                settings = inject(),
                httpClient = inject(named(POSTHOG_OKHTTP_CLIENT)),
                dispatchers = get(),
            )
        } bind Analytics::class
        single<FeatureFlagReader> { PostHogFeatureFlagReader() }
    }

// PostHogAnalytics.kt
internal class PostHogAnalytics(
    private val options: PostHogOptions,
    private val appInfo: AppInfo,
    private val settings: Lazy<TelemetrySettings>,
    private val httpClient: Lazy<OkHttpClient>,
    private val dispatchers: AppDispatchers,
) : Analytics

// PostHogFeatureFlagReader.kt
internal class PostHogFeatureFlagReader : FeatureFlagReader

// PhContext.kt
internal class PhContext(private val appInfo: AppInfo) : PostHogContext

// PhBeforeSend.kt
internal class PhBeforeSend(
    private val settings: TelemetrySettings,
    private val throttle: PhThrottle,
    /** A test replaces it to make the masking fail. */
    private val mask: (list: Any?, maxChars: Int) -> Any? = PhScrub::exceptionList,
) : PostHogBeforeSend
```
Guarantees:
1. This module is the only one that depends on `com.posthog:posthog`.
2. `settings` and `httpClient` are `Lazy`, and are read at the first `reload()` or `capture()`, never in the constructor. Without it, Koin has a cycle: `ErrorReporter` needs `PostHogAnalytics`, which needs `TelemetrySettings`, whose stores need `ErrorReporter`.
3. The module does not bind `PostHogOptions`, `TelemetrySettings`, `AppInfo` or `AppDispatchers`: `:app` and `:domain:telemetry` do.

Its `build.gradle.kts`: `api(projects.core.logging)`, `implementation` of `projects.core.common`, `projects.core.info`, `projects.core.network`, `libs.posthog`, `libs.kotlinx.serialization.json`, `libs.koin.core`, and the plugin `libs.plugins.kotlin.serialization` for the sample class of its tests; `testImplementation` of `projects.core.testing`, `libs.mockwebserver3`, `libs.koin.test`, `libs.koin.test.junit4`, `libs.kotlinx.coroutines.test`.

### 6. The consent in `:data:preferences`
The consent is a preference like the others. Module `:data:preferences`, files in `data/preferences/src/main/kotlin/org/vndba/data/preferences/`, all changed: `model/UserPreferences.kt`, `PreferencesRepository.kt`, `PreferencesDataModule.kt`, `datastore/PreferenceKeys.kt`, `datastore/PreferenceMapping.kt`, `datastore/PreferencesDataStoreDataSource.kt`.
```kotlin
// model/UserPreferences.kt
/** The choice of the user on the crash reports. [Unknown]: no choice was made yet. */
enum class Consent { Unknown, Granted, Denied }

data class UserPreferences(
    // the eight members of L6, then:
    val crashReports: Consent, // Consent.Unknown in UserPreferences.Default
)

// PreferencesRepository.kt
suspend fun setCrashReports(value: Consent)

// datastore/PreferenceKeys.kt
val CRASH_REPORTS = stringPreferencesKey("crash_reports") // "unknown", "granted" or "denied"

// datastore/PreferencesDataStoreDataSource.kt: the parameter errorReporter is removed
internal class PreferencesDataStoreDataSource(private val store: DataStore<Preferences>)
```
Guarantees:
1. An absent key, an unknown text or a file that cannot be read gives `Consent.Unknown`.
2. `preferences` no longer reports the `IOException` of a read: a report reads the consent in this same file, fails again, and never ends. It still emits the defaults. The corruption is still given to `ErrorReporter`.

### 7. The anonymous identifier, `:data:telemetry` (new module)
Package `org.vndba.data.telemetry`, files in `data/telemetry/src/main/kotlin/org/vndba/data/telemetry/`.
```kotlin
// TelemetryIdRepository.kt
class TelemetryIdRepository internal constructor(
    private val local: TelemetryDataStoreDataSource,
) {
    /** The stored random UUID, created at the first call. Never throws an `IOException`. */
    suspend fun anonymousId(): String
}

// TelemetryDataModule.kt
val telemetryDataModule: Module
```
```kotlin
// datastore/TelemetryDataStoreDataSource.kt
internal class TelemetryDataStoreDataSource(private val store: DataStore<Preferences>) {
    /** The stored text, or null when there is none or when the file cannot be read. */
    suspend fun anonymousId(): String?

    /** In one edit: keeps the valid UUID that is there, or else writes [candidate]. Returns what the file holds. Throws an `IOException` when the file cannot be written. */
    suspend fun keepOrStore(candidate: String): String
}
```
Internal: `datastore/TelemetryDataStoreFactory.kt`, `internal const val TELEMETRY_STORE_SCOPE = "telemetry-store"`, `internal const val TELEMETRY_FILE_NAME = "telemetry.preferences_pb"`.

### 8. The remote configuration, `:data:config` (new module)
Package `org.vndba.data.config`, files in `data/config/src/main/kotlin/org/vndba/data/config/`.
```kotlin
// model/RemoteConfig.kt
data class RemoteConfig(
    val errorSampleRate: Double,
    val maxMessageChars: Int,
    val maxErrorsPerProcess: Int,
    /** `major.minor.patch`, or null when there is no minimum. */
    val minSupportedAppVersion: String?,
    val privacyPolicyUrl: String,
    val tokenPageUrl: String,
    val genres: List<String>,
    val listFreshSeconds: Int,
    val listFullReadSeconds: Int,
    val vndbClient: VndbClientConfig,
) {
    companion object {
        /** The only definition of these defaults. The values are in the table "The flags" of behaviour.md. */
        val Default: RemoteConfig
    }
}

// model/VndbClientConfig.kt
/** The settings of the VNDB client, as plain values. `:data:config` does not know the client. */
data class VndbClientConfig(
    val bucketCapacity: Int,
    val bucketRefillMs: Int,
    val maxRetries: Int,
    val backoffSeconds: List<Double>,
    val maxRetryAfterSeconds: Int,
    val maxPages: Int,
    val maxResultsPerPage: Int,
    val maxFilterPredicates: Int,
    val maxIdsInOr: Int,
    val connectTimeoutSeconds: Double,
    val socketTimeoutSeconds: Double,
    val callTimeoutSeconds: Double,
    val maxErrorBodyChars: Int,
)

// RemoteConfigRepository.kt
class RemoteConfigRepository internal constructor(
    private val remote: ConfigRemoteDataSource,
    private val local: ConfigDataStoreDataSource,
) {
    /** The stored values, or the default of each one that is absent. Never fails, and needs no consent and no network. */
    val config: Flow<RemoteConfig>

    /** Reads the flags of the server once per process and stores them. Throws an `IOException` when the file cannot be written. */
    suspend fun refresh()
}

// ConfigDataModule.kt
val configDataModule: Module
```
The internal classes:
```kotlin
// model/ConfigValues.kt
/** The 22 values of an answer or of the file, one nullable member per flag, in the order of the table "The flags". Null: no usable value. */
internal data class ConfigValues(/* 22 members, for example */ val errorSampleRate: Double?) {
    /** True when every member is null. */
    val isEmpty: Boolean

    /** The same values, null in place of each one that is out of its bounds. */
    fun checked(): ConfigValues

    /** A complete configuration: the default in place of each null. */
    fun toRemoteConfig(): RemoteConfig
}

// remote/ConfigRemoteDataSource.kt
internal class ConfigRemoteDataSource(private val flags: FeatureFlagReader) {
    /** One `flag<T>` per key of the table "The flags", then `checked()`. Null when the server gave no usable answer. */
    suspend fun fetch(): ConfigValues?
}

// datastore/ConfigDataStoreDataSource.kt
internal class ConfigDataStoreDataSource(private val store: DataStore<Preferences>) {
    /** Always emits a complete configuration: each value is the stored one, or else its default. Never fails on an `IOException`. */
    val config: Flow<RemoteConfig>

    /** In one edit: writes each value that is not null, and removes the key of each null. Throws an `IOException` when the file cannot be written. */
    suspend fun replace(values: ConfigValues)
}

// datastore/ConfigKeys.kt
/** The 22 keys of the file. No other file names them. */
internal object ConfigKeys
```
Also internal: `datastore/ConfigDataStoreFactory.kt`, `internal const val CONFIG_STORE_SCOPE = "config-store"`, `internal const val CONFIG_FILE_NAME = "config.preferences_pb"`. The package `remote` does not import DataStore, and the package `datastore` does not import `remote`: `ConfigValues` is what they share. How `config` falls back is in [behaviour](behaviour.md#the-stored-configuration).

The module depends on `:core:common`, `:core:info` and `:core:logging`. It does not depend on a `:support` module.

### 9. The settings of the VNDB client, read when it is first used
Module `:support:vndbclient`, files `VndbClientSettingsProvider.kt` (created), `VndbApi.kt` and `VndbClientModule.kt` (changed), in `support/vndbclient/src/main/kotlin/org/vndba/support/vndbclient/`.
```kotlin
// VndbClientSettingsProvider.kt
/** Where the client takes its settings, once, before its first request. */
fun interface VndbClientSettingsProvider {
    suspend fun settings(): VndbClientSettings
}

// VndbApi.kt
/** What the client is made of once its settings are known. */
class VndbConnection(
    val settings: VndbClientSettings,
    val caller: HttpCaller,
)

fun interface VndbConnector {
    suspend fun connect(): VndbConnection
}

class VndbApi(
    private val config: VndbConfig,
    private val errorReporter: ErrorReporter,
    private val connector: VndbConnector,
    private val json: Json = NetworkJson,
) {
    /** The settings in force. The first call connects. */
    suspend fun settings(): VndbClientSettings
}

fun createVndbApi(
    okHttpClient: OkHttpClient,
    errorReporter: ErrorReporter,
    config: VndbConfig = VndbConfig(),
    settingsProvider: VndbClientSettingsProvider = VndbClientSettingsProvider { VndbClientSettings() },
    logging: HttpLogging? = null,
    timeSource: TimeSource.WithComparableMarks = TimeSource.Monotonic,
): VndbApi
```
Guarantees:
1. `query`, `pages`, `get` and `decode` keep their signatures. The settings and the bucket are those of the first use, until the process ends.
2. The two checks of the limits of `pages` now throw at the first collection of the flow, not at the call.
3. `vndbClientModule` no longer binds `VndbClientSettings`. It passes `settingsProvider = get()`, which `sessionDataModule` binds. The four other `:data` modules that use `VndbApi` do not bind it: in the app, `:data:session` is always loaded, and `AppModuleTest` fails if it is not. `liveVndbModule` of `:support:vndbtesting` binds `VndbClientSettingsProvider { VndbClientSettings() }`. `FakeVndbServer` builds `VndbApi(get(), get(), VndbConnector { VndbConnection(settings, get()) })` and no longer binds `settings`.
4. The bridge is in `:data:session`, the one module that sees both `:support:vndbclient` and `:data:config`. `SessionRepository` does not change. `sessionDataModule` gets `includes(vndbClientModule, configDataModule)` and this definition, which reads no file when it is created (`PROD-7`):
```kotlin
// SessionDataModule.kt
single<VndbClientSettingsProvider> {
    val repository = get<RemoteConfigRepository>()
    VndbClientSettingsProvider { repository.config.first().vndbClient.toSettings() }
}

// remote/VndbClientSettingsMapper.kt (created)
/** The same thirteen values, with a `Duration` for each time. */
internal fun VndbClientConfig.toSettings(): VndbClientSettings
```
5. The KDoc of `VndbFilter.kt` that names `VndbApi.settings.maxIdsInOr` names `VndbApi.settings().maxIdsInOr`.

### 10. The ages of the synchronisation
Module `:data:vnlist`, file `data/vnlist/src/main/kotlin/org/vndba/data/vnlist/model/VnListSyncAges.kt`:
```kotlin
/** From which age, in seconds, an automatic synchronisation ([fresh]) and a full read ([fullRead]) are due. */
data class VnListSyncAges(
    val fresh: Long,
    val fullRead: Long,
)
```
`VnListRepository.sync` gets the parameter `ages: VnListSyncAges` after `trigger`. In `VnListSyncPlan.kt`, `FRESH_SECONDS` and `FULL_READ_SECONDS` are deleted, `isFresh` gets the last parameter `freshSeconds: Long`, and `planFullRead` gets the last parameter `fullReadSeconds: Long`.

Module `:domain:vnlist`: `SyncVnListUseCase(sessionRepository, vnListRepository, remoteConfigRepository: RemoteConfigRepository)`, with `configDataModule` in the `includes` of `vnListDomainModule`.

### 11. The dispatch of the consent, `:domain:telemetry` (new module)
Package `org.vndba.domain.telemetry`, files in `domain/telemetry/src/main/kotlin/org/vndba/domain/telemetry/`.
```kotlin
// UpdateTrackingWithConsentUseCase.kt
class UpdateTrackingWithConsentUseCase(
    private val errorReporter: ErrorReporter,
    private val remoteConfigRepository: RemoteConfigRepository,
) {
    suspend operator fun invoke(enabled: Boolean)
}

// AppTelemetrySettings.kt
class AppTelemetrySettings(
    private val preferencesRepository: PreferencesRepository,
    private val remoteConfigRepository: RemoteConfigRepository,
    private val telemetryIdRepository: TelemetryIdRepository,
) : TelemetrySettings

// TelemetryDomainModule.kt
val telemetryDomainModule: Module =
    module {
        includes(preferencesDataModule, configDataModule, telemetryDataModule)
        single<TelemetrySettings> { AppTelemetrySettings(get(), get(), get()) }
        factoryOf(::UpdateTrackingWithConsentUseCase)
    }
```
Edges: `:data:preferences`, `:data:config` and `:data:telemetry` (`api`), `:core:logging`.

### 12. The welcome screen, `:feature:welcome` (new module)
Package and namespace `org.vndba.feature.welcome`, files in `feature/welcome/src/main/kotlin/org/vndba/feature/welcome/`.
```kotlin
// WelcomeUiState.kt
data class WelcomeUiState(
    val privacyPolicyUrl: String,
    /** The two buttons are enabled. */
    val canChoose: Boolean,
    val message: WelcomeMessageUiState?,
)

sealed interface WelcomeMessageUiState : MessageUiState {
    data object SaveFailed : WelcomeMessageUiState
}

// WelcomeViewModel.kt
class WelcomeViewModel(
    private val preferencesRepository: PreferencesRepository,
    remoteConfigRepository: RemoteConfigRepository,
    private val errorReporter: ErrorReporter,
    private val dispatchers: AppDispatchers,
) : ViewModel() {
    val uiState: StateFlow<WelcomeUiState>
    fun onAccept()
    fun onDecline()
    fun onMessageShown()
}

// WelcomeRoute.kt
@Composable
fun WelcomeRoute(
    @DrawableRes iconBackground: Int,
    @DrawableRes iconForeground: Int,
    modifier: Modifier = Modifier,
)

// WelcomeScreen.kt
@Composable
fun WelcomeScreen(
    uiState: WelcomeUiState,
    @DrawableRes iconBackground: Int,
    @DrawableRes iconForeground: Int,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onMessageShown: () -> Unit,
    modifier: Modifier = Modifier,
)

// WelcomeFeatureModule.kt
val welcomeFeatureModule: Module // includes(preferencesDataModule, configDataModule), viewModelOf(::WelcomeViewModel)
```
Edges: `:domain:designsystem`, `:domain:web`, `:data:preferences`, `:data:config`, `:core:common`, `:core:logging`.

### 13. The screens that change
| Module | Change |
|---|---|
| `:feature:preferences` | `PreferencesViewModel(repository, remoteConfigRepository: RemoteConfigRepository, errorReporter, dispatchers)`. `PreferencesChoices` gets the last member `sendCrashReports: Boolean`, which `toChoices()` fills with `crashReports == Consent.Granted`. `PreferencesUiState(choices, privacyPolicyUrl: String, message)`. `PreferenceChange.CrashReports(val enabled: Boolean)`. `PreferencesScreen` gets `onOpenPrivacyPolicy: () -> Unit` after `onChange`. `PreferenceControls.kt` gets `LinkPreference(title: String, description: String, onClick: () -> Unit)`, internal. New edges: `:data:config`, `:domain:web` |
| `:feature:login` | `LoginUiState` gets the last member `tokenPageUrl: String`, and `LoginViewModel` the parameter `remoteConfigRepository: RemoteConfigRepository` after `sessionRepository`. New edge: `:data:config` |
| `:feature:vnlist` | `VnListUiState` gets the last member `tokenPageUrl: String`, without a default, and `VnListViewModel` the parameter `remoteConfigRepository: RemoteConfigRepository` after `vnListRepository`. New edge: `:data:config` |
| `:domain:web` | `VndbLinks.kt` is deleted, with `TOKEN_PAGE_URL` |
| `:app` | `AppScreen` gets `Welcome`, between `Loading` and `Main`. `AppViewModel` gets `updateTracking: UpdateTrackingWithConsentUseCase` after `syncVnList`. New edges: `:feature:welcome`, `:domain:telemetry`, `:data:config` (tests only), `:core:logging-posthog` |

### 14. The token of PostHog (`:app` and `build-logic`)
File `build-logic/convention/src/main/kotlin/PostHogTokenRules.kt`:
```kotlin
/** The Gradle property that replaces the production token in a local build. */
const val POSTHOG_TOKEN_PROPERTY: String = "vndba.posthogToken"

/** The token to compile. Throws a `GradleException` when [override] is set in CI or is not a project token. */
fun resolvePostHogToken(production: String, override: String?, isCi: Boolean): String
```
In `app/build.gradle.kts`: `buildFeatures { buildConfig = true }` and
```kotlin
// TEL-10: public by design, the same in every published build.
val postHogProductionToken = "<the value given by the owner, see the stop conditions of README.md>"

defaultConfig {
    val token =
        resolvePostHogToken(
            production = postHogProductionToken,
            override = providers.gradleProperty(POSTHOG_TOKEN_PROPERTY).orNull,
            isCi = providers.environmentVariable("CI").orNull == "true",
        )
    buildConfigField("String", "POSTHOG_TOKEN", "\"$token\"")
}
```
`AppModule.kt` binds `single { PostHogOptions(token = BuildConfig.POSTHOG_TOKEN) }` in `appStateModule`, and `appModule` includes `welcomeFeatureModule`, `telemetryDomainModule` and `postHogModule`.

### 15. The privacy policy page
File `site/privacy/index.html`, published at `https://herbeth1u.github.io/VNDBA/privacy/` by `.github/workflows/pages.yml`. The text is in [behaviour](behaviour.md#the-text-of-the-page).

### 16. The rules for the instrumented tests of `:app`
Files `app/src/androidTest/kotlin/org/vndba/app/ConsentTestRule.kt` and `FakePostHog.kt`.
```kotlin
/** Starts each test with [initial] as the stored consent and with [FakePostHog] in place of the network. Ends with no choice. */
internal class ConsentTestRule(
    private val initial: Consent = Consent.Denied,
) : ExternalResource() {
    val repository: PreferencesRepository
}

/** Answers in place of PostHog. It never calls `chain.proceed`, so no request leaves the device. */
internal object FakePostHog : Interceptor {
    /** The method and the path of each request, in order. */
    val requests: List<String>
    fun reset()
}
```
Every later instrumented test that starts `MainActivity` uses `ConsentTestRule` at the order 2.

## Invariants
| ID | Invariant (always true) | Tested by |
|---|---|---|
| LT-I1 | While the stored consent is not `Granted`, no PostHog request is sent and no queue folder is created | `PostHogStartTest`, `WelcomeFlowTest` in [tests](tests.md#tests) |
| LT-I2 | When `reload()` returns after a refusal, no `.event` file is left and no new report is taken. A request that was already waiting can still end, within about a second (owner, Q17) | `PostHogStopTest` in [tests](tests.md#tests) |
| LT-I3 | Every exception message that leaves the device went through `PhScrub.message`, in the whole chain of causes. When the masking fails, the event is sent with `<redacted>` in place of its messages | `PhBeforeSendTest`, `PostHogCaptureTest` in [tests](tests.md#tests) |
| LT-I4 | The only event sent is `$exception` | `PhBeforeSendTest`, `PostHogCaptureTest` in [tests](tests.md#tests) |
| LT-I5 | A crash gives one fatal event, on disk before the previous crash handler runs, and sent at the latest at the next start | `PostHogCrashTest` in [tests](tests.md#tests) |
| LT-I6 | No VNDB token is in an event, and no property holds data of the VNDB account. A text of an HTTP body can only be in the message of an exception, after `PhScrub` | `PhScrubTest`, `PostHogCaptureTest` in [tests](tests.md#tests) |
| LT-I7 | A debug build installs no crash handler of PostHog and gives no error to a backend | `PostHogStartTest`, `AppErrorReporterTest` in [tests](tests.md#tests) |
| LT-I8 | `config` always gives a complete configuration that every reader accepts. A flag that is absent or not usable gives its default. Without a usable answer, the stored values stay | `RemoteConfigRepositoryTest`, `ConfigValuesTest`, `VndbClientSettingsMapperTest` in [tests](tests.md#tests) |
| LT-I9 | A refusal never changes the stored remote configuration nor the anonymous identifier | `UpdateTrackingWithConsentUseCaseTest` in [tests](tests.md#tests) |
| LT-I10 | At most `telemetry_max_errors_per_process` non-fatal events are accepted per process, and a fatal one always is | `PhThrottleTest` in [tests](tests.md#tests) |
| LT-I11 | The splash waits for the stored consent only, never for PostHog | `AppViewModelTest` in [tests](tests.md#tests) |
| LT-I12 | After any sequence of choices, the state of PostHog follows the last stored one | `PostHogStopTest` in [tests](tests.md#tests) |
| LT-I13 | `com.posthog` is imported in `:core:logging-posthog` only, and `posthog-android` is nowhere | `ArchitectureTest`, `TelemetryGuardsTest` in [tests](tests.md#tests) |
| LT-I14 | A published build holds the production token | `PostHogTokenRulesTest`, `TelemetryGuardsTest` in [tests](tests.md#tests) |
| LT-I15 | The two hosts of PostHog are on the privacy policy page | `TelemetryGuardsTest` in [tests](tests.md#tests) |
