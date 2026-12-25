# Lot LE - References
Purpose: keep the evidence behind the lot (hypotheses, prototypes, measurements, rejected options, sources), read only on demand.
Status: draft, last reviewed 2026-12-25

## Hypotheses
| ID | Hypothesis (a sentence that can be false) | Confirmed if | Result |
|---|---|---|---|
| H1 | The 11 tests pass on API 37.2 with the workflow of L4 and only another `api-level` | One run is green with 11 tests | False (P1): no boot in 600 s, then crashes of `system_server`. Decided |
| H2 | The test runner fails when its annotation filter names an unknown class | A run with such a name is red | False (P2): the filter is ignored, 11 tests run and the job is green. This is why `MinSdkTestFilter` exists. Decided |
| H3 | Gradle fails when the filter matches no test | A run with an annotation that no test has is red | False (P2): green with 0 tests. This is why `checkInstrumentedTestResults` exists. Decided |
| H4 | The crash on API 37.2 comes from the renderer or from the system image | Another `-gpu` value, or another image with the same tools, passes | False for the renderer (P1): three `-gpu` values crash. The image `aosp_atd` passes with the old tools, but the cause is H5. Decided |
| H5 | The crash comes from the version of `avdmanager` that creates the AVD | The image `default` passes with newer tools, and nothing else changes | Confirmed (P3). Decided |
| H6 | The final workflow is stable | 5 runs of each job are green with 11 and 5 tests | Confirmed with the Gradle cache (P4). Decided |
| H7 | Each guard of the workflow is red on its faulty sample | An empty filter and the old tools are both red | Confirmed (P4). Decided |
| H8 | One matrix job gives two checks with fixed names | The check-runs API lists `instrumented-tests` and `instrumented-tests-min-sdk` | Confirmed (P4). Decided |

## Prototypes and measurements
Method of all: a throwaway branch `proto/LE` (Q1) with a workflow that ran on it only, on the GitHub runner `ubuntu-24.04`, 2026-12-25, without a secret and without a pull request. The branch is deleted at the end of the work. Every duration is the total of one job, one run each when no count is given, emulator, indicative.

### P1 API 37.2 with the command-line tools of the runner image (H1, H4)
| Configuration of the emulator | Result |
|---|---|
| Image `default`, defaults of the action | No boot in 600 s: the emulator had 96 MB of memory |
| Image `default`, 4096M, also with 4 cores and with a `pixel_6` profile | Boot in 22 to 29 s, then red: `system_server` aborts |
| Image `default`, `-gpu` with `swiftshader_indirect`, `swiftshader`, `lavapipe` | Red: the same abort |
| Image `google_apis` | Green with 0 tests |
| Image `aosp_atd` | Green, 11 tests, 269 s |

The abort is in `GoldfishMapper::readFromHost` (`mapper.ranchu.so`), in a thread that takes the snapshot of a task. The mapper needs `ReadColorBufferDma`, which the emulator did not offer.

### P2 The filter (H2, H3)
| Filter on API 26 | Result |
|---|---|
| The annotation, on 4 tests | Green, 4 tests, 213 s |
| A class name that does not exist | Green, 11 tests, 258 s |
| An annotation that exists and that no test has | Green, 0 tests |

### P3 The command-line tools (H4, H5)
The runner image has the command-line tools 12.0. Their `avdmanager` does not parse `37.2` and writes `target=android-0` in the `.ini` file of the AVD. The emulator then takes the features of an old Android version. With the tools below, the file has `target=android-37.2`, and the logs hold no fatal signal and no abort of the mapper.

The run had the 11 tests and one throwaway test that read the pixels of a screen with `captureToImage`: it found 264 to 267 colours, so the image is drawn.

| Tools | Image, cores, memory | Result |
|---|---|---|
| 22.0 | `default`, 4, 4096M | Green, 12 tests, 244 s |
| 24.0 | `default`, 4, 4096M | Green, 12 tests, 234 s, boot in 23 s |
| 24.0 | `default`, 2, 2048M | Green, 12 tests, 274 s |
| 24.0 | `aosp_atd` | Green, 12 tests, 277 s |
| 24.0 | `google_apis` | Red, 397 s: `SyncFlowTest.theListIsDownloadedAfterALogin` failed after 31 s |

- The screen of all of them was 320 x 640 pixels at 160 dpi.
- Not tested: `captureToImage` on API 26; the version 20.0 of the tools, which is the lowest that reads a minor version according to the sources below.

### P4 The candidate workflow (H6, H7)
The workflow of [contracts](contracts.md#2-the-workflow-instrumented-tests), with 5 copies of each job and 2 faulty samples in parallel. The first attempt had no Gradle cache, the second one had it.

| Job | Without the cache | With the cache |
|---|---|---|
| `instrumented-tests`, API 37.2, 11 tests | 396, 400, 386, 358 s, and one red | 292, 283, 243, 262, 245 s: median 262 s, maximum 292 s |
| `instrumented-tests-min-sdk`, API 26, 5 tests | 292, 285, 388, 397, 290 s | 238, 199, 193, 188, 179 s: median 193 s, maximum 238 s |
| Faulty: a filter that matches no test | Red by `checkInstrumentedTestResults`, 401 s | The same, 168 s |
| Faulty: the tools 12.0 with API 37.2 | Red by `grep -x`, 87 s | The same, 91 s |

- The red job stopped after 114 s, before any test: Maven Central did not serve the Kotlin Gradle plugin. Twelve jobs without a cache were downloading at the same time.
- `checkInstrumentedTestResults` took 2 to 3 s.
- The guards of steps 3 and 4 and their 13 tests passed locally in the prototype.
- The copy that ran differs from the workflow of the contract in its trigger (a push to the branch), its `concurrency`, the number of entries of the matrix and the upload of the reports.
- Not tested: these four parts in their final form, and `actionlint` on the final file. The criteria 2 to 5 of [tests](tests.md#acceptance-criteria) check them.

## Rejected options
- The image `aosp_atd`: rejected, it does not guarantee hardware rendering and leaves out SystemUI, and later lots check pixels and system bars.
- The image `google_apis`: rejected, the slowest, and one test failed on it.
- Another `-gpu` value: rejected, it does not remove the crash (P1).
- The runner `ubuntu-26.04`, whose image has newer tools: rejected, the other workflows use `ubuntu-24.04`, and the version of the tools would still change without a pull request. Not tested.
- Two jobs written separately: rejected, the same ten steps twice.
- A check of the number of tests written in shell in the workflow: rejected, it would have no test of its own (`QUAL-7`).
- A minimum number of tests written in the workflow: rejected, every lot that adds a test would change it.
- All the tests on both versions: rejected by the owner, API 26 runs only what can differ.
- `androidx.test.filters.SdkSuppress`: rejected, it skips a test on a version, and does not choose the tests of a job.

## Sources
- [Runner images, issue 14484](https://github.com/actions/runner-images/issues/14484), [android-emulator-runner, issue 482](https://github.com/ReactiveCircus/android-emulator-runner/issues/482): the old command-line tools and the minor versions of Android.
- [clockblock, issue 122](https://github.com/rock3r/clockblock/issues/122), [peppy, pull request 298](https://github.com/mattv8/peppy/pull/298), [dailylog, pull request 62](https://github.com/madCode/dailylog/pull/62), [coin-collection-android-US, pull request 512](https://github.com/anwilli5/coin-collection-android-US/pull/512): the same failure in other projects.
- [Gradle-managed devices](https://developer.android.com/studio/test/gradle-managed-devices): what the ATD images leave out.
- [Emulator troubleshooting](https://developer.android.com/studio/run/emulator-troubleshooting), [the SDK repository](https://dl.google.com/android/repository/repository2-3.xml): the packages `cmdline-tools`.
