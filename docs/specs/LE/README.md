# Lot LE - CI emulators
Purpose: run every instrumented test on the latest stable Android version in CI, and on the lowest supported version the tests of what can break there, so that a lot proves its screens on the Android that users have.
Status: draft, last reviewed 2026-12-25

## Identification
- Needs: L5, merged. Base: `v5`. It is merged before step 1 of L6, which consumes it.
- Consumes: the CI job and the instrumented tests of L4 and L5, the module `:core:uitesting`, the shape of the guards of L0. The table is in [contracts](contracts.md#consumes).
- Exposes: the annotation `MinSdkTest`, the checks `instrumented-tests` and `instrumented-tests-min-sdk`, the task `checkInstrumentedTestResults`, the rule `MinSdkTestFilter`. The signatures are in [contracts](contracts.md#exposes).
- Risk: medium, the emulator of API 37.2 crashes on the GitHub runner when its AVD is created with the tools of the runner image. The cause is known and measured, and one line of the job checks it.

## Scope
In, in order:
1. The amendment of ADR 0013 and `QUAL-10`, and the documents that state the CI of the instrumented tests (step 1).
2. The annotation `MinSdkTest`, on five existing tests (step 2).
3. The guard that fails when no instrumented test ran (step 3).
4. The workflow with its two emulators, and the guard on its filter (step 4).
5. The measurement on the pull request, and the new required check, which the owner adds (step 5).

Out:
- A new instrumented test, and the marks of the tests of L6: lot L6.
- A Robolectric test: none exists, and a later lot that justifies one follows the rule of step 1.
- The instrumented tests in the workflow `release`, an emulator of a tablet or a foldable, a cache of the AVD: not planned in any lot.
- The command-line tools of the workflows `checks`, `release-build` and `release`: they create no AVD.

## Modules touched
| Module | Change | Edges (all checked against `ARCH-DEP-1`) |
|---|---|---|
| `:core:uitesting` | `MinSdkTest`, generic (`ARCH-DEP-3`) | none |
| `:app` | the marks on five instrumented tests, `MinSdkTestFilter` and its test | none: `androidTestImplementation(projects.core.uitesting)` exists |
| `build-logic` | `checkInstrumentedTestResults` | not a module of the matrix |

No library is added, and the production code does not change. Any other module or library: stop.

## Rules applied
- Tests and quality: `QUAL-1`, `QUAL-7`, `QUAL-10`, `QUAL-11`, `TEST-1`, `TEST-4`, `TEST-5`, `TEST-6`, `TEST-7`, `TEST-8`, `TEST-11`. Step 1 amends `QUAL-10`. Owners: [quality gates](../../architecture/quality-gates.md), [testing](../../process/testing.md).
- Modules: `ARCH-DEP-1`, `ARCH-DEP-3`, `ARCH-DEP-11`. Owner: [dependency rules](../../architecture/dependency-rules.md).
- Build and security: `BUILD-2`, `BUILD-3`, `BUILD-4`, `SEC-9`. Owners: [build and toolchain](../../architecture/build-and-toolchain.md), [security and privacy](../../architecture/security-and-privacy.md).
- Specification: `SPEC-8`, `SPEC-14`, `SPEC-15`, `SPEC-16`. Owner: [writing specs](../../process/writing-specs.md).

## Questions answered
| ID | Question | Answer (final) | Decided by |
|---|---|---|---|
| Q1 | Can a throwaway branch run the prototype on the GitHub runner? | Yes: the branch `proto/LE`, with a workflow that runs on it only, no pull request and no secret. It is deleted at the end | owner, 2026-12-25 |
| Q2 | Which existing tests run on API 26? | Five: the two of `AndroidKeystoreAeadDeviceTest`, the one of `SessionStorageDeviceTest`, `LoginFlowTest.aLoginThenALogoutAreShownOnEveryScreen` and `SyncFlowTest.theListIsDownloadedAfterALogin` | owner, 2026-12-25 |
| Q3 | Which test levels does the lot use? | The instrumented tests on both versions, without a new test. No Robolectric and no journey. A Robolectric test runs on API 37.2 too; there is none today | owner, 2026-12-25 |

### Architect decisions
The owner validates these by merging the pull request that holds this specification. Each is written as final in the other files.
- One job with a matrix of two entries, and the name of each entry as the name of its check. The steps are written once, and the required check `instrumented-tests` keeps its name.
- The image `default` on both versions, and the SDK command-line tools 24.0, pinned, for both emulators.
- The version of `instrumented-tests` moves with `compileSdk`, in the same pull request.
- Two guards: no job is green without a test, and the filter names an annotation that exists.
- `@MinSdkTest` goes to a test whose proof can differ between Android versions, or that is the main flow of a new feature.
- The lot amends ADR 0013 and creates no decision record.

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
- The emulator does not boot, or the download of the image fails: read the log, then `gh run rerun <run> --failed`. A second failure with the same cause is reported to the owner.
- A run without the Gradle cache downloads every dependency in both jobs, and Maven Central can refuse one (measured: 1 job of 12, [P4](references.md#p4-the-candidate-workflow-h6-h7)). The reaction is the same rerun. The cache of the first green run serves the next ones.
- After the owner adds the required check, a pull request that was opened earlier has no such check and stays pending. It is rebased on `v5`, which starts the new workflow.
- `system_server` crashes again on API 37.2: the log of the line `grep -x` says whether the AVD is right. If it is, stop.

## Stop conditions
Stop and ask the owner if: a test of the 11 fails on API 37.2 or on API 26 in two runs in a row; the version 24.0 of the command-line tools can no longer be installed; a step needs a library, a module, a secret or a change of the production code; the name of a check differs from the contract.

## Open points
None.
