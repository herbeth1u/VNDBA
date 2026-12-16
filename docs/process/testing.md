# Testing

Purpose: define the test pyramid of the project, which tests run when, the Koin and Robolectric policies, emulator tests, journeys, and the rules for measurements.
Status: draft for 5.0.0, last reviewed 2026-12-15

The test stack and the checks are defined in [quality gates](../architecture/quality-gates.md). This document says how they are used. Build and test commands do not exist until lot L0 delivers them; commands written below as "Gradle task" are names to confirm in L0.

## Rules
| ID | Rule | Status |
|---|---|---|
| TEST-1 | While working, run the tests that concern the change. Before a pull request, run all tests and all guards (`QUAL-11`). | Decided |
| TEST-2 | The stack is JUnit 4.13.2, `kotlinx-coroutines-test`, Turbine 1.2.1, `koin-test`, `mockwebserver3` 5.5.1, mockk 1.14.13 and Robolectric 4.18.1 (`QUAL-8`). Prefer fakes to mocks. | Decided |
| TEST-3 | A ViewModel test uses `runTest(UnconfinedTestDispatcher())` and `Dispatchers.setMain(UnconfinedTestDispatcher())`, and collects in `backgroundScope`. Turbine is used only when the order of emissions matters. | Measured |
| TEST-4 | Every guard fails on a faulty sample as well as passing on the project (`QUAL-7`). | Decided |
| TEST-5 | Tests never write to VNDB, except the editing integration tests of lot L10 (`SEC-7`, `API-TEST-5`). Fixtures contain public data only. The token is read from `VNDB_TOKEN` only and is never printed (`SEC-8`). | Decided |
| TEST-6 | Robolectric is used only when it is justified in the pull request. | Decided (policy); Recommended (what justifies it) |
| TEST-7 | Agent journeys are local checks, not blocking CI tests (`QUAL-10`). | Measured |
| TEST-8 | A measurement reports its unit, the warm-up, the number of runs, the median and the p95, cold or warm, the device, and "emulator, indicative" on an emulator. | Decided |
| TEST-9 | Contract tests against the real API run outside continuous integration and respect the rate policy (`API-TEST-3`, `API-TEST-8`). | Decided |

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
| Instrumented Compose tests | UI on a real Android runtime | `androidTest` on an emulator | Local; CI in a non-blocking job first |
| Journeys | A critical user journey seen by an agent | The `android` CLI and an agent | Local only |

## Which tests run when
| Moment | What runs |
|---|---|
| While working | The tests of the modules touched, and the architecture tests when a module edge or a rule-sensitive file changes |
| Before the pull request | All tests and all guards, including the Compose stability task with `--no-build-cache` and the scanner in APK mode |
| Pull request CI (`checks`, `release-build`) | Spotless, Detekt, the architecture tests alone, all unit tests, the stability task, the unsigned release build and the scanner |
| Tag CI (`release`) | The signed release build, the release asset, the reproducibility job |
| On request | Contract tests, instrumented tests, journeys, the typing regression test |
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
| Architecture tests (Konsist, `:app`) | `./gradlew :app:testDebugUnitTest --tests "*architecture*"` |
| Module graph (`ARCH-DEP-8`) | `./gradlew checkModuleGraph` |
| Compose stability (`ARCH-STATE-12`) | `./gradlew checkComposeStability` (add `--strict` for the failing mode of CI, `QUAL-6`) |
| Release tag against the literal version (`BUILD-8`) | `./gradlew checkVersionTag --tag=v5.0.0` |
| Verdict on a run of the F-Droid scanner (`QUAL-9`) | `./gradlew checkScannerOutput --exit-code=0 --json-file=<stdout file> --log-file=<stderr file>` |
| GitHub Actions workflows | `actionlint .github/workflows/*.yml` (actionlint 1.7.12, a binary from its release page, checksum verified; not a project dependency) |
| Debug build | `./gradlew assembleDebug` |
| Unsigned release build, with R8 | `./gradlew assembleRelease --no-build-cache` |
| Check the signing configuration (never with the release key) | Make a throwaway keystore outside the repository, export `RELEASE_KEYSTORE_PATH`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS` and `RELEASE_KEY_PASSWORD` (the same value for both passwords with a PKCS12 keystore), run `./gradlew assembleRelease --no-build-cache`, then `apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk`, and delete the keystore |

The unsigned release APK is `app/build/outputs/apk/release/app-release-unsigned.apk` and the R8 mapping is `app/build/outputs/mapping/release/mapping.txt`. Without the signing variables the release build stays unsigned (`BUILD-10`).
A long build runs in the background and is polled: a tool call over about 2 minutes times out.
The three Gradle steps of the `checks` workflow, run on the local Windows machine with a warm daemon (indicative, not GitHub): `spotlessCheck detekt checkModuleGraph` 12 s; `clean :app:testDebugUnitTest --tests "*architecture*" checkComposeStability` 50 s; `test` 14 s after the previous step. The unsigned `assembleRelease --no-build-cache` took 2 min 14 s with Spotless, Detekt and `checkModuleGraph` in the same run (one run, cold).
The scanner (`fdroid scanner`) and `fdroid build` need a Linux environment with Python 3.9 or newer: the WSL image first installed on the development machine was Ubuntu 20.04 (Python 3.8), so Ubuntu 24.04 was installed beside it (checked 2026-12-15). Without root, the JDK, the Android SDK and a virtual environment live in the home folder ([machine setup](machine-setup.md)). `checkScannerOutput` is tested without it, on recorded outputs. The real control of the scanner (an APK that keeps the dependency metadata must be flagged) is the job `scanner-control` of `release`, which passed on 2026-12-15.
The reproducibility of the skeleton (gate G3) is checked by hand: clone the commit twice into two folders, run `./gradlew --no-build-cache assembleRelease` in each, and compare the SHA-256 of `app-release-unsigned.apk` and of `mapping.txt`. The result is in [release](release.md).
**Run the gates as separate invocations, and never put `clean` in the same invocation as `spotlessCheck`.** The order that works, and that CI uses:
1. `./gradlew spotlessCheck detekt checkModuleGraph`
2. `./gradlew clean`
3. `./gradlew --no-build-cache checkComposeStability --strict test assembleDebug` (add `assembleRelease` when the pull request needs it)

Observed on 2026-12-15 (lot L1, pull request 3): `clean` and `spotlessCheck` in one invocation made ktlint fail on `build.gradle.kts` files that nobody had touched, with `ktlint(java.lang.reflect.InvocationTargetException)` or `ktlint(java.lang.NoClassDefFoundError)` (`:core:common`, `:data:vnlist`). The failure then persisted: it came back on every rerun, with and without `--no-parallel`, with a stopped daemon, and after `spotlessKotlinGradle --rerun`, because the Spotless check tasks kept reading the stored failed lint result. It stopped after the `build/spotless*` folders of the modules were deleted (build output, safe to delete) and `spotlessCheck` was run alone; an earlier agent saw the same state cleared by a `spotlessCheck` run from the IDE. The exact trigger was not isolated. Do not debug it, do not edit a build file or `.editorconfig` to "fix" it, and do not blame a line you changed (an earlier `testOptions` line was wrongly blamed): delete the `build/spotless*` folders, run `spotlessCheck` alone, and run the gates in the order above.

`checkComposeStability` reads the Compose compiler reports, which an incremental compilation rewrites only in part. Before a verdict that counts (a pull request, CI), run `./gradlew clean checkComposeStability --strict`; a partial report is a warning locally and a failure with `--strict`.
The proof that Gradle refuses to run without a JDK 21: with a `GRADLE_USER_HOME` that holds only the wrapper distribution (so `~/.gradle/jdks` is empty) and `JAVA_HOME` set to a JDK 17, `./gradlew help` fails with `Unable to download toolchain matching the requirements ({languageVersion=21, ...}) ... No defined toolchain download url` (Gradle 9.9.4, Windows). With a JDK 21 as `JAVA_HOME` the same run passes the toolchain check.
After editing `.editorconfig`, run Spotless once with `--no-configuration-cache`: its configuration cache entry does not track that file.

## Koin tests
- Pattern: `koinApplication { allowOverride(true); modules(appModule); modules(testOverrides) }` then `koin.get<...>()` for each Repository and ViewModel.
- The manual "resolve everything" test is mandatory. `Module.verify()` is `@KoinExperimentalAPI` and used in tests only.
- `verify()` needs `extraTypes` for runtime parameters such as `SavedStateHandle` and `Context`. Each module must `includes` what it needs.
- A ViewModel created with `koinViewModel { parametersOf(key) }` is tested with the key given to Koin. Koin injects `SavedStateHandle` and combines it with the parameters; a JVM test proved it.
- `KoinTestRule` is `org.koin.test.KoinTestRule`.

## Robolectric policy
- The default is no Robolectric. A test that can use a fake or the JVM driver does.
- Recommended justification: the test needs Android framework classes that cannot be faked, and an emulator test would be out of proportion. The pull request states it.
- Robolectric is not the way to verify layouts or insets: those are checked by screenshot on the emulator.

## Emulator tests
- Any AVD works. Measurements in these documents were taken on an x86_64 google_apis image with API 36.1. It is not running by default.
- Boot command, run in the background: `emulator -avd <avd-name> -no-window -no-snapshot -no-audio -no-boot-anim -gpu swiftshader_indirect`. Wait for `sys.boot_completed=1`. A cold boot took 94 seconds (one run, software GPU, emulator, indicative). Stop it with `adb emu kill`.
- Use the `adb` found on `PATH`. `android screen capture -o` fails for paths inside the repository: write under a temporary folder outside it and copy.
- A plain Activity targeting SDK 37 is edge-to-edge. Verify UI by screenshot, not only by the layout dump.
- Do not run Gradle and the emulator at full load together when taking screenshots or timings: take them on a quiet emulator.
- Whether instrumented tests block merges, and the CI duration of an emulator job, are Open (not measured on GitHub).
- No physical phone is available. Predictive back, foldables and API 26 behaviours are not verified.

## Journeys
- The `android` CLI has no `journey` command. A journey is run by an agent (or the Android Studio UI), never by one deterministic command.
- A journey is a local check, written in natural language and run by an agent against a device that has the app installed. It is not a blocking CI test.
- A journey must check the screenshot as well as the layout dump: the layout dump lists elements drawn under other views.
- Whether "Run Journey with Agent" is offered in Studio for Claude Agent is not verified.

## The typing regression test
Acceptance criterion of lot L1 ([state and ViewModels](../architecture/state-and-viewmodels.md), `ARCH-STATE-4`): fast typing through `adb`, at least 200 trials at rest and 200 under CPU load, each with zero mismatch, on both the direct field and the variant whose text also feeds the `combine` of `uiState`. The test must pass before text fields are used in other lots.

### Method, and what is not in the repository
The measurement used a debug-only fixture Activity and a script that ran on the device. The owner decided, once the results were confirmed, not to keep either in the repository: they were removed in the last commits of pull request 160. They remain in the history of that pull request, in the commit `test(app): add the debug typing fixture and the adb typing regression script`, if the test ever has to be rerun (see the open points). The method, so that a rerun is comparable:
- Everything is pinned to the emulator (`-s emulator-5554`), and nothing else heavy runs meanwhile.
- The fixture hosts a variant in an Activity of the debug build, launched with `adb shell am start`: `direct` (the real Search screen), `combined` (the same field, whose text also feeds the `combine` of a `uiState` on another dispatcher), and `bound` (a negative control: the field shows the text that came back through `uiState`, the pattern that `ARCH-STATE-4` rejects).
- `load` is one busy loop per CPU core, started on the device for the whole run.
- Each trial clears the field, types a string of letters, digits and spaces in two bursts of `input text`, waits 0.5 s, and reads the text back with `uiautomator dump`. A mismatch is read again after 2 s: it is a failure only if it persists; a mismatch that settled is counted as `late` and reported.
- A run ends with the counts of trials, passes, failures, late reads and unreadable dumps.

### Result (lot L1, pull request 4, 2026-12-16)
Emulator, indicative: Pixel 10 Pro AVD, API 36, x86_64, 4 cores, software GPU, debug build, `emulator-5554`; nothing else heavy ran. Load is 4 busy loops (one per core). A trial is one clear, two bursts and one read-back; every run is 200 trials after a cold launch of the fixture Activity (no separate warm-up, the fields are typed into at once).

| Variant | Mode | Trials | Failures | Late | Unreadable | Duration |
|---|---|---|---|---|---|---|
| `direct` | rest | 200 | 0 | 0 | 0 | 14 min 41 s |
| `combined` | rest | 200 | 0 | 0 | 0 | 14 min 36 s |
| `direct` | load | 200 | 0 | 0 | 0 | 22 min 24 s |
| `combined` | load | 200 | 0 | 0 | 0 | 23 min 13 s |

Zero failures in 200 trials bounds each failure rate under about 1.5 % at 95 % confidence (rule of three). The negative control `bound` failed on the first 3 of 3 trials under load, and was stopped there; this is not a rate. A run before these was lost when the emulator stopped after 40 trials (no failure); it is not counted. This is not a proof for a physical phone, a hardware keyboard or a real IME: `input text` injects key events, it does not go through a software keyboard.

Pitfalls (measured, 2026-12-16):
- Stopping the `adb` client does not stop a script that runs on the device, nor its busy loops. Stop them on the device (with a `pkill -f` pattern written so that it does not match its own command line, for example `'name-of-scrip[t]'`) and check that the CPU is idle.
- A freshly booted software-GPU emulator can show a "System UI isn't responding" dialog that hides the field: the field is then missing from the dump. Dismiss it (Wait), then rerun.
- An emulator that stops mid-run (the host went to sleep) loses the run: start again from trial 1.
- The `bound` control failed on its first 3 of 3 trials under load (for example `steins gate` read back as `tensges`), so the harness can see corruption.

## Measurement rules
- Warm up first, then at least 5 runs; report the median and the p95; say cold or warm.
- Name the device. On the emulator write "emulator, indicative" next to the figure. Never present an emulator figure as a phone benchmark.
- Measure the app, not a build with a debugger or tracing attached, unless that is the thing measured.
- Never measure while another heavy process runs, and say so when it did.
- Keep the figures that matter in the documents with their unit; keep raw data out of the repository.

## Open points
- The Gradle task names and test filters (lot L0).
- Whether instrumented tests run in CI, and in a blocking job (not decided).
- What justifies a Robolectric test, beyond the recommendation above.
- How contract tests are selected so that CI never runs them (lot L2).
- None for the typing regression test: the owner decided (2026-12-16) that the pattern of ADR 0006 is assumed to keep working and is not retested in L7 and L11. It is rerun only if a text field shows corrupted text.
