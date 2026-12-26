# Lot L4 - Contracts
Purpose: define exactly what lot L4 consumes and what it exposes, so that later lots depend on these names and on nothing else.
Status: draft, last reviewed 2026-12-21

## Consumes
| Source lot | Contract used | Where it is defined |
|---|---|---|
| L0 | The convention plugins `vndba.jvm.library`, `vndba.android.library`, `vndba.compose` and `vndba.quality`, the version catalog, the task `checkModuleGraph`, the Konsist rules of `:app` | [L0](../L0.md) |
| L1 | The shell: `AppShell`, `AppNavigator` (`navigate`, `goBack`), `NavigationState`, `SettingsKey` and `VnListKey`, the placeholder screens of `:feature:settings` and `:feature:vnlist`, the Route and Screen split, the entry functions `settingsEntries()` and `vnListEntries()`. Real names and paths are read in the code: `app/src/main/kotlin/org/vndba/app/AppShell.kt`, `app/src/main/kotlin/org/vndba/app/navigation/AppNavigator.kt`, `feature/settings/src/main/kotlin/org/vndba/feature/settings/`, `feature/vnlist/src/main/kotlin/org/vndba/feature/vnlist/` | [L1](../L1.md) |
| L1 | `:domain:designsystem`: `AppTopBar`, `EmptyState`, `ErrorState`, `StateAction`, `LoadingBar`, `AppIcon` (a closed set), `VndbaTheme`, `PreviewSurface`, `UiText`. Paths: `domain/designsystem/src/main/kotlin/org/vndba/domain/designsystem/` | [L1](../L1.md) |
| LA | `ErrorReporter` of `:core:logging`: `suspend fun capture(throwable: Throwable)`, never throws; `ExpectedFailure`; `errorReportingExceptionHandler`. `AppDispatchers` of `:core:common`: `io` and `default`. `AppInfo` of `:core:info`: `isDebug`, `versionName`. The Koin bindings of `appStateModule` | [LA](../LA.md) |
| L2 | `SessionRepository.fetchAuthInfo(token): AuthInfo`, `AuthInfo(id, username, permissions)`, `SessionRemoteDataSource`, `sessionDataModule` of `:data:session`; `NetworkException` of `:core:network` (`Offline`, `Unauthorized`, `RateLimited`, `Server` are `ExpectedFailure`; `Malformed` and `Unknown` are reported once by the client); `VndbAuth.Token` and `VndbApi.get` of `:support:vndbclient`; `vndbClientModule` | [L2 contracts](../L2/contracts.md#5-data-modules), [L2 contracts](../L2/contracts.md#8-expected-failures-and-the-single-report-corelogging-corenetwork-and-app) |
| L3 | `VnListRepository.clearList()` and `VnDetailsRepository.clearDetailsCache()`, both `suspend` and both switching to `AppDispatchers.io` themselves; `vnListDataModule` and `vnDetailsDataModule`; the `databaseModule` of `:app` that provides the DAOs | [L3 contracts](../L3/contracts.md#4-datasource-repository-and-koin-module-of-datavnlist), [L3 contracts](../L3/contracts.md#6-datasource-codec-models-and-repository-of-datavndetails) |
| ADR 0020, ADR 0021, ADR 0023 | No startup reaction for the session, the IO dispatcher and the exception handler of every scope, the rule "an expected failure is never reported, an unexpected one once" | [ADR 0020](../../decisions/0020-startup-reactions-in-the-app-view-model.md), [ADR 0021](../../decisions/0021-flows-run-on-io-and-uncaught-exceptions-are-reported.md), [ADR 0023](../../decisions/0023-expected-failures-are-never-reported-unexpected-ones-once.md) |

## Exposes
Every block gives the module, the file path from the repository root, the exact code, then the guarantees. Visibility is public unless the code says `internal` or `private`. Imports are not written. A property or a function that is not in the code does not exist. Names that a block does not list (private helpers) are the implementer's, and no other file may depend on them.

### 1. Where the files of the app live: `:core:info` and `:app`
Module `:core:info`, file `core/info/src/main/kotlin/org/vndba/core/info/AppInfo.kt`. One property is added to the interface; the two existing ones are unchanged.
```kotlin
interface AppInfo {
    val isDebug: Boolean
    val versionName: String

    /** The directory of the DataStore files, inside the private storage of the app: `<filesDir>/datastore`. It may not exist yet. */
    val dataStoreDirectory: File
}
```
Module `:app`, file `app/src/main/kotlin/org/vndba/app/AndroidAppInfo.kt`. The class gains one line:
```kotlin
override val dataStoreDirectory: File = File(context.filesDir, "datastore")
```
The three fakes of `AppInfo` gain the same member, with a value that no test reads from the disk: `FakeAppInfo` in `app/src/test/kotlin/org/vndba/app/TestDoubles.kt` takes a constructor parameter `override val dataStoreDirectory: File = File(System.getProperty("java.io.tmpdir"), "vndba-fake-datastore")`; the private `FakeAppInfo` of `support/vndbclient/src/test/kotlin/org/vndba/support/vndbclient/VndbClientModuleTest.kt` and any other class that implements `AppInfo` take the same default.

Guarantees:
1. `dataStoreDirectory` is `<filesDir>/datastore` on the device and is never created by `AndroidAppInfo`: reading the property does no disk access beyond `Context.filesDir`.
2. No module other than `:app` reads Android to find a directory (`ARCH-MOD-10`).

### 2. Models and exceptions of `:data:session`
Module `:data:session`. Package `org.vndba.data.session`, directory `data/session/src/main/kotlin/org/vndba/data/session/`.

File `model/SessionModels.kt`. `AuthInfo` is unchanged; three types are added.
```kotlin
/** What the token allows. The names of the API are `listread` and `listwrite`; any other name is ignored. */
data class Permissions(
    val listRead: Boolean,
    val listWrite: Boolean,
)

/** Who the token belongs to. [userId] is the `id` of `/authinfo` (for example `u2`). */
data class Account(
    val userId: String,
    val username: String,
    val permissions: Permissions,
)

/** The session as the app sees it. It never holds the token. */
sealed interface Session {
    data object NotConnected : Session

    data class Connected(val account: Account) : Session

    /** The token was rejected during the session (401). The account and the local data are kept. */
    data class Expired(val account: Account) : Session
}
```
File `SessionException.kt`.
```kotlin
/** What [SessionRepository.withToken] throws when it cannot hand out a token. Both are normal outcomes (`ARCH-STATE-20`). */
sealed class SessionException(
    message: String,
) : Exception(message),
    ExpectedFailure {
    class NotConnected : SessionException("No VNDB account is logged in")

    class Expired : SessionException("The saved VNDB token was rejected")
}
```
Guarantees:
1. No message, `toString` or property of these types holds the token. `Session`, `Account` and `Permissions` never hold it either (`SEC-2`).

### 3. The DataStore source of `:data:session`
Module `:data:session`. Package `org.vndba.data.session.datastore`, directory `data/session/src/main/kotlin/org/vndba/data/session/datastore/`. The DataSource is `internal` and named after its source (`ARCH-MOD-12`). The file on the device is `<AppInfo.dataStoreDirectory>/session.preferences_pb`.

File `SessionDataStoreFactory.kt`.
```kotlin
internal const val SESSION_FILE_NAME: String = "session.preferences_pb"

/**
 * Builds the DataStore of the session, whose whole file is encrypted by [aead]. It does no disk access and does not
 * call [aead] until the first read or write (`PROD-7`). A file that is corrupted or that [aead] cannot decrypt is
 * replaced by empty preferences after [onCorruption] ran once.
 */
internal fun createSessionDataStore(
    directory: File,
    scope: CoroutineScope,
    aead: Aead,
    onCorruption: (CorruptionException) -> Unit,
): DataStore<Preferences>
```
File `SessionPreferenceKeys.kt`.
```kotlin
internal object SessionPreferenceKeys {
    /** The token. The file is encrypted as a whole, so no value is encrypted again. */
    val TOKEN = stringPreferencesKey("token")
    val USER_ID = stringPreferencesKey("user_id")
    val USERNAME = stringPreferencesKey("username")
    /** A subset of `listread` and `listwrite`. */
    val PERMISSIONS = stringSetPreferencesKey("permissions")
    /** True once a 401 was seen for the stored token. An absent key means false. */
    val EXPIRED = booleanPreferencesKey("expired")
    /** The `id` of the account whose data is in the local list database. It is removed by `clear()`, and lost with the file when the file is replaced. */
    val LIST_OWNER_ID = stringPreferencesKey("list_owner_id")
}
```
File `SessionDataStoreDataSource.kt`.
```kotlin
/** What the file holds when a token is stored. `toString` leaves [token] and [username] out (`SEC-2`). */
internal data class StoredSession(
    val token: String,
    val userId: String,
    val username: String,
    val permissions: Set<String>,
    val expired: Boolean,
) {
    override fun toString(): String = "StoredSession(userId=$userId, expired=$expired)"
}

internal class SessionDataStoreDataSource(
    private val store: DataStore<Preferences>,
) {
    /** The stored session, or null when `TOKEN`, `USER_ID` or `USERNAME` is absent. */
    val stored: Flow<StoredSession?>

    suspend fun listOwnerId(): String?

    /** Writes the six keys in one `edit`. If the encryption throws ([GeneralSecurityException]), the file is not touched. */
    suspend fun save(token: String, userId: String, username: String, permissions: Set<String>)

    /** Sets `EXPIRED` to true when the stored `TOKEN` equals [ifToken]; does nothing otherwise. One `edit`. */
    suspend fun markExpired(ifToken: String)

    /** Removes every key of the file, `LIST_OWNER_ID` included. One `edit`. */
    suspend fun clear()
}
```
Guarantees:
1. `createSessionDataStore` calls `directory.mkdirs()` inside `produceFile`, so the file can be created on the first write, and builds the store with `DataStoreFactory.create(serializer = AeadSerializer(aead, PreferencesFileSerializer, SESSION_FILE_NAME.encodeToByteArray()), corruptionHandler = ReplaceFileCorruptionHandler { onCorruption(it); emptyPreferences() }, scope = scope, produceFile = { directory.mkdirs(); File(directory, SESSION_FILE_NAME) })`. The third argument of `AeadSerializer` is the associated data. `onCorruption` is not a `suspend` function, because the lambda of `ReplaceFileCorruptionHandler` is not one.
2. `save` writes `TOKEN`, `USER_ID`, `USERNAME`, `PERMISSIONS`, sets `EXPIRED` to false and `LIST_OWNER_ID` to `userId` in a single `edit`; a reader sees the old state or the new state, never a mix.
3. The file never holds the token in clear (`SEC-1`, `SEC-2`): the bytes of `session.preferences_pb` contain neither the Latin-1 text of the token nor the name of a key after `save`.
4. The compare of `markExpired` is made inside the `edit`, so a call that holds an older token changes nothing once another token is stored.
5. `stored` is `null` when the file does not exist, when it is empty and when it was just replaced after a corruption. A missing file is read without a call to the `Aead`.

### 4. The Repository and the Koin module of `:data:session`
Module `:data:session`, package `org.vndba.data.session`.

File `SessionRepository.kt`. The constructor stays `internal` and the class stays final (`L2-I16`).
```kotlin
class SessionRepository internal constructor(
    private val remote: SessionRemoteDataSource,
    private val store: SessionDataStoreDataSource,
    private val dispatchers: AppDispatchers,
) {
    /** The session. It emits the stored value, then every change, without repeating a value. It never holds the token and runs on `dispatchers.io`. */
    val session: Flow<Session>

    /** The signature of L2: `GET /authinfo` with [token]. It stores nothing. A token that is not sendable gives [NetworkException.Unauthorized] without a request. */
    suspend fun fetchAuthInfo(token: String): AuthInfo

    /** The `id` of the account whose data is in the local list database, or null. */
    suspend fun listOwnerId(): String?

    /** Stores [token] and the account of [authInfo], with `expired` false, and records `authInfo.id` as the list owner. Only `listread` and `listwrite` are kept from `authInfo.permissions`. */
    suspend fun saveSession(token: String, authInfo: AuthInfo)

    /** Removes everything that the session stored, the list owner included. */
    suspend fun clearSession()

    /**
     * Hands the token to [block] and nothing else. Throws [SessionException.NotConnected] when no session is stored
     * (a file that cannot be decrypted counts as none) and [SessionException.Expired] when the session is expired, in both
     * cases without calling [block]. If [block] throws [NetworkException.Unauthorized], the stored session becomes
     * expired when it still holds the token that was handed out, and the same instance is rethrown.
     */
    suspend fun <T> withToken(block: suspend (token: String) -> T): T
}
```
Module `:support:vndbclient`, file `support/vndbclient/src/main/kotlin/org/vndba/support/vndbclient/VndbAuth.kt`. `VndbAuth.Token` keeps its property and its `toString`; its check moves to a function that a caller can use first.
```kotlin
class Token(
    val value: String,
) : VndbAuth {
    init {
        require(isSendable(value)) { "A token is not blank and holds only characters that an HTTP header can carry" }
    }

    override fun toString(): String = "VndbAuth.Token(***)"

    companion object {
        /** Whether [value] can be sent in the `Authorization` header: not empty, and visible ASCII characters only. It says nothing about the format of a VNDB token. */
        fun isSendable(value: String): Boolean = value.isNotEmpty() && value.all { it in '!'..'~' }
    }
}
```
Module `:data:session`, file `data/session/src/main/kotlin/org/vndba/data/session/remote/SessionRemoteDataSource.kt`.
```kotlin
/** `GET /authinfo` with the token. A token that a header cannot carry is refused here, as VNDB refuses an unknown one. */
suspend fun fetchAuthInfo(token: String): AuthInfoDto {
    if (!VndbAuth.Token.isSendable(token)) throw NetworkException.Unauthorized("GET /authinfo")
    return api.get<AuthInfoDto>("/authinfo", auth = VndbAuth.Token(token))
}
```
File `SessionDataModule.kt`.
```kotlin
val sessionDataModule: Module =
    module {
        includes(vndbClientModule)
        singleOf(::SessionRemoteDataSource)
        single {
            val dispatchers = get<AppDispatchers>()
            val errorReporter = get<ErrorReporter>()
            val handler = errorReportingExceptionHandler(errorReporter, CoroutineScope(SupervisorJob() + dispatchers.io))
            val scope = CoroutineScope(SupervisorJob() + dispatchers.io + handler)
            SessionDataStoreDataSource(
                createSessionDataStore(
                    directory = get<AppInfo>().dataStoreDirectory,
                    scope = scope,
                    aead = get(),
                    onCorruption = { scope.launch { errorReporter.capture(it) } },
                ),
            )
        }
        singleOf(::SessionRepository)
    }
```
`Aead` (`com.google.crypto.tink.Aead`), `AppInfo`, `AppDispatchers` and `ErrorReporter` are provided by `:app`; `sessionDataModule` binds none of them.

Build file `data/session/build.gradle.kts`: the lines `implementation(projects.core.common)`, `implementation(projects.core.info)`, `implementation(projects.core.logging)`, `implementation(projects.core.network)`, `implementation(libs.androidx.datastore.preferences)` and `implementation(libs.androidx.datastore.tink)` are added to `dependencies`. The module stays pure JVM (`vndba.jvm.library`).

Guarantees:
1. Creating `SessionRepository` or collecting nothing does no disk access, no Keystore access and no request (`PROD-7`).
2. `session` maps `StoredSession?` to `Session`: null gives `NotConnected`; otherwise `Account(userId, username, Permissions(listRead = "listread" in permissions, listWrite = "listwrite" in permissions))`, wrapped in `Expired` when `expired` is true and in `Connected` when it is false.
3. `saveSession` stores `authInfo.permissions.filter { it == "listread" || it == "listwrite" }.toSet()`.
4. Every `suspend` function switches to `dispatchers.io` with `withContext`, and `session` ends in `flowOn(dispatchers.io)` (`ARCH-STATE-18`).
5. `withToken` has no decryption step of its own: a file that cannot be decrypted was already replaced by the corruption handler, so it finds no session and throws `SessionException.NotConnected`.
6. `withToken` rethrows every exception of [block] unchanged. Only `NetworkException.Unauthorized` changes the stored state, and a `CancellationException` never does.
7. A corrupted file, or a file that cannot be decrypted, is reported once through `errorReporter.capture` by the corruption handler and reads as `NotConnected`.

### 5. Use cases of `:domain:session`
New module `:domain:session`, pure JVM (`vndba.jvm.library`). Package `org.vndba.domain.session`, directory `domain/session/src/main/kotlin/org/vndba/domain/session/`. It is added to `settings.gradle.kts` with `include(":domain:session")`.

Build file `domain/session/build.gradle.kts`:
```kotlin
plugins {
    id("vndba.jvm.library")
}

dependencies {
    // `api`: `Account`, `Session` and `SessionRepository` are in the public signatures.
    api(projects.data.session)
    implementation(projects.data.vnlist)
    implementation(projects.data.vndetails)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.koin.core)

    // The tests name `NetworkException`, which no production code of this module does (errata E5 of lot L4).
    testImplementation(projects.core.network)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.koin.test)
    testImplementation(libs.koin.test.junit4)
    testImplementation(libs.mockk)
}
```
File `LogInUseCase.kt`.
```kotlin
class LogInUseCase(
    private val sessionRepository: SessionRepository,
    private val vnListRepository: VnListRepository,
    private val vnDetailsRepository: VnDetailsRepository,
) {
    /**
     * Logs in with the text that the user typed. [rawToken] is trimmed, and the trimmed text is what is sent and
     * stored; a blank text throws `IllegalArgumentException` before any call. Nothing else is checked: VNDB judges the
     * token through `/authinfo`. Any exception of that call propagates and nothing was written. After the verification, and without being cancellable, it clears the list
     * and the details cache when the stored list owner is not the account of the token, then stores the session.
     */
    suspend operator fun invoke(rawToken: String): Account
}
```
File `LogOutUseCase.kt`.
```kotlin
class LogOutUseCase(
    private val sessionRepository: SessionRepository,
    private val vnListRepository: VnListRepository,
    private val vnDetailsRepository: VnDetailsRepository,
) {
    /** Clears the list, then the details cache, then the session, without being cancellable. A failure stops the later steps and propagates. No request is made. */
    suspend operator fun invoke()
}
```
File `SessionDomainModule.kt`.
```kotlin
val sessionDomainModule: Module =
    module {
        includes(sessionDataModule, vnListDataModule, vnDetailsDataModule)
        factoryOf(::LogInUseCase)
        factoryOf(::LogOutUseCase)
    }
```
Guarantees:
1. The app checks neither the length nor the alphabet of a token (Q7).
2. `LogInUseCase` calls, in this order: `fetchAuthInfo(token)`; then `listOwnerId()`; then, only when it differs from `authInfo.id` (a null owner differs), `vnListRepository.clearList()` and `vnDetailsRepository.clearDetailsCache()`; then `saveSession(token, authInfo)`. It returns `Account(authInfo.id, authInfo.username, Permissions(...))` built as `SessionRepository` maps it.
3. `LogOutUseCase` calls `clearList()`, `clearDetailsCache()`, `clearSession()` in this order. The preferences of the user are not touched: no class of L4 reads or writes them (`SEC-6`).
4. Neither use case makes a request to log out: VNDB offers no call that revokes a token, and the token stays valid until the user deletes it in their VNDB profile.

### 6. The Keystore cipher and the wiring in `:app`
Module `:app`. Directory `app/src/main/kotlin/org/vndba/app/`.

File `AndroidKeystoreAead.kt`. `AndroidKeystore` is `com.google.crypto.tink.integration.android.AndroidKeystore`.
```kotlin
/** The [Aead] of the session file: AES-256 in GCM mode with a key that never leaves the Android Keystore. */
class AndroidKeystoreAead : Aead {
    private var cached: Aead? = null

    @Synchronized
    override fun encrypt(plaintext: ByteArray, associatedData: ByteArray?): ByteArray =
        wrapping {
            try {
                aead(createKey = true).encrypt(plaintext, associatedData)
            } catch (_: InvalidKeyException) {
                AndroidKeystore.deleteKey(KEY_ALIAS)
                cached = null
                aead(createKey = true).encrypt(plaintext, associatedData)
            }
        }

    @Synchronized
    override fun decrypt(ciphertext: ByteArray, associatedData: ByteArray?): ByteArray =
        wrapping { aead(createKey = false).decrypt(ciphertext, associatedData) }

    private fun aead(createKey: Boolean): Aead =
        cached ?: run {
            if (createKey && !AndroidKeystore.hasKey(KEY_ALIAS)) AndroidKeystore.generateNewAes256GcmKey(KEY_ALIAS)
            AndroidKeystore.getAead(KEY_ALIAS).also { cached = it }
        }

    /** The message is the class name of the failure only, so no byte of the input reaches a report (`SEC-2`). */
    private inline fun <T> wrapping(block: () -> T): T =
        try {
            block()
        } catch (e: Exception) {
            throw GeneralSecurityException(e.javaClass.simpleName)
        }

    internal companion object {
        const val KEY_ALIAS: String = "vndba_session_key"
    }
}
```
Guarantees:
1. The constructor does nothing. The key is read on the first call, and is created by `encrypt` only: a `decrypt` without a key fails.
2. When the key is no longer valid, `encrypt` replaces it. That loses nothing, because every write encrypts the whole file again.
3. Every failure is a `GeneralSecurityException`, which `AeadSerializer` turns into a `CorruptionException` on a read.
4. The key is in the Android Keystore itself. No Tink keyset exists, and nothing is written in `SharedPreferences`.
5. The two functions are synchronised, so the class is safe to call from concurrent threads.

`:app` wiring.
- `app/build.gradle.kts` gains `implementation(projects.feature.login)`, `implementation(libs.androidx.datastore.tink)` and `testImplementation(projects.domain.session)` (`AppModuleTest` names the Repository and the two use cases), and `testImplementation(libs.mockk)` (`AndroidKeystoreAeadTest`).
- `AppModule.kt`: `appStateModule` gains `single<Aead> { AndroidKeystoreAead() }`; `appModule` includes `loginFeatureModule` after `settingsFeatureModule`.
- `AppNavigator.kt` gains one function:
```kotlin
/** Like [navigate], but a key that is already on top of the stack of the current destination is not pushed again. */
fun navigateOnce(key: NavKey)
```
- `AppShell.kt`: the entry provider becomes
```kotlin
entryProvider<NavKey> {
    vnListEntries(onOpenLogin = { navigator.navigateOnce(LoginKey) })
    searchEntries()
    exploreEntries()
    settingsEntries(onOpenLogin = { navigator.navigateOnce(LoginKey) })
    loginEntries(onBack = { navigator.goBack() })
    debugEntries(navigator)
}
```
- `settings.gradle.kts` gains `include(":feature:login")` after `include(":feature:settings")`, `include(":domain:session")` after `include(":domain:designsystem")` and `include(":domain:web")` after `include(":domain:session")`.

Guarantees:
1. `navigateOnce(key)` does nothing when `key` equals the last key of the stack of `state.topLevelKey`; otherwise it behaves as `navigate(key)`. `navigate` is unchanged.
2. `LoginKey` is pushed on the stack of the destination that is current, so Back returns to My VN list or to Settings, whichever opened it, and the bottom bar or rail stays visible.
3. `AppViewModel` is unchanged: no reaction reads the session at startup (ADR 0020, `PROD-7`).

### 7. The custom tab: `:domain:web`
New module `:domain:web`, an Android library without Compose (`vndba.android.library` only), namespace `org.vndba.domain.web`. File `domain/web/src/main/kotlin/org/vndba/domain/web/CustomTab.kt`, package `org.vndba.domain.web`.
```kotlin
/** Opens [link], an `https` address, in a custom tab (`SEC-12`). The receiver is the context of an Activity. */
fun Context.openCustomTab(link: String)
```
Build file `domain/web/build.gradle.kts`:
```kotlin
plugins {
    id("vndba.android.library")
}

android {
    namespace = "org.vndba.domain.web"
}

dependencies {
    implementation(libs.androidx.browser)
    implementation(libs.androidx.core.ktx)
}
```

Guarantees:
1. The function builds `CustomTabsIntent.Builder().build()` and calls `launchUrl(this, link.toUri().normalizeScheme())`.
2. It opens an address only when its scheme is `https`, in any case; any other value is ignored, so that no `file`, `content` or `intent` address can be opened.
3. When no browser can handle the intent (`ActivityNotFoundException`), nothing happens and nothing is reported.
4. The module does not depend on Compose and has no Koin module. A composable reads `val context = LocalContext.current` and calls `context.openCustomTab(link)` in a callback: `LoginRoute` passes `onCreateToken = { context.openCustomTab(TOKEN_PAGE_URL) }` to `LoginScreen`.

### 8. The login feature: `:feature:login`
New module `:feature:login`, an Android library (`vndba.android.library`, `vndba.compose`, `libs.plugins.kotlin.serialization`), namespace `org.vndba.feature.login`. Package `org.vndba.feature.login`, directory `feature/login/src/main/kotlin/org/vndba/feature/login/`.

Build file `feature/login/build.gradle.kts` `dependencies`:
```kotlin
implementation(projects.domain.designsystem)
implementation(projects.domain.session)
implementation(projects.domain.web)
implementation(projects.data.session)
implementation(projects.core.common)
implementation(projects.core.logging)
implementation(projects.core.network)

implementation(libs.androidx.navigation3.runtime)
implementation(libs.kotlinx.coroutines.core)
implementation(libs.kotlinx.serialization.json)
implementation(libs.androidx.lifecycle.viewmodel.compose)
implementation(libs.androidx.lifecycle.runtime.compose)
implementation(libs.koin.core)
implementation(libs.koin.core.viewmodel)
implementation(libs.koin.compose.viewmodel)

testImplementation(libs.kotlinx.coroutines.test)
testImplementation(libs.koin.test)
testImplementation(libs.koin.test.junit4)
testImplementation(libs.mockk)
```
File `LoginKey.kt` and `LoginEntries.kt`.
```kotlin
@Serializable
data object LoginKey : NavKey

/** The navigation entry of the feature (`ARCH-NAV-11`). [onBack] is the callback of the up arrow; `:app` implements it. */
fun EntryProviderScope<NavKey>.loginEntries(onBack: () -> Unit)
```
File `LoginUiState.kt`.
```kotlin
enum class LoginStatus { Loading, NotConnected, Connected, Expired }

enum class LoginOperation { Idle, Checking, ConfirmingLogout, LoggingOut }

enum class LoginFailure { Rejected, Offline, RateLimited, Server, Unexpected, LogOutFailed }

/** The token is never a property of this class (`ARCH-STATE-4`). */
data class LoginUiState(
    val status: LoginStatus,
    val username: String,
    val userId: String,
    val canReadList: Boolean,
    val canEditList: Boolean,
    val tokenVisible: Boolean,
    /** The field is not blank and no operation runs. */
    val canLogIn: Boolean,
    val operation: LoginOperation,
    val failure: LoginFailure?,
) {
    companion object {
        val Loading: LoginUiState =
            LoginUiState(
                status = LoginStatus.Loading,
                username = "",
                userId = "",
                canReadList = false,
                canEditList = false,
                tokenVisible = false,
                canLogIn = false,
                operation = LoginOperation.Idle,
                failure = null,
            )
    }
}
```
File `LoginViewModel.kt`.
```kotlin
class LoginViewModel(
    sessionRepository: SessionRepository,
    private val logIn: LogInUseCase,
    private val logOut: LogOutUseCase,
    private val errorReporter: ErrorReporter,
    private val dispatchers: AppDispatchers,
) : ViewModel() {
    /** The state of the field (`ARCH-STATE-3`, `ARCH-STATE-4`): public, read by the Route, edited by the field itself. It is never saved and never logged. */
    val token: StateFlow<TextFieldState>

    val uiState: StateFlow<LoginUiState>

    fun onToggleTokenVisible()
    fun onLogIn()
    fun onLogOutRequested()
    fun onLogOutConfirmed()
    fun onLogOutDismissed()
}
```
File `LoginRoute.kt` and `LoginScreen.kt`.
```kotlin
internal const val TOKEN_PAGE_URL: String = "https://vndb.org/u/tokens"

@Composable
fun LoginRoute(onBack: () -> Unit, modifier: Modifier = Modifier)

@Composable
fun LoginScreen(
    uiState: LoginUiState,
    token: TextFieldState,
    onToggleTokenVisible: () -> Unit,
    onLogIn: () -> Unit,
    onCreateToken: () -> Unit,
    onLogOutRequested: () -> Unit,
    onLogOutConfirmed: () -> Unit,
    onLogOutDismissed: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
)
```
File `LoginFeatureModule.kt`.
```kotlin
val loginFeatureModule: Module =
    module {
        includes(sessionDomainModule)
        viewModelOf(::LoginViewModel)
    }
```
The strings are in `feature/login/src/main/res/values/strings.xml`; their keys and texts are listed in [behaviour](behaviour.md#the-strings-of-the-login-feature).

Guarantees:
1. `LoginUiState` holds no token, and `LoginViewModel` does not use `SavedStateHandle`: the token text is lost with the process and is never written anywhere (`SEC-2`).
2. The ViewModel has one private `MutableStateFlow` per datum (`tokenVisible`, `operation`, `failure`), the public `token`, and `uiState` built by `combine` of exactly five flows (the session, a `snapshotFlow` that says whether the text of `token` is not blank, `tokenVisible`, `operation`, `failure`), then `flowOn(dispatchers.io)`, then `stateIn(viewModelScope + exceptionHandler, SharingStarted.WhileSubscribed(5_000), LoginUiState.Loading)`. The `exceptionHandler` is `errorReportingExceptionHandler(errorReporter, CoroutineScope(viewModelScope.coroutineContext + dispatchers.io))`, as in `AppViewModel`.
3. `LoginScreen` has no ViewModel parameter, and `koinViewModel` is called in `LoginRoute` only (`ARCH-STATE-9`, `ARCH-STATE-10`).

### 9. The Settings hub: `:feature:settings`
Module `:feature:settings`. Directory `feature/settings/src/main/kotlin/org/vndba/feature/settings/`. The build file gains `implementation(projects.data.session)`, `implementation(projects.core.common)`, `implementation(projects.core.logging)`, `testImplementation(libs.koin.test)`, `testImplementation(libs.koin.test.junit4)` and `testImplementation(libs.mockk)`.
```kotlin
/** Entries: the destination receives the callback that opens the Login screen. */
fun EntryProviderScope<NavKey>.settingsEntries(onOpenLogin: () -> Unit)

enum class AccountRowStatus { Loading, NotConnected, Connected, LimitedAccess, Expired }

data class SettingsUiState(
    val accountStatus: AccountRowStatus,
    val username: String,
)

class SettingsViewModel(
    sessionRepository: SessionRepository,
    errorReporter: ErrorReporter,
    dispatchers: AppDispatchers,
) : ViewModel() {
    val uiState: StateFlow<SettingsUiState>
}

@Composable
fun SettingsRoute(onOpenLogin: () -> Unit, modifier: Modifier = Modifier)

@Composable
fun SettingsScreen(uiState: SettingsUiState, onOpenLogin: () -> Unit, modifier: Modifier = Modifier)
```
`SettingsFeatureModule.kt`: `module { includes(sessionDataModule); viewModelOf(::SettingsViewModel) }`. The initial value of `uiState` is `SettingsUiState(AccountRowStatus.Loading, "")`, and `uiState` is built with `map`, `flowOn(dispatchers.io)` and `stateIn(viewModelScope + exceptionHandler, SharingStarted.WhileSubscribed(5_000), initialValue)`.

Guarantees:
1. `SettingsUiState` is a data class (architecture test 9). The strings `settings_empty_title` and `settings_empty_message` are deleted; the Settings screen no longer shows an empty state.
2. The screen holds no preference and no other row: the rows of the Preferences belong to lot L6.

### 10. My VN list: `:feature:vnlist`
Module `:feature:vnlist`. Directory `feature/vnlist/src/main/kotlin/org/vndba/feature/vnlist/`. The build file gains `implementation(projects.data.session)`, `implementation(projects.core.common)`, `implementation(projects.core.logging)`, `testImplementation(libs.koin.test)`, `testImplementation(libs.koin.test.junit4)` and `testImplementation(libs.mockk)`.
```kotlin
enum class VnListUiState { Loading, NotConnected, TokenRejected, Empty }

fun EntryProviderScope<NavKey>.vnListEntries(onOpenLogin: () -> Unit)

class VnListViewModel(
    sessionRepository: SessionRepository,
    errorReporter: ErrorReporter,
    dispatchers: AppDispatchers,
) : ViewModel() {
    val uiState: StateFlow<VnListUiState>
}

@Composable
fun VnListRoute(onOpenLogin: () -> Unit, modifier: Modifier = Modifier)

@Composable
fun VnListScreen(uiState: VnListUiState, onOpenLogin: () -> Unit, modifier: Modifier = Modifier)
```
`VnListFeatureModule.kt`: `module { includes(sessionDataModule); viewModelOf(::VnListViewModel) }`. The initial value of `uiState` is `VnListUiState.Loading`.

Guarantees:
1. `Empty` stays the state of a connected user, with the texts of lot L1, until lot L7 replaces it by the real list.
2. `VnListDetailPlaceholder` and the list-detail entry are unchanged.

### 11. The catalog and the dependency table
`gradle/libs.versions.toml` gains, each version with the URL of its release notes on the line above it (`DEPS-10`):
```toml
# https://developer.android.com/jetpack/androidx/releases/datastore
datastore = "1.3.0"
# https://developer.android.com/jetpack/androidx/releases/browser
browser = "1.10.0"
# https://developer.android.com/jetpack/androidx/releases/core
coreKtx = "1.20.0"
# https://github.com/mockk/mockk/releases/tag/1.14.13
mockk = "1.14.13"
```
and in `[libraries]`:
```toml
androidx-datastore-preferences = { module = "androidx.datastore:datastore-preferences", version.ref = "datastore" }
androidx-datastore-tink = { module = "androidx.datastore:datastore-tink", version.ref = "datastore" }
androidx-browser = { module = "androidx.browser:browser", version.ref = "browser" }
androidx-core-ktx = { module = "androidx.core:core-ktx", version.ref = "coreKtx" }
mockk = { module = "io.mockk:mockk", version.ref = "mockk" }
```
No other library is added. Tink comes transitively with `datastore-tink` (`tink` in `:data:session`, `tink-android` 1.20.0 in `:app`) and is not declared in the catalog.

### 12. The two icons of the token field in `:domain:designsystem`
Module `:domain:designsystem`, file `domain/designsystem/src/main/kotlin/org/vndba/domain/designsystem/icons/AppIcon.kt`. The enum gains two entries after `Offline`:
```kotlin
Visibility(R.drawable.ds_ic_visibility),
VisibilityOff(R.drawable.ds_ic_visibility_off),
```
The drawables `ds_ic_visibility.xml` and `ds_ic_visibility_off.xml`, in `domain/designsystem/src/main/res/drawable/`, are the Material Symbols `visibility` and `visibility_off`, in the style of the existing icons. The owner agreed to the two icons in the review of the pull request 180.

## Invariants
| ID | Invariant (always true) | Tested by |
|---|---|---|
| L4-I1 | Reading the session is cheap: with no file the `Aead` is never called, and with a stored session every read after the first one decrypts nothing until the next write | `SessionRepositoryTest.readsWithoutAWriteDecryptTheFileOnce` in [tests](tests.md#tests) |
| L4-I2 | After `saveSession`, the bytes of `session.preferences_pb` do not contain the token or a key name in clear, and the file exists in the directory that `AppInfo.dataStoreDirectory` names | `SessionDataStoreDataSourceTest.theFileNeverHoldsTheTokenInClear` and `SessionKoinControlTest` in [tests](tests.md#tests) |
| L4-I3 | `save` writes the six keys in one step: a reader never sees a token without its account, and an encryption failure leaves the file unchanged | `SessionDataStoreDataSourceTest.aFailingEncryptionLeavesTheFileUnchanged` in [tests](tests.md#tests) |
| L4-I4 | `withToken` throws `SessionException.NotConnected` with no session and `SessionException.Expired` with an expired session, and the block is not called in either case | `SessionRepositoryTest.withTokenRefusesWithoutAUsableSession` in [tests](tests.md#tests) |
| L4-I5 | A `NetworkException.Unauthorized` thrown by the block expires the stored session and is rethrown as the same instance; any other exception, and a cancellation, leave the state unchanged | `SessionRepositoryTest.anUnauthorizedBlockExpiresTheSession` in [tests](tests.md#tests) |
| L4-I6 | A 401 that belongs to an older token never expires a session that was saved afterwards with another token | `SessionRepositoryTest.aStale401DoesNotExpireANewerSession` in [tests](tests.md#tests) |
| L4-I7 | When the file cannot be decrypted, the session is `NotConnected`, `withToken` throws `NotConnected`, `listOwnerId()` is null, the failure is reported once, and a later `saveSession` works | `SessionRepositoryTest.aFileOfAnotherKeyIsReplacedAndReportedOnce` in [tests](tests.md#tests) |
| L4-I8 | `clearSession` removes every key, `list_owner_id` included, and `session` then emits `NotConnected` | `SessionRepositoryTest.clearSessionRemovesEveryKey` in [tests](tests.md#tests) |
| L4-I9 | Only `listread` and `listwrite` are stored, and the permissions of `Session` come from them | `SessionRepositoryTest.onlyTheKnownPermissionsAreStored` in [tests](tests.md#tests) |
| L4-I10 | A corrupted file reads as `NotConnected`, is reported once, and a later `saveSession` works | `SessionDataStoreDataSourceTest.aCorruptedFileReadsAsNotConnectedAndIsReportedOnce` in [tests](tests.md#tests) |
| L4-I11 | A login is possible for every text that is not blank, whatever its length and its characters | `LoginViewModelTest.anyTextThatIsNotBlankCanBeSent` in [tests](tests.md#tests) |
| L4-I12 | `LogInUseCase` verifies first, writes nothing when the verification throws, clears the list and the details cache before saving when the stored owner is not the new account (a null owner included), and keeps them when it is | `LogInUseCaseTest` in [tests](tests.md#tests) |
| L4-I13 | `LogInUseCase` sends and stores the trimmed text, and refuses a blank one before any call | `LogInUseCaseTest.theTokenIsTrimmedAndABlankOneIsRefused` in [tests](tests.md#tests) |
| L4-I14 | `LogOutUseCase` clears the list, then the details cache, then the session; a failure stops the later steps; the three steps finish when the caller is cancelled; no request is made | `LogOutUseCaseTest` in [tests](tests.md#tests) |
| L4-I15 | No `LoginUiState`, no failure and no `toString` of a state or of an exception of L4 holds the token, and the field text is cleared after a successful login | `LoginViewModelTest.theTokenNeverLeavesTheTextFlow` in [tests](tests.md#tests) |
| L4-I16 | Each exception of the login maps to exactly one `LoginFailure` (table in [behaviour](behaviour.md#specification)); an `ExpectedFailure` is never reported and any other exception is reported once | `LoginViewModelTest.everyFailureMapsToOneState` in [tests](tests.md#tests) |
| L4-I17 | One operation runs at a time, a login needs a text that is not blank, and a logout runs only after the confirmation | `LoginViewModelTest.oneOperationRunsAtATime` in [tests](tests.md#tests) |
| L4-I18 | `LoginUiState` follows the session: the status, the account fields and the two permission flags are those of `Session`, and the initial state is `LoginUiState.Loading` | `LoginViewModelTest.theStateFollowsTheSession` in [tests](tests.md#tests) |
| L4-I19 | The account row of Settings follows the session as the table of [behaviour](behaviour.md#states) says, and the initial state is `Loading` | `SettingsViewModelTest.theAccountRowFollowsTheSession` in [tests](tests.md#tests) |
| L4-I20 | `VnListUiState` follows the session as the table of [behaviour](behaviour.md#states) says, and the initial state is `Loading` | `VnListViewModelTest.theStateFollowsTheSession` in [tests](tests.md#tests) |
| L4-I21 | `navigateOnce` pushes a key once, and Back from `LoginKey` returns to the screen that opened it, on each of the two stacks | `AppNavigatorTest.navigateOnceDoesNotPushTheSameKeyTwice` in [tests](tests.md#tests) |
| L4-I22 | The whole graph of `appModule` resolves the session classes, the two use cases and the three ViewModels, and creating it does no disk access and no Keystore access | `AppModuleTest.theSessionGraphResolvesWithoutTouchingTheDisk` and `SessionKoinControlTest` in [tests](tests.md#tests) |
| L4-I23 | The module graph and the source rules hold for the three new modules, and the three ViewModels follow ARCH-STATE-4, ARCH-STATE-18 and ARCH-STATE-19 | `ArchitectureTest` and `checkModuleGraph` in [tests](tests.md#tests) |
| L4-I24 | A file whose bytes were altered is never read as a session: it is handled as a corrupted file | `SessionDataStoreDataSourceTest.anAlteredFileReadsAsNothingStored` in [tests](tests.md#tests) |
| L4-I25 | With the real API, the account and the permissions of `/authinfo` are stored and read back, `withToken` hands the same token out, and an unknown token expires the session | `SessionContractTest` in [tests](tests.md#tests) |
| L4-I26 | A token with `listread` or `listwrite` missing is accepted, and the Login screen shows one warning per missing permission, `listread` first | `LoginViewModelTest.aTokenWithoutPermissionsIsAccepted` and the acceptance criterion 9 in [tests](tests.md#tests) |
| L4-I27 | A token that an HTTP header cannot carry gives `NetworkException.Unauthorized` without a request and without a report, and no message holds it | `SessionRemoteDataSourceTest.aTokenThatAHeaderCannotCarryIsRefusedWithoutARequest` and `VndbAuthTest` in [tests](tests.md#tests) |
