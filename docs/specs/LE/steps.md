# Lot LE - Steps
Purpose: list the work in the order it is done, precisely enough to be coded without a design choice.
Status: draft, last reviewed 2026-12-25

## Steps
1. Documents: the amended decision and rules. Pull request 1.
   Files: `docs/decisions/0013-quality-gates.md` (changed), `docs/architecture/quality-gates.md` (changed), `docs/architecture/modules.md` (changed), `docs/process/testing.md` (changed), `docs/roadmap.md` (changed), `docs/process/lots.md` (changed).
   No decision record is created: the lot amends ADR 0013, and the number 0031 stays free. The texts are in [Texts of step 1](#texts-of-step-1).
   Done when: `python3 -I config/specs/lint_specs.py .` followed by each folder of `docs/specs/` that is not exempt gives zero finding, because the job `specs` checks them all when `testing.md` changes.
2. The annotation and the five marked tests. Pull request 1.
   Files: `core/uitesting/src/main/kotlin/org/vndba/core/uitesting/MinSdkTest.kt` (created), `app/src/androidTest/kotlin/org/vndba/app/AndroidKeystoreAeadDeviceTest.kt` (changed), `app/src/androidTest/kotlin/org/vndba/app/SessionStorageDeviceTest.kt` (changed), `app/src/androidTest/kotlin/org/vndba/app/LoginFlowTest.kt` (changed), `app/src/androidTest/kotlin/org/vndba/app/SyncFlowTest.kt` (changed).
   Symbols: `MinSdkTest`, defined in [contracts](contracts.md#1-the-annotation-minsdktest). The places are in [behaviour](behaviour.md#behaviour). No build file changes.
   Done when: `./gradlew :app:compileDebugAndroidTestKotlin` passes.
3. The guard on a run without a test. Pull request 1.
   Files: `build-logic/convention/src/main/kotlin/InstrumentedTestRules.kt` (created), `build-logic/convention/src/main/kotlin/InstrumentedTestResultsPlugin.kt` (created), `build-logic/convention/src/test/kotlin/InstrumentedTestRulesTest.kt` (created), `build-logic/convention/src/test/kotlin/InstrumentedTestResultsTaskTest.kt` (created), `build-logic/convention/build.gradle.kts` (changed), `build.gradle.kts` (changed).
   Symbols: `InstrumentedTestRules`, `InstrumentedTestResultsPlugin`, `CheckInstrumentedTestResults`, defined in [contracts](contracts.md#3-the-task-checkinstrumentedtestresults).
   Done when: `./gradlew :build-logic:convention:test --tests "InstrumentedTest*"` passes with 7 tests.
4. The workflow and the guard on its filter. Pull request 1.
   Files: `.github/workflows/instrumented-tests.yml` (changed: replaced by the text of the contract), `app/src/test/kotlin/org/vndba/app/architecture/MinSdkTestFilter.kt` (created), `app/src/test/kotlin/org/vndba/app/architecture/MinSdkTestFilterTest.kt` (created).
   Symbols: `MinSdkTestFilter`, defined in [contracts](contracts.md#4-the-rule-minsdktestfilter).
   Done when: `./gradlew :app:testDebugUnitTest --tests "*MinSdkTestFilterTest*"` passes with 6 tests, and `actionlint .github/workflows/*.yml` gives no finding.
5. The pull request, the measurement and the required check. Pull request 1.
   Files: `docs/specs/LE/errata.md` (changed if a correction was made).
   In this order: open the pull request; read the criteria 3 to 5 of [tests](tests.md#acceptance-criteria) in its two jobs; rerun the workflow once and write the figures of M1 in the body; ask the owner to add the check `instrumented-tests-min-sdk`, source "GitHub Actions", to the required checks of the ruleset of `v5`, after its first green run and before the merge. The implementer never changes the settings of GitHub.
   Done when: every criterion of [tests](tests.md#acceptance-criteria) holds.

### Texts of step 1

#### `docs/decisions/0013-quality-gates.md`
- In "Decision", the words "on an emulator (`QUAL-10`; the blocking job is Decided" become "on two emulators (`QUAL-10`; the blocking jobs are Decided".
- The item that starts with "Whether instrumented tests on an emulator block merges" ends with this new text: "Amended by the owner on 2026-12-25 (lot LE): all the instrumented tests run on the latest stable Android version, API 37.2, in the job `instrumented-tests`, and those that have `@MinSdkTest` run on the `minSdk`, API 26, in the job `instrumented-tests-min-sdk`. Both block. The version of the first moves with `compileSdk`, and the one of the second with `minSdk`."

#### `docs/architecture/quality-gates.md`
- `QUAL-10`, the rule: "Agent "journeys" are local checks, not blocking CI tests. The instrumented tests run in CI in two blocking jobs, required checks of `v5`: `instrumented-tests` runs all of them on the latest stable Android version (API 37.2), and `instrumented-tests-min-sdk` runs those that have `@MinSdkTest` on the `minSdk` (API 26). A job that executes no test fails (`checkInstrumentedTestResults`) (owner, 2026-12-23 and 2026-12-25)." Its status does not change.
- "Where each check runs", the row "Instrumented tests on an emulator", third column: "yes, blocking, in the workflow `instrumented-tests` (lots L4 and LE): all on API 37.2, those with `@MinSdkTest` on API 26".
- The status line under this table, after "159 and 207 s with it).": "Since lot LE, median 4.4 min and maximum 4.9 min with the Gradle cache (5 runs), 6.0 to 6.7 min without it (4 runs) (`instrumented-tests`, 11 tests), and median 3.2 min and maximum 4.0 min with the Gradle cache (5 runs), 4.8 to 6.6 min without it (5 runs) (`instrumented-tests-min-sdk`, 5 tests), on GitHub, 2026-12-25, emulator, indicative."

#### `docs/architecture/modules.md`
- The description of `:core:uitesting` becomes: "helpers of the instrumented Compose tests and the annotation MinSdkTest, generic (Android, test code only)".

#### `docs/process/testing.md`
- "Test pyramid", the row "Instrumented Compose tests", last column: "Local, and CI in two blocking jobs (`QUAL-10`)".
- "Which tests run when", the row "Pull request CI (`instrumented-tests`)", second column: "All instrumented tests on API 37.2, and those that have `@MinSdkTest` on API 26, on emulators, in two blocking jobs (`QUAL-10`)".
- "Commands", two rows after "Instrumented tests (`:app`), on an emulator only". The first: "Instrumented tests of the `minSdk`, on an emulator with API 26" and "The command above, with `"-Pandroid.testInstrumentationRunnerArguments.annotation=org.vndba.core.uitesting.MinSdkTest"` at its end". The second: "Verdict on the last run of the instrumented tests: it fails when no test ran (`QUAL-10`)" and "`./gradlew checkInstrumentedTestResults`".
- "Shared test code", the row of `androidTestImplementation(projects.core.uitesting)`, last column: "`TIMEOUT_MILLIS`, `button`, `openTab`, `waitFor`, `waitForDisplayed`, `click`, and the annotation `MinSdkTest`".
- "Robolectric policy", a last item: "A Robolectric test runs on the Android version of the CI job `instrumented-tests` (owner, 2026-12-25). There is none today. If the Robolectric version of the project does not support that Android version, ask the owner."
- "Emulator tests", the item that starts with "Instrumented tests run in CI in a blocking job" is replaced by these two items. The first: "Instrumented tests run in CI in two blocking jobs (`QUAL-10`). `instrumented-tests` runs all of them on API 37.2: median 4.4 min and maximum 4.9 min with the Gradle cache (5 runs), 6.0 to 6.7 min without it (4 runs) with 11 tests. `instrumented-tests-min-sdk` runs those that have `@MinSdkTest` on API 26: median 3.2 min and maximum 4.0 min with the Gradle cache (5 runs), 4.8 to 6.6 min without it (5 runs) with 5 tests (GitHub, 2026-12-25, emulator, indicative). The screen of both emulators is 320 x 640 pixels at 160 dpi." The second: "Give `@MinSdkTest` to a test, or to its class, when what it proves can differ between Android versions: a branch on the API level, the Keystore, a file, a system component, or the main flow of a new feature."
- "Emulator tests", the last item: "No physical phone is available. Predictive back and foldables are not verified. On API 26, only the tests that have `@MinSdkTest` are verified."
- "Emulator tests", a new item after it:

```markdown
- An AVD with an Android version that has a minor number, such as 37.2, is created with the SDK command-line tools 20.0 or later. An older `avdmanager` writes `target=android-0` in its `.ini` file, and Android then crashes during the tests ([references of lot LE](../specs/LE/references.md#p3-the-command-line-tools-h4-h5)).
```

#### `docs/roadmap.md`
- In the ordered list, after the row L5: Lot "LE", Title "CI emulators", Needs "L5", Gates checked "-", Group "Parallel". In the row L6, the needs become "L1, LE".
- In the dependency graph, after the line that starts with "            L1 ---------+-> L4": "            L5 -> LE (CI emulators) -> L6".
- In "Lots that can run in parallel", the list starts with "LP, LL, LE, L6".

#### `docs/process/lots.md`
- In the section of L6, the needs become "L1, LE".

## Pull requests
| PR | Steps | Content | Reviewable alone because |
|---|---|---|---|
| 1 | 1 to 5 | The documents, the annotation, the two guards and the workflow | The parts prove each other: the filter guard reads the workflow and the annotation, and the two jobs run on the pull request itself |
