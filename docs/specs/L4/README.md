# Lot L4 - Login and session
Purpose: build the session of VNDBA (the token entered by the user, checked with `/authinfo`, stored encrypted on the device, read by the later lots through one function, and erased at logout) and the two screens that show it, so that the synchronisation lot and the editing lot never make a decision about the token, the permissions or a `401`.
Status: draft, last reviewed 2026-12-21

## Identification
- Needs: L1, L2 and L3 (the Settings hub of L1 is replaced here, so L6 is no longer a prerequisite). Base: `v5`.
- Consumes: the module graph, the shells of `:feature:settings` and `:feature:vnlist`, the design system of L1; `SessionRepository.fetchAuthInfo`, `AuthInfo` and the client with its `NetworkException` of L2; `VnListRepository.clearList()` and `VnDetailsRepository.clearDetailsCache()` of L3; the three contracts of LA (`AppDispatchers`, `ErrorReporter`, `AppInfo`). The table is in [contracts](contracts.md#consumes).
- Exposes: the models `Permissions`, `Account` and `Session`, `SessionRepository.session` and `SessionRepository.withToken`, `VndbAuth.Token.isSendable`, `LogInUseCase` and `LogOutUseCase`, `AppInfo.dataStoreDirectory`, `Context.openCustomTab`, the Login destination `LoginKey` with `loginEntries`, and the two states of Settings and My VN list. The signatures are in [contracts](contracts.md#exposes).
- Risk: high, the token is a secret that has to stay out of every file, log and report, and a wrong rule on a `401` or on an account switch reaches L5 and L10. The 27 invariants, the test that reads the DataStore file and the three acceptance criteria that read the file on the emulator are the answer.

## Scope
In, in order:
1. Documents: ADR 0025 and the amended rules of security, data layer, modules, dependencies, testing, roadmap, navigation and API (step 1).
2. The catalog entries `datastore` (two libraries) and `mockk`, and `AppInfo.dataStoreDirectory` (step 2).
3. `:data:session`: the models, the exceptions, the encrypted DataStore file with its six keys (step 3).
4. `:data:session`: the Repository with `session`, `saveSession`, `clearSession` and `withToken`, the refusal of a token that an HTTP header cannot carry (with `:support:vndbclient`), and the Koin module (step 4).
5. `:domain:session`, a new pure JVM module: `LogInUseCase`, `LogOutUseCase` (step 5).
6. `:app`, `:domain:web` (a new Android module) and `:domain:designsystem`: the `Aead` of the Android Keystore and its binding, `openCustomTab` with the catalog entry `browser`, and the two icons of the token field (step 6).
7. `:feature:login`, a new module: the Login screen, its ViewModel, its strings and its seven previews (step 7).
8. `:feature:settings` and `:feature:vnlist`: the account row and the "not logged in" and "token rejected" states; `:app`: the Login destination and `navigateOnce` (step 8).
9. The closing of the lot: the gates, the emulator criteria and the two measurements (step 9).
10. Six instrumented Compose tests in `:app` and a blocking CI job that runs them (step 10).

Out:
- Fetching the list after a login, the synchronisation of a token without `listread`, and a second call to `/authinfo` after the first synchronisation: lot L5. L4 gives it `SessionRepository.withToken` and the `Permissions` it needs.
- The banner above the list when the session is expired or limited, and the content of My VN list for a connected user: lot L7.
- The panel that edits a list entry, and the use of `Permissions.listWrite` to disable its controls: lot L10.
- The Preferences rows of Settings (language of titles, theme, telemetry and the others): lot L6.
- Any reaction at startup: `AppViewModel` is unchanged (ADR 0025). The session flow is read by the screens that show it, and nothing starts work because a session exists.
- A migration of an earlier session format: none exists, 5.0.0 is a rewrite and nothing of earlier versions is reused.

## Modules touched
| Module | Change | Edges (all checked against `ARCH-DEP-1`) |
|---|---|---|
| `:core:info` | `AppInfo.dataStoreDirectory` | none |
| `:data:session` | models, `SessionException`, the encrypted DataStore source, `SessionRepository` (extended), `sessionDataModule`, tests | adds `:core:common`, `:core:info`, `:core:logging` and `:core:network` (`:data -> :core`); keeps `:support:vndbclient` and `:support:vndbmodel`; adds `libs.androidx.datastore.preferences` and `libs.androidx.datastore.tink`; stays a pure JVM module |
| `:support:vndbclient` | `VndbAuth.Token.isSendable`, and the constructor check of `VndbAuth.Token` that uses it | none |
| `:domain:session` (new) | `LogInUseCase`, `LogOutUseCase`, `sessionDomainModule`, tests | `api(projects.data.session)`, `implementation(projects.data.vnlist)`, `implementation(projects.data.vndetails)` (`:domain -> :data`); for its tests only, `testImplementation(projects.core.network)` (`:domain -> :core`); no `:support`, no `:feature`; pure JVM |
| `:domain:web` (new) | `Context.openCustomTab` | none; an Android library without Compose; `libs.androidx.browser` and `libs.androidx.core.ktx` |
| `:domain:designsystem` | the icons `AppIcon.Visibility` and `AppIcon.VisibilityOff` | none |
| `:feature:login` (new) | `LoginKey`, `loginEntries`, `LoginViewModel`, `LoginRoute`, `LoginScreen`, `loginFeatureModule`, strings, previews, tests | `:feature -> :domain:designsystem`, `:domain:session`, `:domain:web`, `:data:session`, `:core:common`, `:core:logging`, `:core:network`; no other `:feature` |
| `:feature:settings` | the account row, `SettingsUiState`, `SettingsViewModel`, `settingsEntries(onOpenLogin)` | adds `:data:session`, `:core:common`, `:core:logging`; no other feature |
| `:feature:vnlist` | `VnListUiState` with `NotConnected` and `TokenRejected`, `VnListViewModel`, `vnListEntries(onOpenLogin)` | adds `:data:session`, `:core:common`, `:core:logging`; no other feature |
| `:app` | `AndroidKeystoreAead`, the binding of `Aead`, `loginFeatureModule` in `appModule`, `navigateOnce`, the entries of `AppShell`, `AndroidAppInfo.dataStoreDirectory`, tests | adds `:feature:login` (`:app -> :feature`) and, for its tests only, `:domain:session` (`:app -> :domain`); adds `libs.androidx.datastore.tink`; keeps its other edges. Step 10: `src/androidTest`, with `:data:session` and `libs.okhttp` for these tests only |
| `gradle/libs.versions.toml`, `settings.gradle.kts` | the entries `datastore`, `browser`, `coreKtx`, `mockk` and their libraries; the includes of `:feature:login`, `:domain:session` and `:domain:web` | none |

Any other module or library: stop.

## Rules applied
- Architecture and modules: `ARCH-DEP-1`, `ARCH-MOD-8`, `ARCH-MOD-9`, `ARCH-MOD-10`, `ARCH-MOD-12`, `ARCH-NAV-1`, `ARCH-NAV-8`, `ARCH-NAV-10`, `ARCH-NAV-11`. Owners: [dependency rules](../../architecture/dependency-rules.md), [modules](../../architecture/modules.md), [navigation and adaptive](../../architecture/navigation-and-adaptive.md).
- State and ViewModels: `ARCH-STATE-3`, `ARCH-STATE-4`, `ARCH-STATE-5`, `ARCH-STATE-6`, `ARCH-STATE-9`, `ARCH-STATE-10`, `ARCH-STATE-12`, `ARCH-STATE-18`, `ARCH-STATE-19`, `ARCH-STATE-20`. Owner: [state and ViewModels](../../architecture/state-and-viewmodels.md).
- Security and product: `SEC-1`, `SEC-2`, `SEC-4`, `SEC-5`, `SEC-6`, `SEC-8`, `SEC-12`, `PROD-5`, `PROD-7`. Step 1 amends `SEC-1`, `SEC-5` and `SEC-6`. Owners: [security and privacy](../../architecture/security-and-privacy.md), [overview](../../product/overview.md).
- UI: `UI-1`, `UI-7`, `UI-9`. Owner: [UI principles](../../product/ui-principles.md).
- Libraries and build: `DEPS-5`, `DEPS-10`. Owner: [dependencies](../../architecture/dependencies.md).
- API: `API-CLI-12`, `API-PIT-33`. Owners: [client rules](../../api/client-rules.md), [pitfalls](../../api/pitfalls.md).
- Tests and quality: `TEST-3`, `TEST-8`, `TEST-10`, `TEST-11`, `QUAL-2`, `QUAL-6`, `QUAL-9`, `SPEC-14`. Step 1 creates TEST-12, which the lot then applies. Owners: [testing](../../process/testing.md), [quality gates](../../architecture/quality-gates.md), [writing specs](../../process/writing-specs.md).

## Questions answered
| ID | Question | Answer (final) | Decided by |
|---|---|---|---|
| Q1 | Does L4 ship a Settings hub, or wait for L6? | L4 ships a minimal Settings hub with one row, "VNDB account", which opens the Login screen. The hub holds nothing about preferences: the Preferences rows belong to L6. The roadmap "Needs" of L4 becomes L1, L2, L3 | owner, 2026-12-21 |
| Q2 | Is a token without `listread` or without `listwrite` accepted? | Yes. The Login screen shows one warning card per missing permission, `listread` first, that tells the user to enable the permission on VNDB to unlock the matching features. A token without `listread` still shows the public information of the user. `Permissions.listRead` and `Permissions.listWrite` are stored as given by `/authinfo` | owner, 2026-12-21 |
| Q3 | What does a `401` during a session do? | The session becomes `Expired`: the account stays shown, the local data is kept, and the user logs in again with a new token. Only the `401` of the token that was handed out counts (a late `401` of a replaced token changes nothing) | owner, 2026-12-21 |
| Q4 | Does logout also clear the details cache? | Yes. Logout calls `clearList()`, then `clearDetailsCache()`, then erases the token. The open point "Deferred to L4" of the L3 README is answered by erratum E9 of L3 | owner, 2026-12-21 |
| Q5 | Does the Login screen help the user to find the token page? | Yes: a button "Create a token on VNDB" opens `https://vndb.org/u/tokens` in a custom tab (`SEC-12`) | owner, 2026-12-21 |
| Q6 | Is the token encrypted by code of the project, or by a library? | By a library: `androidx.datastore:datastore-tink`, which encrypts the whole DataStore file with an `Aead` of Tink. The key stays in the Android Keystore. The library is approved (`DEPS-5`) and step 1 amends `SEC-1` | owner, 2026-12-22 |
| Q7 | Does the app check the format of a token (length, alphabet)? | No: the text must not be blank and is trimmed before it is sent. VNDB is the only judge of a token | owner, 2026-12-22 |
| Q8 | Do Robolectric or instrumented tests join the journeys, which CI does not run? | Instrumented Compose tests, specified as a last step of L4 and written in a new pull request | owner, 2026-12-23 |

### Architect decisions
The owner validates these by merging the pull request that holds this specification. Each is written as final in the other files.
| Decision | Value | Where |
|---|---|---|
| New modules | `:domain:session` (pure JVM), `:domain:web` (Android, without Compose; asked by the owner in the review of the pull request 180) and `:feature:login`; Settings and My VN list keep their modules and gain a dependency on `:data:session` | [contracts](contracts.md#5-use-cases-of-domainsession), [contracts](contracts.md#7-the-custom-tab-domainweb), [contracts](contracts.md#8-the-login-feature-featurelogin) |
| Storage | one DataStore file, `files/datastore/session.preferences_pb`, with the six keys `token`, `user_id`, `username`, `permissions`, `expired`, `list_owner_id`; the whole file is encrypted; a file that is corrupt or cannot be decrypted is replaced by an empty one, reported once, and the user is logged out | [contracts](contracts.md#3-the-datastore-source-of-datasession), `L4-I2`, `L4-I10` |
| Where the files live | `AppInfo.dataStoreDirectory`, set to `File(context.filesDir, "datastore")` by `AndroidAppInfo`; no `Context` in `:data:session` | [contracts](contracts.md#1-where-the-files-of-the-app-live-coreinfo-and-app) |
| Cipher | `:data:session` receives a Tink `Aead` and gives it to the `AeadSerializer` of `datastore-tink`; the only production implementation, `AndroidKeystoreAead` (AES-GCM, 256-bit key, alias `vndba_session_key`), is in `:app`, so the module stays pure JVM and tests use a software `Aead`. The key is in the Keystore itself: no Tink keyset is written in `SharedPreferences` | [contracts](contracts.md#6-the-keystore-cipher-and-the-wiring-in-app), `L4-I24` |
| Reading the token | one function, `SessionRepository.withToken(block)`, confirmed by the owner in the review of the pull request 180: it hands the token out and turns a `401` into `Expired` in one place; the `session` flow never exposes the token | [contracts](contracts.md#4-the-repository-and-the-koin-module-of-datasession), [behaviour](behaviour.md#reading-the-session-withtoken), `L4-I1`, `L4-I7` |
| Stale `401` | the comparison is on the token that was handed out: `markExpired(ifToken)` changes nothing when another token has been stored since | `L4-I6` |
| List owner | `list_owner_id` records whose list is on the device; a login with another account (a missing owner counts as another) first clears the list and the details cache; logout keeps the key | [behaviour](behaviour.md#login), `L4-I12` |
| Logout | local only, in `NonCancellable`: list, details cache, then the token last; a failure stops the later steps, the screen shows the text of `LogOutFailed`, and the user is still logged in | [behaviour](behaviour.md#logout), `L4-I14` |
| Startup | no reaction: `AppViewModel` is unchanged, and creating the graph of `appModule` does no disk or Keystore access | [behaviour](behaviour.md#startup), `L4-I22` |
| Token that cannot be sent | a text with a character that an HTTP header cannot carry (a line break in the middle, for example) is refused as a `401` is, without a request and without a report; this is a rule of the transport, not a format of the token | [contracts](contracts.md#4-the-repository-and-the-koin-module-of-datasession), `L4-I27` |
| Navigation | `LoginKey` is a destination without list-detail metadata, pushed once by `AppNavigator.navigateOnce`, on the stack of the destination that opened it; after a login the screen stays and shows the account | [contracts](contracts.md#6-the-keystore-cipher-and-the-wiring-in-app) |
| Login screen | one column, at most 640 dp: status card, token field with an eye icon that shows and hides the text, "Create a token on VNDB", "Log in", the warning cards, "Log out" with a confirmation dialog | [behaviour](behaviour.md#the-login-screen) |
| Failure mapping | a rejected token, an offline device, a rate limit, a server error and an unexpected error each have their own `LoginFailure` and their own text; the token never appears in a message | [behaviour](behaviour.md#specification) |
| Mocks | `declareMock` of `koin-test`, with mockk, in a `@Before` function for the Repositories and use cases of other modules, and `mockkStatic` for `AndroidKeystore` of Tink (TEST-12); every other double is a fake | [tests](tests.md#tests) |
| Permissions | only `listread` and `listwrite` are stored, as given by `/authinfo`; a missing one never blocks the login | `L4-I9`, `L4-I26` |
| Settings label | the row is named "VNDB account"; the documents that said "Login" are amended by step 1 | [steps](steps.md#steps) |
| Instrumented tests: libraries | `ui-test-junit4` (BOM), `androidx.test:runner` 1.7.0, `androidx.test.ext:junit` 1.3.0; merging this specification validates them (`DEPS-5`). No Robolectric, no direct Espresso, no `ui-test-manifest`, no orchestrator | [references](references.md#prototypes-and-measurements), P7 |
| Instrumented tests: fake server | an OkHttp interceptor in the client that Koin names `"vndb"`; no socket, no change of production code | [tests](tests.md#tests) |
| Instrumented tests: CI | a workflow of its own, API 26 only (`minSdk`), a required check of `v5` from its first merge (owner, 2026-12-23, `QUAL-10`, errata E12) | [steps](steps.md#steps) |

## Reading order
| Order | File | Read when |
|---|---|---|
| 1 | [README.md](README.md) | always |
| 2 | [contracts.md](contracts.md) | always |
| 3 | [behaviour.md](behaviour.md) | always |
| 4 | [steps.md](steps.md) | always |
| 5 | [tests.md](tests.md) | always |
| 6 | [references.md](references.md) | only when a step or a criterion cites it |
| 7 | [errata.md](errata.md) | before correcting a document, and at the end of the lot |

## Known risks
- The Android Keystore behaves differently from one device or vendor to the next (a key that is lost after a lock screen change, a failure at the first `encrypt`). The reaction is written: a file that cannot be decrypted is replaced by an empty one, is reported once and reads as `NotConnected`, so the user logs in again; the list owner is lost with the file, so that login clears the list and the details cache. An invalid key is replaced by a new one at the next `encrypt`. The JVM tests cannot prove the Keystore: the emulator criteria 6 to 8 do, and a failure there is a stop condition.
- R8 can remove or rename the classes that DataStore preferences or Tink load by reflection. A prototype built with R8 ran on API 26 and API 36 without a keep rule (measured, see [references](references.md#prototypes-and-measurements)). Acceptance criterion 4 installs the release APK and runs the criteria 6 and 7 on it; a failure there is fixed with a keep rule only after the owner has read it.
- mockk loads its Java agent dynamically, and JDK 21 prints a warning for that on every test run (measured, see [references](references.md#prototypes-and-measurements)). The warning is harmless: no JVM argument is added to hide it.
- A token typed in the field stays in the memory of the ViewModel (`LoginViewModel.token`) until the user leaves the screen or logs in; it is never written to `SavedStateHandle`, a file or a log. The field is not restored after the process is killed, and the user types it again.
- Login is reachable from two stacks (Settings and My VN list), so two `LoginKey` entries can exist at once; `navigateOnce` pushes it only when the current stack does not already end with it, and each stack pops it with its own back action.
- The DataStore library is written for Kotlin Multiplatform: its JVM artifact brings `okio` and `atomicfu` into `:data:session`, both transitively, and `datastore-tink` brings `tink` (`tink-android` in `:app`) and `gson` (measured, see [references](references.md#prototypes-and-measurements)). They are not declared in the catalog.
- The design of step 10 was read in the sources and the documentation and has not been run. Its three unproven points are the last lines of this file, each with its fallback. An emulator in CI can also fail for reasons of its own, and the job blocks: such a failure is read in the log, the job is rerun with `gh run rerun`, and the failure is reported to the owner. The check is never removed and no test is skipped to pass.

## Stop conditions
Stop and ask the owner if: a step needs a library that the catalog does not hold; the token appears in a file, a log, a report, a test output or a screenshot; `AppInfo` has an implementation that this specification does not list and that cannot be given a default; the release build removes a class that the DataStore needs and the fix is not a keep rule of a few lines; the criteria 6 to 8 fail on the emulator; a replayed measurement exceeds its alert level; an architecture test forbids an edge that the table "Modules touched" lists; a rule of `AGENTS.md` blocks a step; a physical phone is the only device attached for the emulator criteria.

## Open points
- Deferred to L5: what the synchronisation does for a token without `listread`, and whether the first synchronisation calls `/authinfo` again to refresh the stored permissions. Until then: the permissions are stored at login only, nothing but the Login screen reads them, and no function of L4 calls `/authinfo` after the login.
- Deferred to L7: the banner above the list of My VN list when the session is `Expired` or has no `listread`, and the content of My VN list for a connected user. Until then: a connected user sees the placeholder of lot L1 ("Your list is empty"), and an `Expired` user sees the state `TokenRejected` of [behaviour](behaviour.md#states).
- Deferred to L10: how the editing controls use `Permissions.listWrite`. Until then: the flag is stored, shown on the Login screen as "Edit your list: Allowed" or "Not allowed", and read by nothing else.
- Deferred to L16: the accessibility review of the Login screen (`UI-10`, the order of the focus, the announcement of the failure texts). Until then: each field and button has its visible label, and the failure text is the supporting line of the token field.
- Confirm at implementation: whether the client named `"vndb"` is replaced by `loadKoinModules` after `VndbaApplication` started Koin (step 10). Rule: `LoginFlowTest` logs in as `alice` in airplane mode. Fallback: a subclass of `AndroidJUnitRunner` in `androidTest` that starts a test `Application` with `appModule` and the fake module.
- Confirm at implementation: whether the deletion of the Keystore key disturbs the `AndroidKeystoreAead` that Koin keeps in the same process (step 10). Rule: the six tests pass with `AndroidKeystoreAeadDeviceTest` run first, then run last. Fallback: the test of the deleted key is removed, the journey `login_recovery` keeps that case, and the owner is told.
- Confirm at implementation: whether the semantics of the token field give its text once the eye icon shows it (step 10). Rule: `assertTextContains(TEST_TOKEN)` passes before `recreate()`. Fallback: the test asserts after `recreate()` that "Log in" is enabled, which needs a text that is not blank.
