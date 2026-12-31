---
name: add-dependency
description: Use when adding or removing a library or a plugin in VNDBA (anything in `gradle/libs.versions.toml`), or when a task seems to need a library that is not in the validated stack. Do not use to change the version of a library that VNDBA already uses (use update-dependencies), nor for changing application code that uses an existing library.
---

# Add a dependency

Read first: `AGENTS.md` ("What NOT to do"), `docs/architecture/dependencies.md`, `docs/architecture/build-and-toolchain.md`.

## Rules to apply
- Every dependency, plugin and version is in the version catalog, none inline (`BUILD-6`, `DEPS-3`).
- Stable versions only. Experimental APIs of a stable version are allowed (`DEPS-1`).
- Free software, official and well maintained, from Maven Central or Google Maven. No JitPack, no Google proprietary library, no Firebase, no Play Services (`DEPS-2`).
- A thin library is replaced by a hand-written implementation (`DEPS-4`).
- One HTTP stack (`DEPS-7`). PostHog is the core artifact behind a wrapper, never `posthog-android` (`DEPS-8`). The Coil network artifact is `coil-network-okhttp` (`DEPS-9`).
- A new library needs a proposal and the owner's validation before any change (`DEPS-5`).

## Steps
1. Check that the library is not already in the validated stack of `docs/architecture/dependencies.md`. If it is, use its catalog alias and stop here.
2. Check whether a hand-written implementation would be small enough (`DEPS-4`).
3. Write a proposal as in "Adding a library" of `docs/architecture/dependencies.md`: the need, the candidates, the stable version resolved from Maven metadata with the date (`DEPS-6`), the licence read from the POM, the repository, what it adds to the APK, and the hand-written alternative.
4. Stop and give the proposal to the owner. Do not edit the catalog before the owner validates it.
5. After validation, add the entry to `gradle/libs.versions.toml` and use the alias.
6. Check the transitive dependencies (`dependencyInsight`), especially for OkHttp, Kotlin and anything with native code.
7. Run the F-Droid scanner in APK mode on a release build. The source scan does not read the catalog (`QUAL-9`).
8. Update the table of `docs/architecture/dependencies.md`, and the list of pre-releases not used when the choice depends on one.
9. Write a decision record if the choice shapes the architecture (`docs/decisions/README.md`).

## Checks to run
Once the commands are documented in `docs/process/testing.md` and `docs/architecture/quality-gates.md`: all tests and guards, the release build with `--no-build-cache`, the scanner in APK mode, and the reproducibility check when the library changes the build.
The Konsist and Detekt configurations are not changed to fit a library (`DEPS-5`).

## Stop and ask the owner if
- The library is not on Maven Central or Google Maven, is not free software, or only has pre-releases.
- It would add a second HTTP stack, a second serialization library, a Google proprietary component, or native code the scanner cannot inspect.
- The scanner reports anything.
- The version to use cannot be resolved from Maven metadata.
