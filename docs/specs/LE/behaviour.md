# Lot LE - Behaviour
Purpose: state what the lot does, with every value, order and bound the implementation needs.
Status: draft, last reviewed 2026-12-25

## Behaviour
The app does not change: no screen, no production source, no library.

On every pull request and on every push to `v5`, the workflow `instrumented-tests` starts two jobs in parallel. Each one creates one emulator, runs its tests, then checks that tests ran.

| Check on GitHub | Emulator | Tests |
|---|---|---|
| `instrumented-tests` | API 37.2, the latest stable Android version | All of them: 11 at the end of this lot |
| `instrumented-tests-min-sdk` | API 26, the `minSdk` | Those that have `@MinSdkTest`: 5 at the end of this lot |

The five tests that get `@MinSdkTest` (Q2), and where the annotation is written:

| Test | The annotation is on |
|---|---|
| `AndroidKeystoreAeadDeviceTest.aSecondInstanceDecryptsWhatTheFirstEncrypted` and `aDeletedKeyGivesAGeneralSecurityException` | the class |
| `SessionStorageDeviceTest.theSavedFileIsDecryptedByANewInstance` | the class |
| `LoginFlowTest.aLoginThenALogoutAreShownOnEveryScreen` | the function |
| `SyncFlowTest.theListIsDownloadedAfterALogin` | the function |

The annotation is the first one of its declaration, above `@RunWith` or `@Test`, and it is imported (`import org.vndba.core.uitesting.MinSdkTest`).

A later lot gives `@MinSdkTest` to a test when what it proves can differ between Android versions: a branch on the API level, the Keystore, a file, a system component, or the main flow of a new feature. Step 1 writes this rule in [testing](../../process/testing.md).

## Parameters
| Name | Default | Unit | Meaning | Where configured |
|---|---|---|---|---|
| `api-level` of `instrumented-tests` | `37.2` | Android version | The latest stable version. It moves with `compileSdk` (`BUILD-2`), in the same pull request | `.github/workflows/instrumented-tests.yml` |
| `api-level` of `instrumented-tests-min-sdk` | `26` | Android version | The `minSdk`. It moves with `minSdk` (`BUILD-2`), in the same pull request | the same |
| `target` | `default` | system image | The AOSP image, without the Google applications | the same |
| `ram-size` | `4096M` | memory | The memory of the emulator | the same |
| `cores` | `4` | cores | The cores of the emulator | the same |
| SDK command-line tools | `24.0` | version | The version that creates the AVD. The lowest that works is 20.0 | the same |
| `timeout-minutes` | `30` | minutes | The limit of one job, unchanged | the same |

None of them is a remote key (`SPEC-16`): they configure the CI, and the app never reads them.

## States
| State | Behaviour |
|---|---|
| Loading | Not applicable: the lot has no screen |
| Empty | Not applicable: the lot has no screen |
| Error | Not applicable: the lot has no screen |
| Offline | Not applicable: the lot has no screen |
| Read-only | Not applicable: the lot has no screen |
| First run | Not applicable: the lot has no screen |

## Data and API
Not applicable: the lot touches neither data nor API. No instrumented test calls VNDB.

## Specification
### The task `checkInstrumentedTestResults`
1. The plugin fails with `vndba.instrumented.test.results is applied to the root project only` when it is applied to another project.
2. The task has the group `verification` and the description `Fails when the last run of the instrumented tests of :app executed no test (QUAL-10).`. Its `resultsDirectory` is `app/build/outputs/androidTest-results/connected` of the root project.
3. It reads every file under `resultsDirectory`, at any depth, whose name starts with `TEST-` and ends with `.xml`. A directory that does not exist gives no file.
4. `executedTests` parses each text with the XML parser of the JDK and counts the elements `testcase` that contain no element `skipped`. It returns the sum. A failed test counts: it ran.
5. `check` returns the first violation that applies, or an empty list.
6. With a violation, the task throws a `GradleException` whose message is `The instrumented test check failed:`, then one line ` - <violation>` per violation. Without one, it logs `Instrumented tests executed: <n>` at the level `lifecycle`.

```
check(reports):
  if reports is empty:
    return ["No TEST-*.xml report: the instrumented tests did not run (QUAL-10)"]
  if executedTests(reports) == 0:
    return ["The reports hold no executed test: the emulator or the filter ran nothing (QUAL-10)"]
  return []
```

### The rule `MinSdkTestFilter`
1. `annotationsOf` returns, in the order of the file, the group 1 of every match of the regular expression `testInstrumentationRunnerArguments\.annotation=([\w.]+)`.
2. `violations` first checks the number of filters. Then it looks for the name among the fully qualified names of the annotation classes that the production files of the module `core/uitesting` declare (`ArchitectureRules.productionFiles` and `ArchitectureRules.moduleOf`).

```
violations(workflow, scope):
  names = annotationsOf(workflow)
  if names.size != 1:
    return ["instrumented-tests.yml has <names.size> annotation filters, and exactly 1 is expected (QUAL-10)"]
  if names[0] is not a declared annotation class of core/uitesting:
    return ["instrumented-tests.yml filters on '<names[0]>', which :core:uitesting does not declare: the runner would ignore the filter (QUAL-10)"]
  return []
```

### Why each part of a job exists
| Part | What happens without it (measured, [references](references.md#prototypes-and-measurements)) |
|---|---|
| The step "Install the SDK command-line tools 24.0" | The AVD of API 37.2 gets `target=android-0`, and `system_server` aborts during the tests |
| `ram-size: 4096M` | With the tools 12.0 the emulator had 96 MB and did not boot in 600 s. The tools 24.0 give 2 GB, and the value no longer depends on them |
| The line `grep -x` | A wrong AVD fails later, with a system crash that does not name its cause |
| The step "Check that tests ran" | A run of 0 tests is green |
| `MinSdkTestFilterTest` | A filter on a renamed annotation is ignored: the 11 tests run on API 26 and the job is green |
