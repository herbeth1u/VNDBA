# Quality gates

Purpose: define the automated checks, where each one runs, and the gates a lot must pass.
Status: draft for 5.0.0, last reviewed 2026-12-14

## Rules
| ID | Rule | Status |
|---|---|---|
| QUAL-1 | Architecture rules are Konsist 0.18.1 tests in `src/test` of `:app`, run alone by a test filter in continuous integration. See [dependency rules](dependency-rules.md). | Decided; Measured |
| QUAL-2 | Koin is checked by a manual "resolve everything" test (mandatory) and by `Module.verify()`, which is `@KoinExperimentalAPI` and used in tests only. | Decided; Measured |
| QUAL-3 | Formatting is Spotless 8.12.0 with ktlint 1.8.0 (`ktlint_official`, 120 columns), `.editorconfig` with LF, `.gitattributes` with `* text=auto eol=lf`. The one exception is `*.bat`, which is CRLF (`[*.bat]` in `.editorconfig`, `*.bat text eol=crlf` in `.gitattributes`) because `gradlew.bat` must stay CRLF. | Decided |
| QUAL-4 | Static analysis is Detekt 1.23.8, the last stable version. Detekt 1.x is not compatible with a JDK above 21, which is why the project uses JDK 21 ([ADR 0005](../decisions/0005-one-jdk-21-one-source-of-truth.md)). | Measured; Open (Kotlin 2.4 and 2.5 syntax) |
| QUAL-5 | Compose stability is checked by a custom Gradle task over the compiler reports: every composable parameter reported `stable`, every `*UiState` class stable, run with `--no-build-cache`. | Decided; Measured |
| QUAL-6 | In continuous integration, a module that contains `@Composable` sources and has an empty or missing stability report fails the check. | Recommended |
| QUAL-7 | Every guard must fail on a violating sample, not only pass on the project (gate G5). | Decided |
| QUAL-8 | Test stack: JUnit 4.13.2, `kotlinx-coroutines-test`, Turbine 1.2.1, `koin-test`, `mockwebserver3` 5.5.1, mockk 1.14.13 (prefer fakes), Robolectric 4.18.1 only when justified. | Decided |
| QUAL-9 | The F-Droid scanner runs in APK mode in continuous integration, with `--exit-code`. In APK mode its JSON is empty (or `{}`) and the problems are only in its log, so the verdict reads the exit code, the JSON and the log together (`checkScannerOutput`). | Decided; Measured on a clean APK (2026-12-15); Open (the flagged-APK control is the job `scanner-control` of the `release` workflow, written and not yet run) |
| QUAL-10 | Agent "journeys" are local checks, not blocking CI tests. The instrumented tests run in CI in two blocking jobs, required checks of `v5`: `instrumented-tests` runs all of them on the latest stable Android version (API 37.2), and `instrumented-tests-min-sdk` runs those that have `@MinSdkTest` on the `minSdk` (API 26). A job that executes no test fails (`checkInstrumentedTestResults`) (owner, 2026-12-23 and 2026-12-25). | Measured (journeys); Decided (instrumented tests) |
| QUAL-11 | While working, run the tests that concern the change. Before a pull request, run all tests and all guards. | Decided |

## Tools and what was measured
Timings are wall-clock on a small spike, indicative only.

| Tool | Version | Result and cost |
|---|---|---|
| Konsist | 0.18.1 | Works on AGP 9.5.3 and Kotlin 2.5.0. 13 tests took 3.6 s, Koin tests 0.7 s. It reads sources, not the dependency graph. |
| Koin `verify()` | 4.2.2 | Needs `extraTypes` for runtime parameters (`SavedStateHandle`, `Context`). Each module must `includes` what it needs. A module that lacks an `includes` fails with a missing-definition error (proven by a negative control). |
| Spotless + ktlint | 8.12.0 + 1.8.0 | `spotlessCheck` 1.8 s warm. |
| Detekt | 1.23.8 | 3 to 11 s. Runs on Kotlin 2.5.0 sources; type-resolution tasks were not tried. |
| Compose stability task | custom | 15 to 30 s (it needs a fresh Kotlin compile). |
| fdroidserver scanner | 2.4.6 | APK mode catches what the source mode does not. In APK mode the JSON is empty (measured in CI) and the problems are only logged (see below). |

### Spotless and ktlint
- `.editorconfig`: `ktlint_code_style = ktlint_official`, `max_line_length = 120`, `ktlint_function_naming_ignore_when_annotated_with = Composable`, `ktlint_standard_filename = disabled` (previews and small composables share a file), `end_of_line = lf`.
- Pitfalls: a lint error that cannot be auto-fixed (a string literal over 120 characters) makes `spotlessApply` fail and stops formatting. A per-path `.editorconfig` section for tests did not take effect through Spotless 8.12. The spike disabled the max-line-length rule project-wide and relied on Detekt's `MaxLineLength` for main code. A clean per-source-set rule is unsolved.
- Windows: files must be LF, otherwise `spotlessCheck` fails. Spotless's configuration-cache reuse does not track `.editorconfig` edits: run once with `--no-configuration-cache` after editing it.
- ktfmt (0.64) also works but formats differently and cannot be mixed with ktlint. It is not used.

### Detekt
- `buildUponDefaultConfig = true`, config in `config/detekt/detekt.yml`. `FunctionNaming` and `MagicNumber` ignore `@Composable`; `UnusedPrivateMember` ignores `@Preview`. `InvalidPackageDeclaration` requires packages that match folders.
- Detekt 1.23.8 bundles an older Kotlin compiler than 2.5.0. Lot L0 tested the newer syntax with `SyntaxSample.kt` in `:core:common`: guard conditions in `when`, multi-dollar interpolation, non-local `break` and explicit backing fields all parse (Detekt passes, Kotlin 2.5.0). Other new forms are checked the same way before they are adopted. Detekt 2.0 and Konsist 1.0 exist only as pre-releases and are not used.

### Compose stability task
- Reports are written per task to `<module>/build/compose_reports/<taskName>`, set as a compiler argument on every Kotlin compile task. Without a per-task directory the unit-test compile overwrote the main report.
- A composable that is restartable but not skippable fails. A parameter line not starting with `stable` (or `unused stable`) fails. A class matching `.*UiState` reported `unstable` fails.
- Reports are incremental: only recompiled files are reported, so a local run after an incremental compile can pass vacuously. CI runs on a fresh checkout and complete compile. Empty reports locally are acceptable (nothing recompiled). Do not use `-Pkotlin.incremental=false`: it is not needed.
- Measured (Kotlin 2.5.0, emulator-independent): a composable parameter line starts with `stable` or `unstable` only when the compiler knows the answer on the spot. `List<String>` and a class declared in another file of the same module have no prefix at all. So "every parameter reported `stable`" is not testable on the composable report alone: the task resolves a line without prefix against the `*-classes.txt` report of the same module, and it passes only when that report lists the class as `stable`. `List` is not listed there, so it fails. `ImmutableList<X>` has no prefix either when `X` is declared in another file of the module: the task then resolves `X` in its place, and a list of an unstable class still fails.
- After an incremental compile the class report lacks the classes of the files that were not recompiled. The task then reports the type as incomplete: a warning locally, a failure with `--strict` (also set by `CI=true`). Before a verdict that counts, run `clean` first.
- A build cache hit leaves the report files missing or empty (deduced, to verify with a real hit), hence `--no-build-cache` for this step.

### Koin tests
- Pattern: `koinApplication { allowOverride(true); modules(appModule); modules(testOverrides) }` and `koin.get<...>()` for each Repository and ViewModel; `includes` of the same module twice creates no duplicate.
- `KoinTestRule` is `org.koin.test.KoinTestRule`. ViewModel tests need `Dispatchers.setMain(UnconfinedTestDispatcher())`, which `MainDispatcherRule` of `:core:testing` does.

## Where each check runs
| Check | Local while working | Pull request CI (`checks`) | Release CI (tag) |
|---|---|---|---|
| Spotless | on request | yes | no |
| Detekt | on request | yes | no |
| Konsist architecture tests | affected tests | yes, alone, by filter | no |
| Unit tests | affected tests | yes, all | no |
| Compose stability task | on request, with `--no-build-cache` | yes, with `--no-build-cache` | no |
| Koin tests | with the unit tests | yes | no |
| Unsigned release build and scanner in APK mode (`release-build`) | on request | yes | no |
| Signed release build, release asset | never | no | yes |
| Reproducibility job (`fdroid build` and `apksigcopier`) | no | no | yes, and on demand |
| Instrumented tests on an emulator | on request | yes, blocking, in the workflow `instrumented-tests` (lots L4 and LE): all on API 37.2, those with `@MinSdkTest` on API 26 | not decided |
| Journeys (agent-driven) | yes, local | no | no |
Status: Recommended for this distribution. The three workflows `checks`, `release-build` and `release` are written (lot L0), and `instrumented-tests` (lot L4). Measured: `instrumented-tests` lasts median 3.0 min, maximum 6.2 min (5 runs on GitHub, 2026-12-23: 374 s without the Gradle cache, then 178, 173, 159 and 207 s with it). Since lot LE, median 4.4 min and maximum 4.9 min with the Gradle cache (5 runs), 6.0 to 6.7 min without it (4 runs) (`instrumented-tests`, 11 tests), and median 3.2 min and maximum 4.0 min with the Gradle cache (5 runs), 4.8 to 6.6 min without it (5 runs) (`instrumented-tests-min-sdk`, 5 tests), on GitHub, 2026-12-25, emulator, indicative. `release` passes `actionlint` and has not run yet.

## Gates
| Gate | What | Where checked | If it fails | Status |
|---|---|---|---|---|
| G1 | F-Droid scanner on the full stack | before the rewrite | - | Passed |
| G2 | A local `fdroid build` works; platform 37.2 is downloadable | Lot L0 | Older Compose BOM; `sudo:` lines for the JDK | Passed on 2026-12-15: a local `fdroid build` (WSL, fdroidserver 2.4.6) succeeded and gave the same APK as `assembleRelease`; platform 37.2 installs with `sdkmanager` on Linux, see [release](../process/release.md#gates-g2-and-g3-on-the-skeleton-lot-l0). The JDK and platform of the F-Droid build server stay Open until lot L16 |
| G3 | Reproducible build on the skeleton, then on the real app | Lots L0 and L16 | Track down the source | Skeleton: Passed (two folders, then the job `reproducibility` of `release`: the F-Droid APK with the release signature has the SHA-256 of the signed release APK, and `mapping.txt` is identical, [release](../process/release.md)); real app: Open |
| G4 | The PostHog event upload works under OkHttp 5.5.1 | Lot LT | Pin OkHttp 4.12.1 | Passed on 2026-12-26: `PostHogCaptureTest` receives the event on a local server (JVM). The recipe of step 7 of lot LT replays it on the real service |
| G5 | Every guard fails on a faulty sample | Lot L0 | Fix the rule | Open |
| G6 | `@Preview` renders in Android Studio | Lot L1 | A dedicated test module | Design system: Passed (2026-12-15, L1 pull request 2: every preview of `:domain:designsystem` rendered, light and dark, with the Android Studio render tool); Shell: Passed (2026-12-15, L1 pull request 3: the previews of `:feature:vnlist` (list and detail placeholder), `:feature:search`, `:feature:explore` and `:feature:settings` rendered, light and dark, with the Android Studio render tool) |
| G7 | Results of the design-verification spikes | Done | - | Passed |
A gate applies to the lot that lists it; the [roadmap](../roadmap.md) repeats them.

## Open points
- Per-source-set `max-line-length`.
- Detekt on newer Kotlin syntax and type-resolution tasks.
- Whether the release CI runs the instrumented tests, and the CI durations of `checks` and `release-build` (not measured on GitHub; the durations of `release` are in [release](../process/release.md)).
