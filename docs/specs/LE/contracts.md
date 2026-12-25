# Lot LE - Contracts
Purpose: define exactly what the lot consumes and what it exposes, so that later lots depend on these names and on nothing else.
Status: draft, last reviewed 2026-12-25

## Consumes
| Source lot | Contract used | Where it is defined |
|---|---|---|
| L4 | The CI job `instrumented-tests`, a required check of `v5`, and the three test classes `AndroidKeystoreAeadDeviceTest`, `SessionStorageDeviceTest` and `LoginFlowTest` | `.github/workflows/instrumented-tests.yml`, `app/src/androidTest/kotlin/org/vndba/app/`, and [L4](../L4/steps.md) |
| L5 | The module `:core:uitesting`, the edge `androidTestImplementation(projects.core.uitesting)` of `:app`, and `SyncFlowTest` | [ADR 0030](../../decisions/0030-shared-instrumented-test-helpers.md) and [L5](../L5/contracts.md) |
| L0 | The shape of a guard: a plugin of `build-logic` with a pure rules object and a TestKit test, and a Konsist rule that takes its input as an argument | `build-logic/convention/src/main/kotlin/ScannerOutputPlugin.kt`, `app/src/test/kotlin/org/vndba/app/architecture/DtoNullabilityDocument.kt` |

## Exposes
### 1. The annotation `MinSdkTest`
Module `:core:uitesting`, file `core/uitesting/src/main/kotlin/org/vndba/core/uitesting/MinSdkTest.kt`, the whole file:
```kotlin
package org.vndba.core.uitesting

/**
 * An instrumented test that also runs on the `minSdk` in CI, on a class for all its tests or on one test (QUAL-10).
 * The filter of `.github/workflows/instrumented-tests.yml` names it, and the test runner reads it at run time.
 */
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class MinSdkTest
```
Guarantees:
1. A test that has it, or whose class has it, runs in both CI jobs. A test without it runs in `instrumented-tests` only.
2. It changes nothing in a local run without the filter: every test runs.

### 2. The workflow `instrumented-tests`
File `.github/workflows/instrumented-tests.yml`, the whole file:
```yaml
# The instrumented tests of `:app` on two emulators, on every pull request (QUAL-10, ADR 0013): all of them on the latest
# stable Android version, and those marked `@MinSdkTest` on the minSdk.
# No secret is used, and no test calls VNDB. This workflow never uses `pull_request_target` (SEC-9).
# `instrumented-tests` and `instrumented-tests-min-sdk` are required checks of `v5`, found by the name of the job: never
# rename them. No `paths` filter and no `if` on the job, because a required check that does not run leaves the pull
# request pending.
name: instrumented-tests

on:
  pull_request:
  push:
    branches:
      - v5

permissions:
  contents: read

concurrency:
  group: instrumented-tests-${{ github.workflow }}-${{ github.ref }}
  cancel-in-progress: true

jobs:
  instrumented-tests:
    name: ${{ matrix.name }}
    runs-on: ubuntu-24.04
    timeout-minutes: 30
    strategy:
      # The two emulators prove different things: a failure on one does not hide the result of the other.
      fail-fast: false
      matrix:
        include:
          - name: instrumented-tests
            api-level: '37.2'
            filter: ''
          # MinSdkTestFilterTest checks that the annotation exists: the test runner ignores a filter on an unknown one.
          - name: instrumented-tests-min-sdk
            api-level: '26'
            filter: -Pandroid.testInstrumentationRunnerArguments.annotation=org.vndba.core.uitesting.MinSdkTest
    steps:
      - name: Check out the repository
        uses: actions/checkout@3d3c42e5aac5ba805825da76410c181273ba90b1 # v7.0.1
        with:
          persist-credentials: false

      # BUILD-3: gradle/gradle-daemon-jvm.properties is the one source of the JDK version. The `tr` removes the
      # carriage return that a Windows checkout would leave in the value.
      - name: Read the JDK version
        id: jdk
        run: echo "version=$(sed -n 's/^toolchainVersion=//p' gradle/gradle-daemon-jvm.properties | tr -d '\r')" >> "$GITHUB_OUTPUT"

      - name: Set up the JDK
        uses: actions/setup-java@d1374f8ac74474200d16ef8ecee22c7ae7a51880 # v6.3.0
        with:
          distribution: temurin
          java-version: ${{ steps.jdk.outputs.version }}
          # As in `checks`: the dependency caches only, and a key that hashes this workflow.
          cache: gradle
          cache-dependency-path: |
            **/*.gradle*
            **/gradle-wrapper.properties
            gradle/*.versions.toml
            .github/workflows/instrumented-tests.yml

      # The runner image has the command-line tools 12.0. Below 20.0, avdmanager does not understand a version such as
      # 37.2 and writes `target=android-0`: the emulator then picks an old renderer, and Android crashes in a loop.
      - name: Install the SDK command-line tools 24.0
        run: |
          "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" "cmdline-tools;24.0"
          rm -rf "$ANDROID_HOME/cmdline-tools/latest"
          mv "$ANDROID_HOME/cmdline-tools/24.0" "$ANDROID_HOME/cmdline-tools/latest"

      # BUILD-2, gate G2: compileSdk is 37.2, which the runner image may not have.
      - name: Install the Android platform 37.2
        run: '"$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" "platforms;android-37.2"'

      # Without access to /dev/kvm the emulator has no hardware acceleration.
      - name: Open /dev/kvm to the runner user
        run: |
          echo 'KERNEL=="kvm", GROUP="kvm", MODE="0666", OPTIONS+="static_node=kvm"' | sudo tee /etc/udev/rules.d/99-kvm4all.rules
          sudo udevadm control --reload-rules
          sudo udevadm trigger --name-match=kvm

      # The first line of the script stops the job when the AVD does not have the version that was asked for.
      - name: Run the instrumented tests
        uses: ReactiveCircus/android-emulator-runner@a421e43855164a8197daf9d8d40fe71c6996bb0d # v2.38.0
        with:
          api-level: ${{ matrix.api-level }}
          target: default
          arch: x86_64
          cores: 4
          ram-size: 4096M
          script: |
            grep -x 'target=android-${{ matrix.api-level }}' "$HOME/.android/avd/test.ini"
            ./gradlew --no-build-cache --console=plain :app:connectedDebugAndroidTest ${{ matrix.filter }}

      # `connectedDebugAndroidTest` succeeds when no test runs.
      - name: Check that tests ran
        run: ./gradlew --no-build-cache --console=plain checkInstrumentedTestResults

      - name: Upload the test reports
        if: failure()
        uses: actions/upload-artifact@cf430e030ddbb5b0abf93d22962f4752f3646cd9 # v7.0.2
        with:
          name: ${{ matrix.name }}-reports
          path: app/build/reports/androidTests/
          retention-days: 14
```
Guarantees:
1. The check `instrumented-tests` runs every instrumented test of `:app` on API 37.2. The check `instrumented-tests-min-sdk` runs on API 26 the tests that have `MinSdkTest`.
2. Both checks appear on every pull request, whatever it changes. A failure of one leaves the other running.
3. Both emulators have the image `default` and the screen that `avdmanager` gives without a device profile: 320 x 640 pixels at 160 dpi, a compact window. A test reads its pixels with `captureToImage` on API 37.2 ([references](references.md#p3-the-command-line-tools-h4-h5)).

### 3. The task `checkInstrumentedTestResults`
Module `build-logic`, no package. File `build-logic/convention/src/main/kotlin/InstrumentedTestRules.kt`:
```kotlin
object InstrumentedTestRules {
    fun executedTests(reports: List<String>): Int

    fun check(reports: List<String>): List<String>
}
```
File `build-logic/convention/src/main/kotlin/InstrumentedTestResultsPlugin.kt`:
```kotlin
class InstrumentedTestResultsPlugin : Plugin<Project>

@DisableCachingByDefault(because = "It reads the reports of a run on a device")
abstract class CheckInstrumentedTestResults : DefaultTask() {
    @get:Internal
    abstract val resultsDirectory: DirectoryProperty

    @TaskAction
    fun check()
}
```
The plugin is registered in `build-logic/convention/build.gradle.kts`, between `scannerOutput` and `composeStabilityCheck`, under the name `instrumentedTestResults`, with the id `vndba.instrumented.test.results`. The root `build.gradle.kts` applies it after `id("vndba.scanner.output")`.

Guarantees:
1. `./gradlew checkInstrumentedTestResults` fails when the last run of `:app:connectedDebugAndroidTest` executed no test, and prints `Instrumented tests executed: <n>` when it executed one or more. The algorithm and the messages are in [behaviour](behaviour.md#the-task-checkinstrumentedtestresults).
2. The task runs no test and needs no device.

### 4. The rule `MinSdkTestFilter`
Module `:app`, unit tests, file `app/src/test/kotlin/org/vndba/app/architecture/MinSdkTestFilter.kt`:
```kotlin
package org.vndba.app.architecture

object MinSdkTestFilter {
    fun annotationsOf(workflow: String): List<String>

    fun violations(
        workflow: String,
        scope: KoScope,
    ): List<String>
}
```
Guarantees:
1. The annotation that the workflow filters on exists in `:core:uitesting`. The rule is in [behaviour](behaviour.md#the-rule-minsdktestfilter).
2. It has no number in the list of the architecture tests, like `DtoNullabilityDocument`: the number 22 stays free for lot L6.

## Invariants
| ID | Invariant (always true) | Tested by |
|---|---|---|
| LE-I1 | A CI job that executes no instrumented test is red | `InstrumentedTestRulesTest` and `InstrumentedTestResultsTaskTest` in [tests](tests.md#tests) |
| LE-I2 | The workflow has exactly one annotation filter, and it names an annotation class of `:core:uitesting` | `MinSdkTestFilterTest` in [tests](tests.md#tests) |
| LE-I3 | The tests run only on an AVD whose version is the `api-level` of the job | The first line of the script of the workflow, in [tests](tests.md#tests) |
