# Lot LT - Tests and acceptance
Purpose: list the tests, the edge cases, the acceptance criteria, the measurements and the gates of lot LT.
Status: draft, last reviewed 2026-12-26

## Tests
### Test levels
| Level | Decision | Tests and step, or reason |
|---|---|---|
| Architecture tests | Planned | The existing rules run on the new modules, and the rule 23 is added with its sample (step 4) |
| Guards | Planned | `TelemetryGuardsTest` (step 3, step 4 and step 6), `PostHogTokenRulesTest` (step 5), `checkModuleGraph` and `checkComposeStability` on the new modules (step 6) |
| JVM unit tests | Planned | The masking and the throttle (step 2), PostHog against a local server (step 4), the stores, the flags and the use cases (step 5), the ViewModels (step 6) |
| DAO tests on the JVM | Not planned | The lot has no table. The storage is DataStore, tested on real files by the JVM unit tests |
| Koin tests | Planned | `AppModuleTest` and the negative controls of the two new `:data` modules (step 5), then the Welcome screen (step 6) |
| Contract tests | Not planned | The lot sends no new request to VNDB. The existing contract tests run once in step 5, because `VndbApi` changes (criterion 4). PostHog has no contract test: a test of the CI must not write to a real project, and the recipe of step 7 covers the real service |
| Robolectric tests | Not planned | The instrumented Compose tests run the same screens on a real Android runtime, in blocking CI jobs (owner, Q11) |
| Instrumented Compose tests | Planned | The four tests marked in the list below, on API 37.2 and on API 26 (step 6) |
| Journeys | Planned | `welcome_consent`, and the change of the existing journeys (step 6) |

### Test list
The conventions are those of [testing](../../process/testing.md): JUnit 4, `runTest(UnconfinedTestDispatcher())`, `MainDispatcherRule` for a ViewModel (`TEST-3`), `declareMock` for the Repositories of other modules (`TEST-12`), the class under test from Koin (`TEST-13`). No test asserts on elapsed time (`TEST-11`). A test with random inputs makes 500 draws with `Random(20261226)`.

| Test | File | Verifies | Cites |
|---|---|---|---|
| `PhScrubTest.theCorpusIsMasked` | `core/logging/src/test/kotlin/org/vndba/core/logging/scrub/PhScrubTest.kt` | Every pair of [the corpus](#the-corpus-of-the-masking), kept in `ScrubCorpus.kt` of the same folder | LT-I3 |
| `PhScrubTest.theMaskingIsStable` | the same | For each input of the corpus and for `maxChars` 0, 1, 50, 300, 1000 and -1: a second pass changes nothing, and the length is at most `maxChars` | LT-I3 |
| `PhScrubTest.randomMessagesNeverLeak` | the same | Random words, an e-mail, a VNDB token, a JWT, a URL with credentials and a query, and a JSON object, in a random order and separated by one space: none of the five sensitive values is in the result, and a second pass changes nothing | LT-I3 |
| `PhScrubTest.theUrlsAndThePaths` | the same | The table of [the URLs](#the-urls-of-the-masking), for `maskUrl` and `maskPath` | LT-I3 |
| `PhScrubTest.theListOfExceptions` | the same | Two entries with a `value`, one without, one whose `value` is a number, one that is not a `Map`: only the two texts change, and the input is not modified. null and a text come back as they are | LT-I3 |
| `PhThrottleTest.theLimitOfTheProcess` | `core/logging/src/test/kotlin/org/vndba/core/logging/scrub/PhThrottleTest.kt` | With a maximum of 20, the 20th error passes, the 21st does not, and a fatal one passes before and after. With 0, no non-fatal passes | LT-I10 |
| `PhThrottleTest.theSampleRate` | the same | A rate of 0.5 with `random` at 0.49 and 0.5: true, false. Rates 0.0, -1.0 and `NaN` refuse with `random` 0.0; 1.0 and 2.0 accept with 0.99. A refused error is not counted | LT-I10 |
| `PhThrottleTest.randomSequencesStayWithinTheLimit` | the same | Random fatal or not, rate and maximum fixed for a sequence: the accepted non-fatal errors never exceed the maximum, each fatal passes | LT-I10 |
| `NetworkExceptionTest.theMessagesAreComplete` (changed file) | `core/network/src/test/kotlin/org/vndba/core/network/NetworkExceptionTest.kt` | `Unknown("POST /vn", 418, "text")` gives `Unexpected status 418 for POST /vn: text`. `Malformed` gives `Malformed response from POST /vn: Reason: detail`, and without a detail `Malformed response from POST /vn: Reason` | LT-I6 |
| `VndbApiTest.malformedKeepsTheMessageOfTheDecoder` (was `malformedCarriesNoPartOfTheBody`) | `support/vndbclient/src/test/kotlin/org/vndba/support/vndbclient/VndbApiTest.kt` | The three bodies of the existing test: `cause` is null, `reason` is the class name, `detail` holds `JSON input:`, and `PhScrub.message(message, 300)` does not contain the marker | LT-I3, LT-I6 |
| `PhBeforeSendTest.onlyTheExceptionsPass` | `core/logging-posthog/src/test/kotlin/org/vndba/core/logging/posthog/PhBeforeSendTest.kt` | The events `$exception` and, dropped, `$pageview`, `$feature_flag_called`, `$identify`, and an empty name | LT-I4 |
| `PhBeforeSendTest.aRefusalDropsTheEvent` | the same | The consent is not granted: null, for a fatal event too | LT-I1 |
| `PhBeforeSendTest.theWholeChainOfCausesIsMasked` | the same | Three entries with an e-mail each: three `<email>`, and no `@` in the event | LT-I3 |
| `PhBeforeSendTest.aFailureOfTheSettingsDropsTheEvent` | the same | Settings that throw, then settings that never answer: null both times | LT-I1 |
| `PhBeforeSendTest.aFailureOfTheMaskingStillSendsTheEvent` | the same | A `mask` that throws, three entries with an e-mail: the event is returned, its three values are `<redacted>`, and the types and the frames are unchanged | LT-I3 |
| `PhBeforeSendTest.aFatalErrorIsNotLimited` | the same | A maximum of 0 and a rate of 0.0: the event with `$exception_level` = `fatal` passes, the one with `error` does not | LT-I10 |
| `PostHogStartTest.withoutConsentNothingHappens` | `core/logging-posthog/src/test/kotlin/org/vndba/core/logging/posthog/PostHogStartTest.kt` | `reload()` and `capture()` without consent: the server receives nothing, `ph-queue` does not exist | LT-I1 |
| `PostHogStartTest.aConsentStartsPostHogOnce` | the same | Two `reload()`: one `GET /array/<token>/config` | LT-I1 |
| `PostHogStartTest.aDebugBuildInstallsNoHandler` | the same | With `isDebug` true the default handler of uncaught exceptions is the one of before; with false it is another one, and it is the one of before again after a refusal | LT-I7 |
| `PostHogCaptureTest.anErrorArrivesMasked` | `core/logging-posthog/src/test/kotlin/org/vndba/core/logging/posthog/PostHogCaptureTest.kt` | An exception with a cause and a suppressed one, whose messages hold an e-mail, a VNDB token and `https://api.vndb.org/kana/vn?q=x`, and the cause being a `NetworkException.Unknown` whose body is `{"id":"u1"}`: one `POST /i/v1/analytics/events` whose event is `$exception`, with the given `distinct_id`, the four properties of `PhContext`, no `Token `, no `@` outside the release identifier that PostHog writes in each frame, no `?q=` and no `u1` | LT-I3, LT-I6 |
| `PostHogCaptureTest.onlyExceptionsAreSent` | the same | After a start, a reload of the flags, a capture and a refusal: every event received is named `$exception` | LT-I4 |
| `PostHogCaptureTest.aFailureOfTheSettingsIsSwallowed` | the same | Settings that throw at `isConsentGranted`: `capture` returns | LT-I3 |
| `PostHogCrashTest.aCrashIsStoredThenSentAtTheNextStart` | `core/logging-posthog/src/test/kotlin/org/vndba/core/logging/posthog/PostHogCrashTest.kt` | The server is stopped. The installed handler receives an exception: the handler of before is called once, and one `.event` file exists at that time. A new `PostHogAnalytics` on the same folder, with the server back, sends one event of level `fatal` | LT-I5 |
| `PostHogStopTest.theQueueIsSentBeforeTheStop` | `core/logging-posthog/src/test/kotlin/org/vndba/core/logging/posthog/PostHogStopTest.kt` | Three errors, then a refusal: three events received, the folder does not exist | LT-I2 |
| `PostHogStopTest.aStopAsksAgainWhenItsFlushWasIgnored` | the same | With a `drainTimeout` of 60 s, the server holds the first error while a second one is captured, then the consent is refused, then the server answers: the stop ends within the limit of a wait, and the folder does not exist | LT-I2 |
| `PostHogStopTest.aServerThatFailsDoesNotKeepTheReports` | the same | With a `drainTimeout` of 200 ms and a server that answers 500, then one that is stopped, then one that holds its answer: when `reload()` returns, the folder does not exist | LT-I2 |
| `PostHogStopTest.aNewConsentStartsAgain` | the same | Accept, refuse, accept in one process: the second start sends its `/config`, and an error arrives | LT-I12 |
| `PostHogStopTest.aCancelledStopStillStops` | the same | The caller of `reload()` is cancelled during the wait: the folder is deleted, and a later consent starts PostHog | LT-I2, LT-I12 |
| `PostHogStopTest.aRefusalAtTheStartDeletesTheQueue` | the same | A `.event` file is in the folder and PostHog never started: the file is deleted, nothing is sent | LT-I2 |
| `PostHogStopTest.randomChoicesEndOnTheLastOne` | the same | 50 draws of a sequence of 2 to 6 choices, each followed by a `reload()` in its own coroutine: an error captured after the last `reload()` arrives when the last choice is `Granted`, and does not otherwise | LT-I12 |
| `JsonElementsTest` | `core/common/src/test/kotlin/org/vndba/core/common/JsonElementsTest.kt` | `jsonElementOf`: each kind of value keeps its kind, a `Double` without decimals becomes a whole number when a `Long` can hold it, the lists and the maps are converted in depth | LT-I8 |
| `PostHogFeatureFlagReaderTest.theAnswerOfTheServer` | `core/logging-posthog/src/test/kotlin/org/vndba/core/logging/posthog/PostHogFeatureFlagReaderTest.kt` | One answer with every row of [the conversions](#the-conversions-of-a-flag). Then a 500: `reload()` is false. Before any start: `reload()` is false and a flag is null | LT-I8 |
| `PostHogFeatureFlagReaderTest.readingAFlagSendsNoRequest` | the same | Two `reload()` with reads of present and absent flags between them, then a stop: apart from `/config`, the server received two `/flags/` requests and nothing else | LT-I8 |
| `PreferencesRepositoryTest.everyValueSurvivesARestart`, `PreferencesRepositoryTest.withoutAFileEveryPreferenceHasItsDefault` and `PreferencesRepositoryTest.anUnknownValueReadsAsTheDefaultOfItsPreference` (changed) | `data/preferences/src/test/kotlin/org/vndba/data/preferences/PreferencesRepositoryTest.kt` | The existing cases, with `crashReports`: no file gives `Unknown`, each of the three values is read in the next life, an unknown text gives `Unknown` | LT-I1 |
| `PreferencesRepositoryTest.anUnreadableFileGivesTheDefaultsWithoutAReport` (was `anUnreadableFileGivesTheDefaultsAndIsReported`) | the same | A directory at the path of the file: the defaults, with `Unknown`, nothing reported, and `setCrashReports` throws an `IOException` | LT-I1 |
| `TelemetryIdRepositoryTest.theIdentifierIsCreatedOnce` | `data/telemetry/src/test/kotlin/org/vndba/data/telemetry/TelemetryIdRepositoryTest.kt` | 20 calls at the same time and the next life give the same UUID of version 4. A stored text that is not a UUID is replaced | LT-I9 |
| `TelemetryIdRepositoryTest.anUnreadableFileGivesARandomIdentifier` | the same | A directory at the path: a UUID, no exception, nothing reported | LT-I9 |
| `ConfigValuesTest.theBoundsOfEachFlag` | `data/config/src/test/kotlin/org/vndba/data/config/model/ConfigValuesTest.kt` | The table of [the bounds](#the-bounds-of-the-flags) through `checked()`; a second `checked()` changes nothing | LT-I8, `SPEC-16` |
| `ConfigValuesTest.randomValuesGiveAConfigurationThatIsAccepted` | the same | Random values, null included, for the 22 members: `toRemoteConfig()` never throws, each value is in its bounds, and there is at least one wait per retry | LT-I8 |
| `ConfigRemoteDataSourceTest.eachFlagIsReadWithItsKeyAndItsType` | `data/config/src/test/kotlin/org/vndba/data/config/remote/ConfigRemoteDataSourceTest.kt` | An answer with the exact 22 keys and a different value for each: each member has its value, none is null. A reader that returns false gives null | LT-I8 |
| `VndbClientSettingsMapperTest.theDefaultsAreThoseOfTheClient` | `data/session/src/test/kotlin/org/vndba/data/session/remote/VndbClientSettingsMapperTest.kt` | `RemoteConfig.Default.vndbClient.toSettings()` equals `VndbClientSettings()` | LT-I8, `PREF-1` |
| `VndbClientSettingsMapperTest.eachValueReachesItsMember` | the same | Thirteen values that all differ from the defaults: each is in its member, with its unit | LT-I8 |
| `VndbClientSettingsMapperTest.theProviderReadsTheStoredConfiguration` | the same | The provider that `sessionDataModule` binds, over a stored capacity of 1: `settings().bucketCapacity` is 1. Creating it reads no file | LT-I8, `PROD-7` |
| `RemoteConfigRepositoryTest.theDefaults` | `data/config/src/test/kotlin/org/vndba/data/config/RemoteConfigRepositoryTest.kt` | Without a file, `config` equals a `RemoteConfig` whose 22 values are written in the test | LT-I8, `PREF-1` |
| `RemoteConfigRepositoryTest.aRefreshStoresEachFlagAlone` | the same | Over stored values: a valid flag is stored, one out of its bounds and an absent one take their default. A list keeps its order, and an empty one stays empty. The next life reads the same values | LT-I8 |
| `RemoteConfigRepositoryTest.anUnusableAnswerChangesNothing` | the same | A reader that returns false, then an answer without any of the 22 flags: every stored value stays, and the next `refresh()` asks again. After a success, a third one does not ask | LT-I8 |
| `RemoteConfigRepositoryTest.theListOfWaitsGoesWithTheRetries` | the same | 5 retries with 3 waits: 3 retries and the waits 2, 4 and 8 s. 0 retries with an empty list: kept | LT-I8 |
| `RemoteConfigRepositoryTest.anUnreadableFileGivesTheDefaults` | the same | A directory at the path: the defaults, nothing reported. `refresh()` throws an `IOException`, and asks again at the next call. A corrupted file: the defaults, and one report | LT-I8 |
| `TelemetryKoinControlTest`, `ConfigKoinControlTest` | `src/test/kotlin` of each new `:data` module, at the root of its package | As `PreferencesKoinControlTest`: the module resolves without touching the disk, and fails without `AppInfo` | `PROD-7`, `QUAL-2` |
| `UpdateTrackingWithConsentUseCaseTest.theConsentIsDispatched` | `domain/telemetry/src/test/kotlin/org/vndba/domain/telemetry/UpdateTrackingWithConsentUseCaseTest.kt` | With `true`: `reload()`, then `refresh()`. With `false`: `reload()` only, so neither the configuration nor the identifier changes | LT-I9 |
| `AppTelemetrySettingsTest.eachReadIsNew` | `domain/telemetry/src/test/kotlin/org/vndba/domain/telemetry/AppTelemetrySettingsTest.kt` | `Granted` gives true, `Unknown` and `Denied` false. A change of the consent or of the configuration is read by the next call | LT-I1 |
| `AppErrorReporterTest.aReloadReachesEveryBackend` (changed file) | `app/src/test/kotlin/org/vndba/app/AppErrorReporterTest.kt` | Two backends, debug and release: each gets one `reload()`. In debug, a captured error reaches none | LT-I7 |
| `AppViewModelTest.withoutAChoiceTheWelcomeScreenIsShown` (changed file) | `app/src/test/kotlin/org/vndba/app/AppViewModelTest.kt` | No consent read yet: `Loading`. `Unknown`: `Welcome`, and the use case is not called. `Granted`: `Main`, and one call with `true`. `Denied`: one call with `false`. A change of the theme calls it no second time | LT-I11 |
| `AppViewModelTest.theScreenDoesNotWaitForPostHog` (changed file) | the same | The use case never returns: the state is still `Main` | LT-I11, `PROD-7` |
| `AppViewModelTest.aFailureOfTheUseCaseIsReported` (changed file) | the same | The use case throws: one report, and the state is still `Main` | LT-I11 |
| `AppModuleTest` (changed) | `app/src/test/kotlin/org/vndba/app/AppModuleTest.kt` | `everythingThatTheAppModuleDeclaresResolves` also resolves `WelcomeViewModel`, `UpdateTrackingWithConsentUseCase`, `TelemetrySettings`, `FeatureFlagReader`, `VndbClientSettingsProvider` and one `Analytics`. `theSessionGraphResolvesWithoutTouchingTheDisk` also checks that `noBackupDirectory` does not exist. `theAppModuleVerifies` passes with the `extraTypes` of [steps](steps.md#steps), step 5 | `PROD-7`, `QUAL-2` |
| `VndbApiTest.theClientConnectsAtTheFirstUse` (changed file) | `support/vndbclient/src/test/kotlin/org/vndba/support/vndbclient/VndbApiTest.kt` | Resolving `VndbApi` does not call the provider. 10 requests at the same time call it once. A provider that throws makes the request fail, and the next request calls it again | LT-I8 |
| `VndbClientSettingsTest`, `VndbClientModuleTest` (changed) | the same folder | The existing cases, with the settings given by a provider. `defaultsAreBoundUntilTheRemoteConfigurationExists` becomes `theModuleTakesItsSettingsFromTheProvider`, with a capacity of 1 | LT-I8 |
| `VnListSyncPlanTest` (changed) | `data/vnlist/src/test/kotlin/org/vndba/data/vnlist/VnListSyncPlanTest.kt` | The existing cases, with the ages given: 300 and 86,400, then 60 and 3,600 at the bounds minus 1, equal and plus 1 | `SPEC-16` |
| `SyncVnListUseCaseTest.theAgesComeFromTheRemoteConfiguration` (changed file) | `domain/vnlist/src/test/kotlin/org/vndba/domain/vnlist/SyncVnListUseCaseTest.kt` | A configuration with 60 and 3,600: `sync` receives `VnListSyncAges(60, 3600)` | `SPEC-16` |
| `WelcomeViewModelTest.eachButtonStoresItsChoice` | `feature/welcome/src/test/kotlin/org/vndba/feature/welcome/WelcomeViewModelTest.kt` | "Accept" stores `Granted`, "Decline" stores `Denied`, once each | LT-I1 |
| `WelcomeViewModelTest.theFirstOfTwoTapsWins` | the same | `setCrashReports` is suspended, "Decline" then "Accept": one call, with `Denied`, and `canChoose` is false until it ends | LT-I12 |
| `WelcomeViewModelTest.aFailureCanBeTriedAgain` | the same | `setCrashReports` throws an `IOException`: `SaveFailed`, one report, `canChoose` is true, and a second tap stores the choice. `onMessageShown` clears the message | LT-I1 |
| `WelcomeViewModelTest.theLinkFollowsTheRemoteConfiguration` | the same | The default address first, then the stored one | LT-I8 |
| `PreferencesViewModelTest.theSwitchFollowsTheStoredConsent` (changed file) | `feature/preferences/src/test/kotlin/org/vndba/feature/preferences/PreferencesViewModelTest.kt` | `Granted` is on, `Unknown` and `Denied` are off. `CrashReports(true)` stores `Granted`, `CrashReports(false)` stores `Denied`. A failure shows `SaveFailed` | LT-I12 |
| `LoginViewModelTest.theTokenPageFollowsTheRemoteConfiguration` (changed file) | `feature/login/src/test/kotlin/org/vndba/feature/login/LoginViewModelTest.kt` | The default address, then the stored one | LT-I8 |
| `VnListViewModelTest.theTokenPageFollowsTheRemoteConfiguration` (changed file) | `feature/vnlist/src/test/kotlin/org/vndba/feature/vnlist/VnListViewModelTest.kt` | The same | LT-I8 |
| `PostHogTokenRulesTest` | `build-logic/convention/src/test/kotlin/PostHogTokenRulesTest.kt` | The four rows of [the token of a build](behaviour.md#the-token-of-a-build), a token of 19 characters after `phc_`, an empty text, and a `phx_` key: refused, and no message holds the value | LT-I14, `QUAL-7` |
| `TelemetryGuardsTest` | `app/src/test/kotlin/org/vndba/app/architecture/TelemetryGuardsTest.kt` | [The guards](#the-guards), each with a faulty sample | LT-I13, LT-I14, LT-I15, `QUAL-7` |
| `ArchitectureTest.onlyOneModuleImportsPostHog` (changed file) | `app/src/test/kotlin/org/vndba/app/architecture/ArchitectureTest.kt` | The rule 23: an import that starts with `com.posthog` exists only in the package `org.vndba.core.logging.posthog`. `ArchitectureRulesViolationsTest.aPostHogImportElsewhereFails` is its faulty sample | LT-I13, `QUAL-7` |
| `WelcomeFlowTest.acceptOpensTheAppAndStartsPostHog` | `app/src/androidTest/kotlin/org/vndba/app/WelcomeFlowTest.kt` | At the start, the two buttons are displayed, no tab exists and `FakePostHog.requests` is empty. "Accept": My VN list is shown, the stored consent is `Granted`, and `FakePostHog` receives one request whose path ends with `/config` | LT-I1 |
| `WelcomeFlowTest.declineOpensTheAppAndSendsNothing` | the same | "Decline": My VN list is shown and the consent is `Denied`. After `scenario.recreate()`, My VN list is shown without the Welcome screen. `FakePostHog.requests` is empty | LT-I1 |
| `WelcomeFlowTest.backLeavesTheAppWithoutAChoice` | the same | `onBackPressedDispatcher.onBackPressed()`: the state of the scenario is `CREATED` or `DESTROYED` within `TIMEOUT_MILLIS`, and the stored consent is `Unknown` | LT-I1 |
| `PreferencesFlowTest.theSwitchStartsAndStopsPostHog` (changed file) | `app/src/androidTest/kotlin/org/vndba/app/PreferencesFlowTest.kt` | "Send crash reports" is off. Switched on: `Granted`, and one request `/config`. A file `waiting.event` is then written in the queue folder. Switched off: `Denied`, and `<noBackupFilesDir>/ph-queue` does not exist within `TIMEOUT_MILLIS` | LT-I2, LT-I12 |

The tests of `:core:logging-posthog` share `PostHogTestSupport.kt`, in the same folder: `postHogModule`, then a module with `PostHogOptions(token = "phc_test", host = <the address of a MockWebServer>)`, a `FakeAppInfo` on a temporary folder, `AppDispatchers(io = Dispatchers.IO)`, a `FakeTelemetrySettings` whose five values can change, and `OkHttpClient()` under the name `POSTHOG_OKHTTP_CLIENT`, because the factory refuses clear text. They use `runBlocking`, because PostHog has its own threads. Each test ends with a refusal and a `reload()`, and puts back the default handler of uncaught exceptions. A test that expects an error to arrive waits until it is on the disk before the refusal. A wait is a loop on a condition with a limit of 10 s, which is a limit and not an assertion on time. `/config` is answered with `{}`, except in `PostHogCrashTest` and `PostHogStartTest.aDebugBuildInstallsNoHandler`, where it is `{"errorTracking":{"autocaptureExceptions":true}}`.

The instrumented tests use the real graph:
- `ConsentTestRule.before` loads once per process, as `SessionTestRule` does, a Koin module that puts `OkHttpClient.Builder().addInterceptor(FakePostHog).build()` under the name `POSTHOG_OKHTTP_CLIENT`. Then it calls `FakePostHog.reset()` and stores `initial`. `after` stores `Denied`, calls `reload()` on `ErrorReporter`, then stores `Unknown`.
- `FakePostHog` answers 200 with the body `{}` and the type `application/json` to every request.
- The orders of the rules are `SessionTestRule` 0, `PreferencesTestRule` 1, `ConsentTestRule` 2, `LaunchEffectsRule` 3, the Compose rule 4. `LoginFlowTest`, `SyncFlowTest` and `PreferencesFlowTest` get these orders, and `ConsentTestRule()`. A class without `PreferencesTestRule` skips 1.
- `WelcomeFlowTest` uses `ConsentTestRule(initial = Consent.Unknown)`. The four tests of the lot have `@MinSdkTest`.

### The corpus of the masking
`maxChars` is 300. `ScrubCorpus.kt` holds at least these pairs.

| N | Input | Result |
|---|---|---|
| 1 | an empty text | an empty text |
| 2 | `Failed to connect` | the same |
| 3 | `mail bob@example.org now` | `mail <email> now` |
| 4 | `Authorization: Token tttt-sssss-rrrrr-qqqq-ppppp-ooooo-nnnn` | `Authorization: <redacted>` |
| 5 | `proxy-authorization=Basic abc` | `Authorization: <redacted>` |
| 6 | `bad Token tttt-sssss-rrrrr-qqqq-ppppp-ooooo-nnnn sent` | `bad Token <redacted> sent` |
| 7 | `Bearer abcdefgh` | `Bearer <redacted>` |
| 8 | `Bearer abcdefg` | the same: 7 characters |
| 9 | `password=hunter2&x=1` | `password=<redacted>&x=1` |
| 10 | `api_key=abc` | `api_key=<redacted>` |
| 11 | `jwt eyJhbGciOi.eyJzdWIiOi.c2ln end` | `jwt <redacted> end` |
| 12 | `GET https://api.vndb.org/kana/vn?q=clannad failed` | `GET https://api.vndb.org/kana/vn?<query> failed` |
| 13 | `https://bob:pw@example.org/a` | `https://example.org/a` |
| 14 | `Unexpected JSON token at offset 5 JSON input: {"id":"u1"}` | `Unexpected JSON token at offset 5 JSON input: <redacted>` |
| 15 | `got {"id":"u1"} here` | `got <json>` |
| 16 | `got [[1,2]]` | `got <json>` |
| 17 | `index [3] out of bounds` | the same |
| 18 | `MyEnum does not contain element with name 'secret title'` | `MyEnum does not contain element with name '<redacted>'` |
| 19 | `id 0123456789abcdefghij end` | `id <redacted> end` |
| 20 | `id 0123456789abcdefghi end` | the same: 19 characters |
| 21 | `Unexpected status 418 for POST /vn` | the same |
| 22 | `Unable to resolve host "api.vndb.org"` | the same |
| 23 | `line one` + a line feed + `Authorization: x` + a line feed + `line three` | `line one`, `Authorization: <redacted>`, `line three`, with the line feeds |
| 24 | 301 times `é` | 300 times `é` |
| 25 | 299 spaces, then one emoji of two UTF-16 characters | 299 spaces |
| 26 | `no result for clannad` | the same: an accepted leak |
| 27 | `Unexpected status 418 for POST /vn: {"id":"u1"}` | `Unexpected status 418 for POST /vn: <json>` |
| 28 | `Malformed response from POST /vn: JsonDecodingException: Unexpected symbol 'S' in numeric literal at path: $.id` + a line feed + `JSON input: {"id":"SECRET"}` | `Malformed response from POST /vn: <redacted>: Unexpected symbol 'S' in numeric literal at path: $.id` + a line feed + `JSON input: <redacted>` |
| 29 | `Unexpected status 502 for GET /stats: Bad gateway` | the same: an accepted leak |

### The URLs of the masking
| Input | `maskUrl` | `maskPath` |
|---|---|---|
| `https://vndb.org/v17` | `https://vndb.org/<id>` | `/<id>` |
| `https://vndb.org` | the same | `/` |
| `https://vndb.org/` | the same | `/` |
| `https://vndb.org/a/b2/c?x=1#f` | `https://vndb.org/a/<id>/c?<query>` | `/a/<id>/c` |
| `https://vndb.org/a?` | the same | `/a` |
| `https://vndb.org/a?<query` | the same | `/a` |
| `http://u:p@host:8080/x` | `http://host:8080/x` | `/x` |
| `https://h/abcdefghijklmnopqrst` | `https://h/<redacted>` | `/<redacted>` |
| `/kana/vn` | the same | `/kana/vn` |
| an empty text | an empty text | `/` |

### The conversions of a flag
| Payload | Read as | Result |
|---|---|---|
| `5`, `5.0`, `"5"` | `Int` | 5 |
| `99.9`, `2147483648`, `"a"`, `true`, `[1]` | `Int` | null |
| `0.5`, `"0.5"`, `5` | `Double` | 0.5, 0.5, 5.0 |
| `"x"` | `String` | `x` |
| `5` | `String` | null |
| `["A", "B"]`, `[]` | `List<String>` | the same |
| `["A", 1]`, `"A"` | `List<String>` | null |
| `[2, 4.5]` | `List<Double>` | 2.0 and 4.5 |
| `{"id": 1, "name": "n", "other": 2}` | a `@Serializable` class with `id: Int` and `name: String` | the object |
| `{"id": 1}` | the same class | null |
| `true` | `Boolean` | true |
| none, flag enabled, then disabled | `Boolean` | true, then false |
| none, flag enabled | `Int` | null |
| `7`, on a disabled flag | `Int` | 7 |
| an absent flag | `Boolean` | null |

### The bounds of the flags
| Flag | Kept, with the resulting value | Out of bounds: null |
|---|---|---|
| `telemetry_error_sample_rate` | 0.5; -1.0 gives 0.0; 7.0 gives 1.0 | - |
| `telemetry_max_message_chars` | 300; 49 gives 50; 1001 gives 1000 | - |
| `telemetry_max_errors_per_process` | 0; 20 | -1 |
| `min_supported_app_version` | `5` gives `5.0.0`; ` 5.1 ` gives `5.1.0`; `5.0.1-rc1` gives `5.0.1` | `v5`, `5.0.0.1`, `5.`, an empty text |
| `privacy_policy_url` | `https://example.org/p`; `HTTPS://example.org` | `http://example.org`, `https://`, `https://u@example.org`, a text of 2,049 characters |
| `vndb_token_page_url` | `https://vndb.org/u/tokens`; `https://beta.vndb.org/x` | `https://evilvndb.org`, `https://vndb.org.evil.org` |
| `genres` | `["A", " ", "B"]` gives `["A", "B"]` | `[]`, `[" "]` |
| `vndb_list_fresh_seconds` | 60 | 59 |
| `vndb_list_full_read_seconds` | 3600 | 3599 |
| `vndb_backoff_seconds` | `[2.0, 4.0, 8.0]`; `[0.001]`; `[]` | `[0.0]`, `[1e-12]`, `[2.0, -1.0]`, `[2147484.0]` |
| `vndb_max_error_body_chars`, `vndb_max_retries`, `vndb_max_retry_after_seconds` | 0 | -1 |
| the six other `Int` keys | 1 | 0 |
| `vndb_connect_timeout_seconds`, `vndb_socket_timeout_seconds` | 0.001 | 0.0, 2147484.0 |
| `vndb_call_timeout_seconds` | 0.0, 0.001 | -1.0, 0.0005 |

### The guards
Each is a pure function on a text in `TelemetryGuards.kt`, beside the test, with a sample that fails.

| Guard | Fails when | Step |
|---|---|---|
| The hosts of the page | `site/privacy/index.html` lacks `eu.i.posthog.com` or `eu-assets.i.posthog.com` as a whole host. A page with only the second fails | 3 |
| The version | `gradle/libs.versions.toml` has no line `posthog = "7.4.4"`, or contains `posthog-android`, without what follows `#` in each line | 4 |
| The obfuscation | a line of a `.pro` file of the repository, without what follows `#`, contains `-dontobfuscate` | 4 |
| The property | `gradle.properties` contains `vndba.posthogToken` | 4 |
| The name | a `strings.xml` file of the repository contains `posthog`, in any case (Q13) | 6 |

## Edge cases
| Case | Expected behaviour | Test |
|---|---|---|
| A tap on both buttons | the first wins | `WelcomeViewModelTest.theFirstOfTwoTapsWins` |
| The Activity is recreated on the Welcome screen | the screen is shown again, nothing is stored | none: accepted, the screen comes from the stored consent |
| The switch goes off, then on, within 3 s | PostHog stops, then starts | `PostHogStopTest.randomChoicesEndOnTheLastOne` |
| The app is killed during a stop | the consent is `Denied`, so the next start deletes the folder | `PostHogStopTest.aRefusalAtTheStartDeletesTheQueue` |
| The app goes to the background during a stop | the stop ends: `viewModelScope` outlives the Activity | `PostHogStopTest.aCancelledStopStillStops` for a finished one |
| A crash in the first second, before the start of PostHog | not reported | none: accepted, the start is never blocked |
| A crash without a network | one report at the next start with a network | `PostHogCrashTest.aCrashIsStoredThenSentAtTheNextStart` |
| The report of an unreadable store reads this store | no loop: an `IOException` of these three stores is not reported | `PreferencesRepositoryTest.anUnreadableFileGivesTheDefaultsWithoutAReport` |
| The quota of the flags is reached | every stored value stays | `RemoteConfigRepositoryTest.anUnusableAnswerChangesNothing` |
| The owner deletes one flag | its default applies after the next read | `RemoteConfigRepositoryTest.aRefreshStoresEachFlagAlone` |
| The owner deletes the 22 flags | the last values stay on the devices that have them | `RemoteConfigRepositoryTest.anUnusableAnswerChangesNothing` |
| The privacy page is moved | the flag gives the new address, to those who accepted only. The old address must stay | none: accepted, written in `operations.md` |
| No browser on the device | what `openCustomTab` of L5 does | none: accepted, unchanged code |
| Font scale 2 on a screen of 320x640 | the text scrolls, the two buttons stay visible | criterion 8 |
| Landscape | the same | criterion 8 |
| An update from a build of `v5` with a stored list | the Welcome screen is shown once, the session and the list stay | criterion 7 |

## Acceptance criteria
Criteria 1 to 5 are commands. The others are replayed on `emulator-5554`, with every `adb` command pinned to it.
1. `./gradlew spotlessCheck detekt checkModuleGraph` passes, then `./gradlew clean`, then `./gradlew --no-build-cache checkComposeStability --strict test assembleDebug`, as separate invocations ([testing](../../process/testing.md#commands)).
2. `python3 -I config/specs/lint_specs.py . docs/specs/LT` gives no finding after the lot.
3. `./gradlew :app:dependencies --configuration releaseRuntimeClasspath` shows `com.posthog:posthog:7.4.4`, OkHttp 5.5.1 only, and no `posthog-android`. `git grep -n "phx_[A-Za-z0-9]"` finds nothing outside `docs/`, `build-logic/convention/src/test` and the KDoc.
4. The contract tests pass once, with the command of [testing](../../process/testing.md#commands) and the token of the test account in the environment variable `VNDB_TOKEN`, which is never printed.
5. In one PowerShell command, `$env:ANDROID_SERIAL = "emulator-5554"; ./gradlew :app:connectedDebugAndroidTest` passes the 18 instrumented tests, three runs in a row, on API 37.2. On API 26, with `"-Pandroid.testInstrumentationRunnerArguments.annotation=org.vndba.core.uitesting.MinSdkTest"`, 11 tests pass, three runs in a row. The two CI jobs pass with the same numbers, none skipped.
6. `https://herbeth1u.github.io/VNDBA/privacy/` answers 200 and shows the text of [behaviour](behaviour.md#the-text-of-the-page). The owner has read it.
7. The journey `welcome_consent.journey.xml` passes on API 37.2 with the debug APK. Its actions, in order: check the title "Welcome to VNDBA", the two buttons "Decline" and "Accept", and that there is no navigation bar of the app; tap "Privacy policy" and check that a web page is open; go back and check that the Welcome screen is still there; press Back, open the app again, and check the Welcome screen; tap "Decline" and check My VN list; open Settings, then Preferences, scroll to the section "Privacy" and check that "Send crash reports" is off; switch it on; close the app from the recent apps, open it again, and check that it is on, without the Welcome screen in between. `preferences_theme` passes too, with its changes.
8. The four previews of `WelcomeScreen.kt` render. On the emulator at 320x640 with the density 160 and the font scale 2, in portrait and in landscape, the two buttons are entirely visible, each label is on one line, and the text scrolls to its last line. The Welcome screen and the section "Privacy" match the images of [behaviour](behaviour.md#the-welcome-screen), light and dark. The size, the density and the font scale are reset at the end.
9. The 22 flags exist in both projects with their default. Each row of [the recipe](#the-recipe) passes, and the pull request gives the result of each.
10. M1 to M3 are in the pull request, with the unit and "emulator, indicative".
11. `git grep -n -E "telemetry lot (T)?[1-6]|lot T[1-6]" -- "*.kt" "*.kts" AGENTS.md docs/api docs/architecture docs/product docs/process docs/README.md` finds nothing.

### The recipe
On API 37.2, with a local release build that reports to the test project: `./gradlew :app:assembleRelease "-Pvndba.posthogToken=<the token of the test project>"`, signed with the debug key by `apksigner`, never published (`BUILD-10`). The token is not copied into the pull request. "Received" is read in the test project.

| N | Case | Expected |
|---|---|---|
| R1 | First launch, then "Decline", then `adb -s emulator-5554 shell am crash org.vndba.app` | nothing received. The same on a debug build: `adb -s emulator-5554 shell run-as org.vndba.app ls no_backup` shows no `ph-queue` |
| R2 | "Accept", then `am crash`, then a launch | one issue, level fatal, release `org.vndba.app@5.0.0+50000`, no IP address, no country |
| R3 | The same in airplane mode, then a launch with the network | one event |
| R4 | `am force-stop` | no event |
| R5 | Accept, decline, accept in one process, then `am crash` | one event, with the same person as in R2 |
| R6 | The frames of R2, read with `retrace` and the `mapping.txt` of the build | the names of the source code. If `am crash` gives system frames only, the trace of any error of the app is used |
| R7 | `telemetry_max_message_chars` set to 50 in the test project, wait 5 minutes, two starts, then an error with a longer message, thrown by a temporary line that is not committed | the message received has 50 characters at most |
| R8 | "Exception autocapture" switched off, wait 10 minutes, two starts, `am crash` | nothing received. Switched on again: received. The delay seen is written in `operations.md` |

## Measurements
| Measurement | Method | Threshold | Replayed in step |
|---|---|---|---|
| M1: time from the creation of `AppViewModel` to the state `Main`, cold process, connected session, consent `Granted` | As M1 of [L6](../L6/tests.md#measurements): one warm-up run, then 5 runs, median and maximum in ms, API 37.2 | Alert level: a median above 250 ms. The replay reports it to the owner and fails nothing | 7 |
| M2: time of a refusal in Preferences, with the network and in airplane mode with one report waiting | A temporary `Log.d` around `updateTracking`, not committed; 5 runs each, median and maximum in ms (`TEST-8`) | Alert level: a maximum above 4,500 ms | 7 |
| M3: size of the release APK before and after the lot | `./gradlew :app:assembleRelease` on `v5` before step 4 and after step 6, in bytes | None: reported | 7 |

## Gates
| Gate | Check | Fallback |
|---|---|---|
| G4 PostHog upload under OkHttp 5.5.1 | `PostHogCaptureTest` in step 4, then R2 of the recipe in step 7 | Pin OkHttp 4.12.1, with a new decision record. The prototype passed ([P1](references.md#p1-the-upload-and-the-flags)) |
| `QUAL-2` Koin | `AppModuleTest` and the negative controls | A failure is fixed in the module that lacks an `includes`, never in the test |
| `QUAL-6` Compose stability | `./gradlew --no-build-cache checkComposeStability --strict` after `clean` | A parameter that is not stable gets a stable type; the baseline is not edited |
| `QUAL-9` F-Droid scanner | The job that builds the release APK, unchanged, on each pull request from step 4 | Stop and ask the owner |
| `QUAL-10` instrumented tests in CI | The two jobs, which also run `checkInstrumentedTestResults` | A failure of the emulator itself is rerun with `gh run rerun`; no test is skipped |
