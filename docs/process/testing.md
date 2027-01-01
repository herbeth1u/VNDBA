# Testing

Purpose: define the test pyramid of the project, which tests run when, the Koin and Robolectric policies, emulator tests, journeys, and the rules for measurements.
Status: draft for 5.0.0, last reviewed 2026-12-28

The test stack and the checks are defined in [quality gates](../architecture/quality-gates.md). This document says how they are used. Build and test commands do not exist until lot L0 delivers them; commands written below as "Gradle task" are names to confirm in L0.

## Rules
| ID | Rule | Status |
|---|---|---|
| TEST-1 | While working, run the tests that concern the change. Before a pull request, run all tests and all guards (`QUAL-11`). | Decided |
| TEST-2 | The stack is JUnit 4.13.2, `kotlinx-coroutines-test`, Turbine 1.2.1, `koin-test`, `mockwebserver3` 5.5.1, mockk 1.14.13 and Robolectric 4.18.1 (`QUAL-8`). Prefer fakes to mocks. | Decided |
| TEST-3 | A ViewModel test uses `runTest(UnconfinedTestDispatcher())` and `Dispatchers.setMain(UnconfinedTestDispatcher())`, which `MainDispatcherRule` of `:core:testing` does ([Shared test code](#shared-test-code)), and collects in `backgroundScope`. Turbine is used only when the order of emissions matters. | Measured |
| TEST-4 | Every guard fails on a faulty sample as well as passing on the project (`QUAL-7`). | Decided |
| TEST-5 | Tests never write to VNDB, except the editing integration tests of lot L10 (`SEC-7`, `API-TEST-5`). Fixtures contain public data only. The token is read from `VNDB_TOKEN` only and is never printed (`SEC-8`). | Decided |
| TEST-6 | Robolectric is used only when it is justified in the specification of the lot, in its table of test levels (`SPEC-15`). | Decided |
| TEST-7 | Agent journeys are local checks, not blocking CI tests (`QUAL-10`). | Measured |
| TEST-8 | A measurement is always taken on a release build: with R8, not debuggable (owner, 2026-12-30, review of the pull request 229). It reports its unit, the warm-up, the number of runs, the median and the p95, cold or warm, the device, and "emulator, indicative" on an emulator. | Decided |
| TEST-9 | Contract tests against the real API run outside continuous integration and respect the rate policy (`API-TEST-3`, `API-TEST-8`). | Decided |
| TEST-11 | No automated test asserts on elapsed time. A unit test is reserved for deterministic behaviour, and a time measured on a shared machine or a JVM is neither deterministic nor the need (the need is a real device, or at worst an emulator). A performance claim is checked by replaying its measurement by hand on an emulator each time the targeted function or algorithm changes, and the figures go in the pull request ([Measurement rules](#measurement-rules)). | Decided |
| TEST-10 | A test that builds a Koin application from a top-level `val ... : Module` closes it after the test, and closes the first before it builds a second: the `Module` is one shared object and its `single` instances live until the application is closed (see [Koin tests](#koin-tests)). | Decided |
| TEST-12 | A test of a class that depends on a Repository or a use case of another module mocks that dependency with `declareMock` of `koin-test`, called in a `@Before` function, and gets the class under test from Koin (see [Koin tests](#koin-tests)). mockk creates the mocks. No fake can be written there, because those classes are final and have an `internal` constructor. Everything else stays a fake: `ErrorReporter`, `AppInfo`, `AppDispatchers`, an `Aead`, a DataStore on a temporary file. One exception: the static functions of a library that needs the Android platform (`AndroidKeystore` of Tink) are mocked with `mockkStatic` in a `@Before` function and restored with `unmockkStatic` in an `@After` function. | Decided |
| TEST-13 | A unit test never calls the constructor of a class that a Koin module of the project defines (a Repository, a DataSource, a use case, a ViewModel). It loads the real Koin module, replaces only the edges with fakes, or with the mocks of `TEST-12`, and gets the class under test from Koin (see [Koin tests](#koin-tests)). A fake is a definition of a test module, and Koin builds what depends on it: a `VndbApi` comes from Koin over a `MockEngine`. Only what no Koin module defines is built by hand, such as a model or a fake. A contract test follows the rule too, over the real network (`liveVndbModule`). The architecture test 21 enforces it. Two classes of `:app` are built by hand in their own test, because their definition calls the constructor itself: `AppErrorReporter` and `AndroidKeystoreAead`. The shared fakes: [Shared test code](#shared-test-code). | Decided (owner, reviews of the pull requests 193 and 194) |
| TEST-14 | A prototype, a journey, a local instrumented test or a check by hand runs on the latest stable Android version by default, the one of the CI job `instrumented-tests` (API 37.2, `QUAL-10`). API 26 is used only in addition, for a question about the `minSdk`, and another version only for a question about that version. The report names the API level. | Decided (owner, 2026-12-28) |

## Test pyramid
From the base up. The base is large and fast; the top is small and slow.

| Level | What it proves | Tools | Where it runs |
|---|---|---|---|
| Architecture tests | Module edges, `:core` is generic, state and Compose source rules | Konsist 0.18.1 in `src/test` of `:app`, the module graph task | Local, and CI alone by a test filter |
| Guards | Formatting, static analysis, Compose stability, version literals, scanner | Spotless with ktlint, Detekt, the stability task, the tag check, the scanner in APK mode | Local on request, CI `checks` and `release-build` |
| JVM unit tests | ViewModels, Repositories with fakes, filter builders, parsers, mappers, sync algorithms, caches | JUnit, coroutines-test, Turbine, fakes | Local (affected tests), CI (all) |
| DAO tests on the JVM | Entities, DAOs, `WITHOUT ROWID`, reactivity, migrations | A mini database per `:data` module with the bundled driver | Local, CI |
| Koin tests | Every module resolves | `koin-test`, `Module.verify()` | With the unit tests |
| Contract tests | The real API still behaves as documented | The real client with `VNDB_TOKEN` | Local only, never CI |
| Robolectric tests | Behaviour that needs the Android framework and is not worth an emulator | Robolectric | Only when justified |
| Instrumented Compose tests | UI on a real Android runtime | `androidTest` on an emulator | Local, and CI in two blocking jobs (`QUAL-10`) |
| Journeys | A critical user journey seen by an agent | The `android` CLI and an agent | Local only |

## Choosing the levels of a lot
Status: Decided (owner, 2026-12-23). The specification of a lot decides on every level of the table above (`SPEC-15`, [writing specs](writing-specs.md#planning-the-test-levels-spec-15)). `config/specs/lint_specs.py` reads the first column of that table: a specification repeats these names exactly.

| Level | Plan it when the lot |
|---|---|
| Architecture tests, guards | Always: they run on every pull request. Say whether the lot adds or changes one |
| JVM unit tests | Contains any logic |
| DAO tests on the JVM | Adds or changes an entity, a DAO, a query or a migration |
| Koin tests | Adds or changes a Koin module or a class that Koin creates |
| Contract tests | Sends a new request, or relies on an API behaviour that no contract test covers |
| Robolectric tests | Depends on Android framework classes that cannot be faked, and the real device adds nothing to the proof ([Robolectric policy](#robolectric-policy)) |
| Instrumented Compose tests | Has a part that the JVM tests replace (Keystore, real files, navigation, Activity recreation), or a flow that crosses several screens |
| Journeys | Adds or changes something that the user sees and does, above all where a browser, a restart or a system dialog takes part |

## Which tests run when
| Moment | What runs |
|---|---|
| While working | The tests of the modules touched, and the architecture tests when a module edge or a rule-sensitive file changes |
| Before the pull request | All tests and all guards, including the Compose stability task with `--no-build-cache` and the scanner in APK mode |
| Pull request CI (`checks`, `release-build`) | Spotless, Detekt, the architecture tests alone, all unit tests, the stability task, the specification check (job `specs`, `python3 -I config/specs/lint_specs.py . docs/specs/<lot-id>`), the unsigned release build and the scanner |
| Pull request CI (`instrumented-tests`) | All instrumented tests on API 37.2, and those that have `@MinSdkTest` on API 26, on emulators, in two blocking jobs (`QUAL-10`) |
| Tag CI (`release`) | The signed release build, the release asset, the reproducibility job |
| On request | Contract tests (`./gradlew contractTest`, never part of `check`), instrumented tests, journeys |
The Gradle task names are fixed in lot L0.
## Commands
Status: lot L0, last pull request. Only the commands that exist are listed. The signed release build and the reproducibility job run in the `release` workflow only (`BUILD-10`); they have no local command.

Run from the repository root, with the wrapper (`./gradlew` on Linux and macOS, `gradlew.bat` on Windows). Gradle needs a JDK 21 that it can find, and refuses to run without one (`BUILD-3`).

| What | Command |
|---|---|
| Formatting check (two Spotless targets: `src/main` at 120 columns, tests without a line limit) | `./gradlew spotlessCheck` |
| Formatting fix | `./gradlew spotlessApply` |
| Static analysis | `./gradlew detekt` |
| All unit tests (pure JVM modules, Android unit tests, and the `build-logic` tests of the guards) | `./gradlew test` |
| Unit tests of one module | `./gradlew :core:common:test` |
| Contract tests against the real VNDB API (from lot L2). Read-only. The authenticated classes need `VNDB_TOKEN` in the environment of the shell and are skipped without it; never type the token in a command line that is logged | `./gradlew contractTest` |
| Instrumented tests (`:app`), on an emulator only | In PowerShell, in one command: `$env:ANDROID_SERIAL = "emulator-5554"; ./gradlew :app:connectedDebugAndroidTest`. Without the variable the task installs on every attached device, the phone of the owner included. It uninstalls the app at its end, so a session saved on that emulator is lost |
| Instrumented tests of the `minSdk`, on an emulator with API 26 | The command above, with `"-Pandroid.testInstrumentationRunnerArguments.annotation=org.vndba.core.uitesting.MinSdkTest"` at its end |
| Verdict on the last run of the instrumented tests: it fails when no test ran (`QUAL-10`) | `./gradlew checkInstrumentedTestResults` |
| Architecture tests (Konsist, `:app`) | `./gradlew :app:testDebugUnitTest --tests "*architecture*"` |
| Module graph (`ARCH-DEP-8`) | `./gradlew checkModuleGraph` |
| Compose stability (`ARCH-STATE-12`) | `./gradlew checkComposeStability` (add `--strict` for the failing mode of CI, `QUAL-6`) |
| Release tag against the literal version (`BUILD-8`) | `./gradlew checkVersionTag --tag=v5.0.0` |
| Verdict on a run of the F-Droid scanner (`QUAL-9`) | `./gradlew checkScannerOutput --exit-code=0 --json-file=<stdout file> --log-file=<stderr file>` |
| GitHub Actions workflows | `actionlint .github/workflows/*.yml` (actionlint 1.7.12, a binary from its release page, checksum verified; not a project dependency) |
| Debug build | `./gradlew assembleDebug` |
| Unsigned release build, with R8 | `./gradlew assembleRelease --no-build-cache` |
| Release build that can be installed, signed with the debug key and never published | `./gradlew :app:assembleRelease "-Pvndba.debugSignedRelease=true"`, which gives `app/build/outputs/apk/release/app-release.apk`. To install a release build from Android Studio, put `vndba.debugSignedRelease=true` in `<home>/.gradle/gradle.properties` |
| Check the signing configuration (never with the release key) | Make a throwaway keystore outside the repository, export `RELEASE_KEYSTORE_PATH`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS` and `RELEASE_KEY_PASSWORD` (the same value for both passwords with a PKCS12 keystore), run `./gradlew assembleRelease --no-build-cache`, then `apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk`, and delete the keystore |

The unsigned release APK is `app/build/outputs/apk/release/app-release-unsigned.apk` and the R8 mapping is `app/build/outputs/mapping/release/mapping.txt`. Without the signing variables and without the property above, the release build stays unsigned (`BUILD-10`).
A long build runs in the background and is polled: a tool call over about 2 minutes times out.
The three Gradle steps of the `checks` workflow, run on the local Windows machine with a warm daemon (indicative, not GitHub): `spotlessCheck detekt checkModuleGraph` 12 s; `clean :app:testDebugUnitTest --tests "*architecture*" checkComposeStability` 50 s; `test` 14 s after the previous step. The unsigned `assembleRelease --no-build-cache` took 2 min 14 s with Spotless, Detekt and `checkModuleGraph` in the same run (one run, cold).
The scanner (`fdroid scanner`) and `fdroid build` need a Linux environment with Python 3.9 or newer: the WSL image first installed on the development machine was Ubuntu 20.04 (Python 3.8), so Ubuntu 24.04 was installed beside it (checked 2026-12-15). Without root, the JDK, the Android SDK and a virtual environment live in the home folder ([machine setup](machine-setup.md)). `checkScannerOutput` is tested without it, on recorded outputs. The real control of the scanner (an APK that keeps the dependency metadata must be flagged) is the job `scanner-control` of `release`, which passed on 2026-12-15.
The reproducibility of the skeleton (gate G3) is checked by hand: clone the commit twice into two folders, run `./gradlew --no-build-cache assembleRelease` in each, and compare the SHA-256 of `app-release-unsigned.apk` and of `mapping.txt`. The result is in [release](release.md).
**Run the gates as separate invocations, and never put `clean` in the same invocation as `spotlessCheck`.** The order that works, and that CI uses:
1. `./gradlew spotlessCheck detekt checkModuleGraph`
2. `./gradlew clean`
3. `./gradlew --no-build-cache checkComposeStability --strict test assembleDebug` (add `assembleRelease` when the pull request needs it)

Observed on 2026-12-15 (lot L1, pull request 3): `clean` and `spotlessCheck` in one invocation made ktlint fail on `build.gradle.kts` files that nobody had touched, with `ktlint(java.lang.reflect.InvocationTargetException)` or `ktlint(java.lang.NoClassDefFoundError)` (`:core:common`, `:data:vnlist`). The failure then persisted: it came back on every rerun, with and without `--no-parallel`, with a stopped daemon, and after `spotlessKotlinGradle --rerun`, because the Spotless check tasks kept reading the stored failed lint result. It stopped after the `build/spotless*` folders of the modules were deleted (build output, safe to delete) and `spotlessCheck` was run alone; an earlier agent saw the same state cleared by a `spotlessCheck` run from the IDE. The exact trigger was not isolated. Do not debug it, do not edit a build file or `.editorconfig` to "fix" it, and do not blame a line you changed (an earlier `testOptions` line was wrongly blamed): delete the `build/spotless*` folders, run `spotlessCheck` alone, and run the gates in the order above.

Observed on 2026-12-16 (lot L1, pull request 5): `:app:kspDebugKotlin` failed once with `Number of loaded files in snapshots differs` after incremental builds, with no source error. Deleting `app/build/kspCaches` (build output, safe to delete) and rerunning fixed it; the trigger was not isolated. The project used KSP 2.3.15 then. KSP 2.3.16, used since 2026-12-31, recovers from mismatched or corrupted incremental classpath snapshots with a full rebuild ([release notes](https://github.com/google/ksp/releases/tag/2.3.16), KSP #3334 and #3313), so the workaround should not be needed any more. Because the trigger was not isolated, the fix is not proven on this project: if the failure comes back, delete the folder as above and tell the owner.

`checkComposeStability` reads the Compose compiler reports, which an incremental compilation rewrites only in part. Before a verdict that counts (a pull request, CI), run `./gradlew clean checkComposeStability --strict`; a partial report is a warning locally and a failure with `--strict`.
The proof that Gradle refuses to run without a JDK 21: with a `GRADLE_USER_HOME` that holds only the wrapper distribution (so `~/.gradle/jdks` is empty) and `JAVA_HOME` set to a JDK 17, `./gradlew help` fails with `Unable to download toolchain matching the requirements ({languageVersion=21, ...}) ... No defined toolchain download url` (Gradle 9.9.4, Windows). With a JDK 21 as `JAVA_HOME` the same run passes the toolchain check.
After editing `.editorconfig`, run Spotless once with `--no-configuration-cache`: its configuration cache entry does not track that file.

## Koin tests
- Pattern: `koinApplication { allowOverride(true); modules(appModule); modules(testOverrides) }` then `koin.get<...>()` for each Repository and ViewModel.
- The manual "resolve everything" test is mandatory. `Module.verify()` is `@KoinExperimentalAPI` and used in tests only.
- `verify()` needs `extraTypes` for runtime parameters such as `SavedStateHandle` and `Context`. Each module must `includes` what it needs.
- A ViewModel created with `koinViewModel { parametersOf(key) }` is tested with the key given to Koin. Koin injects `SavedStateHandle` and combines it with the parameters; a JVM test proved it.
- `KoinTestRule` is `org.koin.test.KoinTestRule`.
- The class under test comes from Koin (`TEST-13`): `KoinTestRule` loads the real module and a module with the fakes, and the test calls `get()` or `by inject()`. The network is replaced at its lowest level: `FakeVndbServer` of `:support:vndbtesting` gives a module, loaded after the real one, over which Koin builds the `VndbApi`. A test that needs several instances, or a dispatcher made from its `testScheduler`, opens a `koinApplication` in a helper that closes it (`SyncHarness` of `:data:vnlist`).
- Mocks of the Repositories and use cases of other modules (`TEST-12`): the test class implements `KoinTest`, `KoinTestRule` loads the real Koin module of the class under test and a module with the fakes, and `MockProviderRule` tells `declareMock` to use mockk. `declareMock` replaces the definition in the running Koin application, so it is called after the rule has started it, in `@Before`, and before the class under test is resolved. The rule closes the application after each test (`TEST-10`), so each test starts with new mocks.
  ```kotlin
  class LogOutUseCaseTest : KoinTest {
      @get:Rule val koinRule = KoinTestRule.create { modules(sessionDomainModule, fakesModule) }
      @get:Rule val mockRule = MockProviderRule.create { mockkClass(it) }

      private lateinit var vnListRepository: VnListRepository

      @Before fun setUp() {
          vnListRepository = declareMock { coEvery { clearList() } just runs }
      }
  }
  ```
  Measured on 2026-12-22 on JDK 21 in `:app` (Koin 4.2.2, mockk 1.14.13; prototype P6 of the [references of lot L4](../specs/L4/references.md#prototypes-and-measurements)).
- A test that builds a `koinApplication` from a top-level `val ... : Module` closes it after the test (`KoinApplication.close()`), and closes the first before it builds a second (`TEST-10`). A top-level `Module` is one object shared by every application that loads it, and its `single` definitions keep their instance until the application is closed (errata E6 of lot L2).

### Shared test code
Three modules hold the shared test code: two for the unit tests ([ADR 0028](../decisions/0028-shared-test-modules.md)) and one for the instrumented tests ([ADR 0030](../decisions/0030-shared-instrumented-test-helpers.md)), under `ARCH-DEP-11`. Use them, and do not write a private copy of what they hold.

| Module under test | Declares | Gets |
|---|---|---|
| A `:data` or `:support` module that sends requests to VNDB | `testImplementation(projects.support.vndbtesting)` | `FakeVndbServer`, `liveVndbModule`, `requireToken`, and all of `:core:testing` |
| Any other module | `testImplementation(projects.core.testing)` | `MainDispatcherRule`, `RecordingErrorReporter`, `BreakableSource`, `FakeFeatureFlagReader`, `TestAppDispatchers`, `FakeAppInfo`, `CountingDispatcher`, `MutableClock`, `jsonResponse`, `bodyJson`, `fixture` |
| A module that has instrumented Compose tests | `androidTestImplementation(projects.core.uitesting)` | `TIMEOUT_MILLIS`, `button`, `openTab`, `waitFor`, `waitForDisplayed`, `click`, `enterText`, `pressBack`, `LaunchEffectsRule`, and the annotation `MinSdkTest` |

- A module whose tests use Koin also declares `testImplementation(libs.koin.test)` and `testImplementation(libs.koin.test.junit4)`. A production configuration that reaches one of the three modules makes `checkModuleGraph` fail.
- The standard test of a class that calls VNDB. `server.module` is loaded after the real module, because the last definition wins:
  ```kotlin
  class StatsRemoteDataSourceTest : KoinTest {
      private val server = FakeVndbServer()

      @get:Rule val koinRule =
          KoinTestRule.create {
              modules(statsDataModule)
              modules(server.module)
          }

      private val dataSource: StatsRemoteDataSource by inject()

      @Test
      fun getsStatsWithoutAToken() =
          runTest {
              server.answer = { jsonResponse(fixture("real-stats.json")) }

              dataSource.fetchStats()

              assertNull(server.requests.single().headers[HttpHeaders.Authorization])
          }
  }
  ```
- A request that the test did not prepare fails: `server.answer` throws until the test sets it. `server.reporter.captured` holds what was reported.
- A ViewModel test declares `@get:Rule val mainDispatcherRule = MainDispatcherRule()`, which sets and resets `Dispatchers.Main`, and never calls `Dispatchers.setMain` itself. It loads the Koin module of the feature, mocks the Repositories and use cases (`TEST-12`), and calls `get()` in the test method. `TestAppDispatchers()` is created after the rule has started: a Koin definition does it, a field of the test class does not.
- A test that needs more than one instance, or the dispatcher of its `testScheduler`, opens a `koinApplication` in a harness that closes it (`TEST-10`). `SyncHarness` of `:data:vnlist` is the example.
- A contract test follows the same pattern, with `modules(liveVndbModule())` in place of `modules(server.module)`: Koin builds the `VndbApi` of the app over the real network. It takes its token from `requireToken()`.
- A new double stays in `TestSupport.kt` of its module while one module uses it. The pull request in which a second module needs it moves it: to `:core:testing` if it is generic, to `:support:vndbtesting` if it knows VNDB (`ARCH-DEP-3`). A generic helper of an instrumented Compose test goes to `:core:uitesting` at once; what knows a screen of VNDBA stays in the module of the test. An instrumented test sets the text of a field with `enterText`, never with `performTextInput`, which opens the keyboard while the test goes on. A test that starts `MainActivity` gives the `effectContext` of `LaunchEffectsRule` to its Compose rule, never an `UnconfinedTestDispatcher`, which lets Compose measure the layout on a background thread ([lot L6](../specs/L6/contracts.md#13-the-effects-of-compose-during-the-launch-coreuitesting)).
- `FakeVndb` of `:app` is not one of these doubles: it is the server of the instrumented tests, over the real HTTP stack.

## Robolectric policy
- The default is no Robolectric. A test that can use a fake or the JVM driver does.
- Justification: the test needs Android framework classes that cannot be faked, and an emulator test would be out of proportion. The specification of the lot states it (`SPEC-15`).
- Robolectric is not the way to verify layouts or insets: those are checked by screenshot on the emulator.
- A Robolectric test runs on the Android version of the CI job `instrumented-tests` (owner, 2026-12-25). There is none today. If the Robolectric version of the project does not support that Android version, ask the owner.

## Emulator tests
- Use an AVD with the latest stable Android version (`TEST-14`): list the AVDs and their API level, choose one by its version and not by its name, then check `adb -s emulator-5554 shell getprop ro.build.version.sdk_full`. Any device model works. The measurements taken before lot LE used an x86_64 google_apis image with API 36.1. No emulator is running by default.
- Boot command, run in the background: `emulator -avd <avd-name> -no-window -no-snapshot -no-audio -no-boot-anim -gpu swiftshader_indirect`. Wait for `sys.boot_completed=1`. A cold boot took 94 seconds (one run, software GPU, emulator, indicative). Stop it with `adb emu kill`.
- Use the `adb` found on `PATH`. `android screen capture -o` fails for paths inside the repository: write under a temporary folder outside it and copy.
- A plain Activity targeting SDK 37 is edge-to-edge. Verify UI by screenshot, not only by the layout dump.
- Do not run Gradle and the emulator at full load together when taking screenshots or timings: take them on a quiet emulator.
- Frame times of a scroll or a drag (lot L1, pull request 5): `adb -s emulator-5554 shell dumpsys gfxinfo <package> reset`, then the gesture with `adb shell input swipe x1 y1 x2 y2 <ms>`, then `dumpsys gfxinfo <package>`. It prints the frames rendered, the janky frames and the 50th, 90th, 95th and 99th percentiles of the frame time. The percentiles are buckets of the platform (for example 69, 73, 81, 85, 101, 117, 150 ms), not exact times. Start every run from a fresh process (`am force-stop`, `am start -S -W`), wait, discard one warm-up run, and measure a baseline of the same list without the gesture under test: an absolute figure on the software GPU says little alone. A gesture that has to start on a control that fades needs a short swipe just before it, in the same shell command. Read the control's bounds from a log of the fixture, not from the layout dump.
- `adb exec-out screencap -p > file.png` from PowerShell corrupts the PNG. Run `screencap -p /sdcard/x.png` on the device and `adb pull` it.
- `uiautomator dump` lists only what accessibility services can see. A node that is fully transparent (layer alpha 0) is absent from it; this is how a faded scroller was found to be hidden from accessibility.
- Instrumented tests run in CI in two blocking jobs (`QUAL-10`). `instrumented-tests` runs all of them on API 37.2: median 4.4 min and maximum 4.9 min with the Gradle cache (5 runs), 6.0 to 6.7 min without it (4 runs) with 11 tests. `instrumented-tests-min-sdk` runs those that have `@MinSdkTest` on API 26: median 3.2 min and maximum 4.0 min with the Gradle cache (5 runs), 4.8 to 6.6 min without it (5 runs) with 5 tests (GitHub, 2026-12-25, emulator, indicative). Since lot L6, with the Gradle cache (one run each, GitHub, 2026-12-25, emulator, indicative): 4.0 min for `instrumented-tests` with 14 tests, and 4.0 min for `instrumented-tests-min-sdk` with 7 tests. Since step 6 of lot LT, without the Gradle cache (one run each, GitHub, 2026-12-26, emulator, indicative): 6.0 min for `instrumented-tests` with 18 tests, and 5.1 min for `instrumented-tests-min-sdk` with 11 tests. Since step 6 of lot L7, with the Gradle cache (one run each, GitHub, 2026-12-29, emulator, indicative): 5.2 min for `instrumented-tests` with 25 tests, and 3.7 min for `instrumented-tests-min-sdk` with 14 tests. Since step 6 of lot L8, without the Gradle cache (one run each, GitHub, 2026-12-30, emulator, indicative): 8.6 min for `instrumented-tests` with 32 tests, and 6.2 min for `instrumented-tests-min-sdk` with 18 tests. Since step 6 of lot LP, with the Gradle cache (one run each, GitHub, 2026-12-31, emulator, indicative): 6.5 min for `instrumented-tests` with 41 tests, and 4.2 min for `instrumented-tests-min-sdk` with 20 tests. The screen of both emulators is 320 x 640 pixels at 160 dpi.
- A class that starts `MainActivity` uses `ConsentTestRule` of `:app` at the order 2: without a stored choice the app shows the Welcome screen, and the rule also puts `FakePostHog` in place of the network. The orders are `SessionTestRule` 0, `PreferencesTestRule` 1, `ConsentTestRule` 2, `LaunchEffectsRule` 3 and the Compose rule 4. A class that does not need `PreferencesTestRule` skips 1.
- Give `@MinSdkTest` to a test, or to its class, when what it proves can differ between Android versions: a branch on the API level, the Keystore, a file, a system component, or the main flow of a new feature.
- No physical phone is available. Predictive back and foldables are not verified. On API 26, only the tests that have `@MinSdkTest` are verified.
- An AVD with an Android version that has a minor number, such as 37.2, is created with the SDK command-line tools 20.0 or later. An older `avdmanager` writes `target=android-0` in its `.ini` file, and Android then crashes during the tests ([references of lot LE](../specs/LE/references.md#p3-the-command-line-tools-h4-h5)).
- A deep link opens a page of the app at once, without an account and without a path through the app: `adb -s <emulator> shell am start -a android.intent.action.VIEW -d <address> org.vndba.app`, from Android 12 (API 31), once the Welcome screen is answered. `<address>` is any address that the app opens: [the addresses of VNDB](../product/vndb-links.md) lists them, and each lot adds its own there. The name of the package makes it work without the setting of the user. Use it on a developer machine or in a CI job, to reach a page or data that the test account does not give. For example, `https://vndb.org/v17` opens the page of the visual novel v17, which does not have to be in the list of the account. An instrumented test does the same with an intent: `DeepLinkFlowTest` is the example.

## Journeys
- The `android` CLI has no `journey` command. A journey is run by an agent (or the Android Studio UI), never by one deterministic command.
- A journey is a local check, written in natural language and run by an agent against a device that has the app installed. It is not a blocking CI test.
- A journey must check the screenshot as well as the layout dump: the layout dump lists elements drawn under other views.
- Whether "Run Journey with Agent" is offered in Studio for Claude Agent is not verified.

## Measurement rules
- A measurement is never an assertion of a test (`TEST-11`). A p95 describes a distribution: one run in twenty is above it by definition, so it cannot be a pass or fail threshold. A JVM figure is a prototype figure only.
- Replay the measurement by hand on an emulator each time the function or the algorithm that it targets changes, with the same method as the previous replay so that the figures compare, and put the result in the pull request. The code that runs the measurement is a throwaway and is not committed, unless the owner asks for it.
- A threshold can be written as an alert level for the replay: a figure above it is reported to the owner, it does not fail a build.
- Warm up first, then at least 5 runs; report the median and the p95; say cold or warm.
- Name the device. On the emulator write "emulator, indicative" next to the figure. Never present an emulator figure as a phone benchmark.
- Measure a release build, always: `./gradlew :app:assembleRelease "-Pvndba.debugSignedRelease=true"` ([commands](#commands)). A debug build is slower, and a debug build compiled with `cmd package compile` has no R8: neither figure is one of the app. Check that `adb -s <serial> shell dumpsys package org.vndba.app` does not show `DEBUGGABLE`.
- An instrumented test runs on the debug build, so it does not measure. The throwaway code goes in the main sources of `:app`, is called by `VndbaApplication` after the start of Koin, and writes its figures with `Log.e`. R8 then sees it as the code of the app.
- No debugger and no tracing, unless that is the thing measured.
- Never measure while another heavy process runs, and say so when it did.
- Keep the figures that matter in the documents with their unit; keep raw data out of the repository.

## Open points
- The Gradle task names and test filters (lot L0).
