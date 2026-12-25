# ADR 0013: Quality gates: Konsist, Detekt, Spotless and ktlint, strict Compose stability, Koin verification

Purpose: record which automated checks guard the rules of the project and why each tool was chosen.
Status: Accepted
Date: 2026-12-14

## Context
- Many rules of this project (module edges, Route and Screen, stability, text fields, formatting) are only worth something if a machine checks them. A rule that passes on the project but cannot fail is not a guard.
- The project is built by AI agents and a single owner, so reviews cannot be the only defence.
- A new library must never require changing a rule (`DEPS-5`).

## Decision
Status: Decided; Measured on a spike.
- Architecture rules are Konsist 0.18.1 tests in `src/test` of `:app`, run alone by a test filter in CI (`QUAL-1`).
- Koin is checked by a manual "resolve everything" test (mandatory) and by `Module.verify()`, which is `@KoinExperimentalAPI` and used in tests only (`QUAL-2`).
- Formatting is Spotless 8.12.0 with ktlint 1.8.0 (`ktlint_official`, 120 columns), `.editorconfig` with LF and `.gitattributes` with `* text=auto eol=lf`, except `*.bat` which is CRLF (`QUAL-3`).
- Static analysis is Detekt 1.23.8, the last stable version (`QUAL-4`).
- Compose stability is checked by a custom Gradle task over the compiler reports: every composable parameter reported `stable` and every `*UiState` class stable, run with `--no-build-cache` (`QUAL-5`).
- Every guard must fail on a violating sample, not only pass on the project (gate G5, `QUAL-7`).
- The test stack is JUnit 4.13.2, `kotlinx-coroutines-test`, Turbine 1.2.1, `koin-test`, `mockwebserver3` 5.5.1, mockk 1.14.13 (prefer fakes) and Robolectric 4.18.1 only when justified (`QUAL-8`).
- The F-Droid scanner runs in APK mode in CI (`QUAL-9`).
- While working, the tests that concern the change run. Before a pull request, all tests and all guards run (`QUAL-11`).

Status: Recommended.
- In CI, a module with `@Composable` sources and an empty or missing stability report fails the check (`QUAL-6`).
- Agent "journeys" are local checks, not blocking CI tests. The blocking CI tests are classic instrumented tests on two emulators (`QUAL-10`; the blocking jobs are Decided, see "Open points").
- The workflows `checks` and `release-build` are written at lot L0.

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| Module-edge rules written as Konsist checks of `build.gradle.kts` text | Konsist reads sources, not the dependency graph: a Gradle task complements it (see [ADR 0001](0001-module-roots-and-dependency-order.md)) |
| Konsist 1.0.0-beta.1 | Pre-release, forbidden by `DEPS-1` |
| Detekt 2.0.0-alpha.8 | Pre-release, forbidden by `DEPS-1` |
| ktfmt 0.64 | Works, but formats differently and cannot be mixed with ktlint |
| Detekt with type resolution | Not tried on the spike |
| Relying on strong skipping instead of a stability rule | An unstable class is compared with `===`, so a new equal instance still recomposes |
| Agent journeys as blocking CI tests | They stay local checks (`QUAL-10`); blocking tests are classic instrumented tests |

## Consequences
- A rule not covered by a check is a convention, and reviews must say so.
- Konsist reads sources, not the dependency graph: edges between modules are checked by a Gradle task as well.
- Compose reports are incremental. A local run after an incremental compile can pass vacuously, so CI runs on a fresh checkout with `--no-build-cache`. A build cache hit leaves the report files empty (deduced, to verify with a real hit).
- A lint error that cannot be auto-fixed (a string literal over 120 characters) makes `spotlessApply` fail. A per-path `.editorconfig` section for tests did not take effect through Spotless 8.12, so the spike disabled the max-line-length rule project-wide and relied on Detekt's `MaxLineLength` for main code. A clean per-source-set rule is unsolved.
- Windows files must be LF, otherwise `spotlessCheck` fails. Spotless's configuration-cache reuse does not track `.editorconfig` edits.
- Detekt 1.23.8 bundles an older Kotlin compiler than 2.5.0. No error appeared on the spike, but syntax new in Kotlin 2.4 and 2.5 was not tested.
- Koin `verify()` needs `extraTypes` for runtime parameters (`SavedStateHandle`, `Context`) and each module must `includes` what it needs.

## Evidence summary
Wall-clock on a small spike (indicative).
- Konsist 0.18.1 on AGP 9.5.3 and Kotlin 2.5.0: 13 tests in 3.6 s. Rules failed on violating samples with the rule's own message. Koin tests took 0.7 s.
- Koin `verify()` 4.2.2: a module that lacks an `includes` failed with a missing-definition error (negative control).
- Spotless and ktlint: `spotlessCheck` 1.8 s warm. Detekt: 3 to 11 s, no unsupported-version error on Kotlin 2.5.0 sources.
- Compose stability task: 15 to 30 s, needs a fresh Kotlin compile. A restartable but not skippable composable fails, a parameter line not starting with `stable` fails, and a `*UiState` reported `unstable` fails. The report writes no `unstable` for `List<String>`, so the prefix `stable` is required.
- Without a per-task report directory, the unit-test compile overwrote the main report.
- The F-Droid scanner in APK mode caught what the source mode does not.
- Not measured: CI durations on GitHub (estimates: `checks` 8 to 15 minutes).

## Open points
- Per-source-set `max-line-length`.
- Detekt on newer Kotlin syntax and type-resolution tasks: lot L0.
- Whether instrumented tests on an emulator block merges. Decided by the owner on 2026-12-23: yes, they run in CI in a blocking job, with no non-blocking period first. The job is `instrumented-tests` (lot L4, step 10): median 3.0 min, maximum 6.2 min (5 runs on GitHub, 2026-12-23: 374 s without the Gradle cache, then 178, 173, 159 and 207 s with it). Amended by the owner on 2026-12-25 (lot LE): all the instrumented tests run on the latest stable Android version, API 37.2, in the job `instrumented-tests`, and those that have `@MinSdkTest` run on the `minSdk`, API 26, in the job `instrumented-tests-min-sdk`. Both block. The version of the first moves with `compileSdk`, and the one of the second with `minSdk`.
- CI durations.
- Pinning GitHub Actions by commit hash. Decided in the specification of lot L0: by commit hash, with the version in a comment.
- Gates G2 to G6 are checked at the lots that list them (see [quality gates](../architecture/quality-gates.md)).
