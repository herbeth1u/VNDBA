# Lot LE - Tests and acceptance
Purpose: list the tests, the edge cases, the acceptance criteria, the measurements and the gates of the lot.
Status: draft, last reviewed 2026-12-25

## Tests
### Test levels
| Level | Decision | Tests and step, or reason |
|---|---|---|
| Architecture tests | Planned | `MinSdkTestFilterTest`: the filter of the workflow names an annotation that exists (step 4). The existing rules run without a change |
| Guards | Planned | `checkInstrumentedTestResults` with its faulty samples (step 3) |
| JVM unit tests | Planned | `InstrumentedTestRulesTest` in `build-logic` (step 3) |
| DAO tests on the JVM | Not planned | The lot has no entity, no DAO and no query. Nothing is at risk |
| Koin tests | Not planned | The lot changes no Koin module and no class that Koin creates. Nothing is at risk |
| Contract tests | Not planned | The lot sends no request. Nothing is at risk |
| Robolectric tests | Not planned | The project has none, and the library is not in the version catalog. The instrumented tests run on both real Android versions. Step 1 writes the rule for a later one (Q3) |
| Instrumented Compose tests | Planned | No new test. The 11 existing ones run on API 37.2, and the 5 marked in step 2 on API 26, in the two jobs of step 4 |
| Journeys | Not planned | The lot changes nothing that the user sees. Nothing is at risk |

### Test list
`InstrumentedTestRulesTest` and `InstrumentedTestResultsTaskTest` have no package, like the other tests of `build-logic`. `InstrumentedTestResultsTaskTest` follows `ScannerOutputTaskTest`: a `TemporaryFolder`, a sample project that applies `vndba.instrumented.test.results`, and `GradleRunner` with `withPluginClasspath()`. Its sample report is `app/build/outputs/androidTest-results/connected/debug/TEST-emulator-5554-_app-.xml`.

`MinSdkTestFilterTest` follows `DtoNullabilityDocumentTest`: the workflow is `File("../.github/workflows/instrumented-tests.yml")`, and a sample is one file `core/uitesting/src/main/kotlin/A.kt` in a `TemporaryFolder`, read with `Konsist.scopeFromExternalDirectory`.

| Test | File | Verifies | Cites |
|---|---|---|---|
| `InstrumentedTestRulesTest.testsAreCountedOverEveryReport` | `build-logic/convention/src/test/kotlin/InstrumentedTestRulesTest.kt` | Two reports with 2 and 1 `testcase`, one of them with a `failure`, give 3 and no violation | LE-I1 |
| `InstrumentedTestRulesTest.aSkippedTestIsNotCounted` | the same | A report with one `testcase` and one `testcase` that contains `skipped` gives 1 | LE-I1 |
| `InstrumentedTestRulesTest.noReportIsAViolation` | the same | An empty list gives the violation "No TEST-*.xml report" alone | LE-I1 |
| `InstrumentedTestResultsTaskTest.aRunWithATestPasses` | `build-logic/convention/src/test/kotlin/InstrumentedTestResultsTaskTest.kt` | One `testcase`: the build succeeds and prints `Instrumented tests executed: 1` | LE-I1 |
| `InstrumentedTestResultsTaskTest.aRunWithoutATestFails` | the same | The report `<testsuites />`: the build fails and prints "hold no executed test" | LE-I1, `QUAL-7` |
| `InstrumentedTestResultsTaskTest.aRunWithSkippedTestsOnlyFails` | the same | One `testcase` that contains `skipped`: the build fails and prints "hold no executed test" | LE-I1, `QUAL-7` |
| `InstrumentedTestResultsTaskTest.aMissingReportFails` | the same | No results directory: the build fails and prints "did not run" | LE-I1, `QUAL-7` |
| `MinSdkTestFilterTest.theFilterOfTheWorkflowNamesAnAnnotationOfTheProject` | `app/src/test/kotlin/org/vndba/app/architecture/MinSdkTestFilterTest.kt` | The real workflow and `Konsist.scopeFromProject()` give no violation | LE-I2 |
| `MinSdkTestFilterTest.aFilterOnAnAnnotationThatExistsPasses` | the same | A filter on `org.a.Marked` and a sample that declares `annotation class Marked` in `org.a` give no violation | LE-I2 |
| `MinSdkTestFilterTest.aFilterOnAnUnknownAnnotationFails` | the same | A filter on `org.a.Renamed` and the same sample give one violation that names `org.a.Renamed` | LE-I2, `QUAL-7` |
| `MinSdkTestFilterTest.aFilterOnAClassThatIsNotAnAnnotationFails` | the same | A filter on `org.a.Marked` and a sample with `class Marked` give one violation that names `org.a.Marked` | LE-I2, `QUAL-7` |
| `MinSdkTestFilterTest.aWorkflowWithoutAFilterFails` | the same | A text without a filter gives one violation with "0 annotation filters" | LE-I2, `QUAL-7` |
| `MinSdkTestFilterTest.aWorkflowWithTwoFiltersFails` | the same | A text with two filters gives one violation with "2 annotation filters" | LE-I2, `QUAL-7` |
| The line `grep -x` of the script | `.github/workflows/instrumented-tests.yml` | The job stops before Gradle when `test.ini` does not have the version of the job. Its faulty sample ran on GitHub with the tools 12.0 and was red ([P4](references.md#p4-the-candidate-workflow-h6-h7)) | LE-I3, `QUAL-7` |

## Edge cases
| Case | Expected behaviour | Test |
|---|---|---|
| The filter matches no test | Gradle is green with a report that holds no test, then `checkInstrumentedTestResults` fails | `InstrumentedTestResultsTaskTest.aRunWithoutATestFails` |
| The annotation is renamed or moved, and the workflow is not | `checks` is red | `MinSdkTestFilterTest.aFilterOnAnUnknownAnnotationFails` |
| The emulator runs nothing and Gradle is green | the job is red | `InstrumentedTestResultsTaskTest.aRunWithoutATestFails` |
| Every test is skipped by an assumption | the job is red | `InstrumentedTestResultsTaskTest.aRunWithSkippedTestsOnlyFails` |
| A test fails | the job is red at the step "Run the instrumented tests", the next step does not run, the reports are uploaded | none: the behaviour of Gradle and of GitHub Actions |
| `checkInstrumentedTestResults` runs locally before any instrumented test | it fails with "did not run" | `InstrumentedTestResultsTaskTest.aMissingReportFails` |
| The runner image ships the tools 24.0 as `latest` | The step replaces `latest` with the same version, or `mv` finds no folder `24.0` and the job is red. In the second case, a pull request removes the step | none: it cannot be run before such an image exists |
| The two jobs fail together | two artifacts, `instrumented-tests-reports` and `instrumented-tests-min-sdk-reports`, without a name conflict | none: the names differ in the workflow |

## Acceptance criteria
1. `./gradlew spotlessCheck detekt checkModuleGraph`, then `./gradlew clean`, then `./gradlew --no-build-cache checkComposeStability --strict test assembleDebug` pass, as three separate invocations.
2. `actionlint .github/workflows/*.yml` gives no finding.
3. On the pull request, the check `instrumented-tests` is green and its log has `target=android-37.2` and `Instrumented tests executed: 11`.
4. On the pull request, the check `instrumented-tests-min-sdk` is green and its log has `target=android-26` and `Instrumented tests executed: 5`.
5. The pull request shows exactly these two checks for the workflow, with these names.
6. The owner has added `instrumented-tests-min-sdk` to the required checks of `v5` before the merge (step 5).

## Measurements
| Measurement | Method | Threshold | Replayed in step |
|---|---|---|---|
| M1: total duration of each of the two jobs | The figures of `gh run view <run> --json jobs`, from `startedAt` to `completedAt`: the first run of the pull request, then one `gh run rerun` of it, in seconds, GitHub runner, emulator, indicative | Alert level, reported to the owner and never a failure (`TEST-11`): more than 600 s for one job. The reference is [P4](references.md#p4-the-candidate-workflow-h6-h7) | 5 |

## Gates
| Gate | Check | Fallback |
|---|---|---|
| G5, every guard fails on a faulty sample (`QUAL-7`) | The rows of the test list that cite `QUAL-7` | Fix the guard |
