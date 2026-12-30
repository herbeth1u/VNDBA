# Release

Purpose: describe the release flow: the tag, the version literals and their check, the workflows, the reproducibility job, the secrets and keystore procedure, the changelog texts and how to roll back.
Status: draft for 5.0.0, last reviewed 2026-12-14

The decisions are in [ADR 0009](../decisions/0009-build-signature-and-release-by-github-actions.md) and [build and toolchain](../architecture/build-and-toolchain.md). The F-Droid side is in [fdroid](fdroid.md). The workflows are written in lot L0 and rehearsed at the end of lot L1. All three exist as code (`.github/workflows`). `release` passes `actionlint` and has never run: its secrets are created at the end of lot L1.

## Rules
| ID | Rule | Status |
|---|---|---|
| REL-1 | A release is made by pushing a tag `vX.Y.Z` on a commit of `v5` (or of `main` once it exists at 5.0.0). Build, signing and publication are done by GitHub Actions only. There is no local release build (`BUILD-10`). | Decided |
| REL-2 | The tag equals `versionName`, and `versionCode = major * 10000 + minor * 100 + patch`. Both are literals in `defaultConfig` of `app/build.gradle.kts`, and nowhere else (`BUILD-7`, `BUILD-8`). | Decided (formula); Recommended (the check) |
| REL-3 | The release build runs `./gradlew assembleRelease --no-build-cache`. Signing is done by Gradle through a `signingConfig` that reads environment variables and exists only when they are present. Without them the APK is unsigned, except on a machine that sets `vndba.debugSignedRelease` (`BUILD-10`). | Decided |
| REL-4 | The keystore, its passwords and its alias are GitHub secrets. They are never committed, never printed, and never available to pull requests. The workflow never uses `pull_request_target` (`SEC-9`). | Decided |
| REL-5 | The SHA-256 fingerprint of the signing certificate is printed in the job summary. The signed APK is a release asset (the target of `Binaries:`). | Decided |
| REL-6 | A reproducibility job runs on a tag and on demand, never on pull requests. It runs a real `fdroid build` with a local copy of the `fdroiddata` recipe, then compares the result with the signed APK of the release using `apksigcopier`. | Decided |
| REL-7 | `mapping.txt` is kept for every release. How it reads the trace of a crash report is in [operations](../telemetry/operations.md#read-a-trace). | Decided |
| REL-8 | One universal APK, no ABI splits (`BUILD-11`). | Decided |
| REL-9 | A `versionCode` is never reused, and a published tag is never moved. | Recommended |

## Tag flow
1. All lots of the release are merged into `v5` (and into `main` from 5.0.0). All tests and guards pass.
2. Edit `versionName` and `versionCode` in `app/build.gradle.kts` in one pull request that also adds the changelog file of the version. Merge it.
3. Check that the formula holds: `5.0.0` gives `50000`.
4. Push the tag `vX.Y.Z` on the merged commit. The `release` workflow starts.
5. The workflow checks that the tag equals `versionName`. It stops on a difference.
6. The workflow builds, signs, creates the GitHub release and attaches the signed APK. It prints the certificate fingerprint in the job summary.
7. The reproducibility job runs on the tag. A failure blocks the submission to `fdroiddata`.
8. The `fdroiddata` recipe is updated ([fdroid](fdroid.md)).

## Version literals
- F-Droid reads `versionName` and `versionCode` with a regular expression from `build.gradle(.kts)`, without running Gradle. Measured: literals in `defaultConfig` parse correctly, with a convention plugin applied by id or by alias.
- These forms fail or give wrong results: a value read through `providers.gradleProperty`, a top-level `val`, a `versionCode` computed from `versionName`.
- The convention plugin does not set either value. No `VERSION_NAME` lives in `gradle.properties`.
- A unit test or Gradle task asserts the formula. The workflow compares the tag with `versionName`.

## Workflows
Written in lot L0. See [quality gates](../architecture/quality-gates.md) for what each check does.

| Workflow | Trigger | Does | Secrets |
|---|---|---|---|
| `checks` | Pull request, push | Job `checks`: Spotless, Detekt, the Compose stability task with `--no-build-cache`, architecture tests alone, all unit tests. Job `specs` (Python 3 only, no JDK, no Gradle): `config/specs/lint_specs.py` on the specification folders that changed, always green when none changed ([writing specs](writing-specs.md#checking-determinism)) | None |
| `release-build` | Pull request, push | Unsigned `assembleRelease --no-build-cache`, the APK as an artifact, the scanner in APK mode and `checkScannerOutput` on its exit code, JSON and log | None |
| `release` | Tag `vX.Y.Z`, and `workflow_dispatch` for rehearsals | Five jobs, below | The release secrets, in the job `build` only |

- The jobs of `release`: `build` (environment `release`; the tag check, the keystore decoded under `RUNNER_TEMP`, `assembleRelease --no-build-cache`, `apksigner verify`, the certificate fingerprint in the job summary, the signed APK and `mapping.txt` as an artifact); `publish` (a tag only, `contents: write`, no secret: `gh release create` with the changelog file of the `versionCode` as notes, the APK and `mapping-<versionCode>.txt` as assets); `scan` (the scanner in APK mode on the signed APK, then `checkScannerOutput`); `scanner-control` (the real flagged-APK control, below); `reproducibility` (below). Only `build` has a secret (`REL-4`), and `publish` is the only job that can write.
- A rehearsal (`workflow_dispatch`) runs every job except `publish`. It has no tag, so the tag check runs against the tag that the literals give (`v` and `versionName`): it still checks the formula and the stray assignments, not the tag itself.
- The signing step fails when `app-release.apk` is missing (an unsigned build is named `app-release-unsigned.apk`) or when `apksigner verify` fails, so a missing secret cannot publish an unsigned APK.
- The control of the scanner (`QUAL-7`, Errata E2 of the L0 specification): the job edits `includeInApk = false` to `true` in its own checkout, signs with a key that it makes itself (never the release key), builds, runs the scanner, and passes only when `checkScannerOutput` fails, the exit code is not 0 and the log has a "Found N problems" line. Run on GitHub Actions on 2026-12-15 (tags `v0.0.1` and `v0.0.2`, scanner 2.4.6): the control passed both times, so the scanner flags a signed APK that has the dependency metadata block and exits non-zero (Errata E2 of the L0 specification is met).
- The JDK is read from `gradle/gradle-daemon-jvm.properties` in one shell line and passed to `actions/setup-java`: `sed -n 's/^toolchainVersion=//p' gradle/gradle-daemon-jvm.properties | tr -d '\r'` (`BUILD-3`).
- Every `actions/setup-java` step has `cache: gradle`: `~/.gradle/caches` and `~/.gradle/wrapper` are cached ([ADR 0018](../decisions/0018-build-logic-without-kotlin-dsl-and-the-plugin-portal.md), "Dependency cache in CI"). `checks` has its own cache key; `release-build` and the jobs of `release` share one, through `cache-dependency-path` (the file list names `release-build.yml` in both). The first run after a change of a Gradle file or of the workflow is cold. These are dependency caches, not the build cache: every Gradle call keeps `--no-build-cache`, and the `reproducibility` job deletes `~/.gradle/caches/build-cache-*` before `fdroid build` (the recipe cannot pass the flag) and at the end of the job.
- Measured on 2026-12-15, `release` dispatched on `v5` with a warm cache (run 49608990968, indicative): all jobs pass but `publish`, which is skipped. `build` 112 s, `scanner-control` 127 s, `scan` 58 s, `reproducibility` 156 s (tag `v0.0.2`, cold cache: `build` 3 min 41 s, `scanner-control` 3 min 51 s, `reproducibility` 4 min 46 s). Every job restored the same key and downloaded nothing from a repository. The environment `release` needed `v5` in its deployment rules for this dispatch; a tag run needs only the `v*` tag rule.
- Chain tasks in one Gradle invocation so that one daemon is reused. Measured on a small spike (indicative): a clean release build took 124 s without a daemon and 42 s with a warm daemon.
- Durations of `release` measured on GitHub on 2026-12-15, tag `v0.0.2` (indicative): `build` 3 min 41 s, `scanner-control` 3 min 51 s, `publish` 9 s, `reproducibility` 4 min 46 s. The estimates for `checks` (8 to 15 minutes) and `release-build` (8 to 12) were not measured here.
- A rehearsal with `workflow_dispatch` produces the APK as an artifact and publishes no release. It was not run: the workflow is not on the default branch (`v3`), so GitHub may not offer it (Open, below). The end-to-end rehearsal of lot L0 used a tag on a throwaway branch instead (below).
- Every action is pinned by commit hash with its version in a comment (`uses: org/action@<sha> # vX.Y.Z`). The hashes are resolved from the release tag of each action with `gh api`, not typed from memory.
- `checks` and `release-build` run on pull requests and on pushes to `v5`, on `ubuntu-24.04`, with `permissions: contents: read`. They use no secret and never `pull_request_target` (`SEC-9`).
- `actions/setup-java` needs a `distribution`: it is `temurin`, chosen by the owner on 2026-12-14 (it matches the JDK of the development machine). The version comes from `gradle/gradle-daemon-jvm.properties` (`BUILD-3`).
- Platform 37.2 is installed with `sdkmanager "platforms;android-37.2"` before the build (`BUILD-2`, gate G2). The package id `platforms;android-37.2` exists and installs on the `ubuntu-24.04` runner (measured on 2026-12-15, every job that builds).
- The scanner is fdroidserver 2.4.6 in a Python virtual environment under `RUNNER_TEMP`. Its own dependencies are not pinned (Open). The reproducibility job also installs apksigcopier 1.1.1 in that environment: it is not a dependency of fdroidserver 2.4.6.

## The reproducibility job
- Purpose: prove that F-Droid can rebuild the same APK and copy the developer's signature onto it.
- Steps: run `fdroid build` (fdroidserver 2.4.6) with a local copy of the `fdroiddata` recipe, which gives an unsigned APK; compare it with the signed APK of the release using `apksigcopier`; the SHA-256 values must match.
- Known limit: the JDK and the SDK are those of the runner, not those of the F-Droid build server. The submission to `fdroiddata` remains the final test.
- Measured on a spike: the unsigned APK was exactly the size of the signed one minus the signing block (4,096 bytes); `apksigcopier` made the signed APK again, same SHA-256; `apksigner verify` accepted it.
- Gate G3 repeats the proof on the skeleton (lot L0) and on the real app (lot L16).
- Measured, skeleton, commit `7f71d9c2` (2026-12-15, local Windows machine, JDK 21, two clean clones in two folders, `assembleRelease --no-build-cache`, unsigned): both APKs have the SHA-256 `ab8f65a223a78fc07bfcfa22684e787bd05aaa51f02549d80eecf43824c92296` and 5,622,975 bytes; both `mapping.txt` files have the SHA-256 `b931e00df4e58ac2c320307116da4cef282be6dd9dd9f35289a8f79031da64b0`. The builds took 58 s and 66 s (indicative; a cold configuration cache, a warm dependency cache).
- The job `reproducibility` of `release` ran on 2026-12-15 (tag `v0.0.2`, fdroidserver 2.4.6, apksigcopier 1.1.1, runner `ubuntu-24.04`, JDK 21 of `actions/setup-java`): `fdroid build` of a local copy of the recipe succeeded (1 min 14 s of Gradle), `apksigcopier compare --unsigned` and `copy` put the release signature on the F-Droid APK, `apksigner verify` accepted it, and its SHA-256 equals that of the signed release APK (the step fails otherwise). The `mapping.txt` of the F-Droid build is identical to the released one (reported, not required). `fdroid build` leaves the APK in `unsigned/org.vndba.app_<versionCode>.apk`. The log of `fdroid build` is kept as an artifact.
- What the run taught, all handled in the workflow and none visible in the `fdroiddata` recipe except the first: (1) the recipe needs `scandelete: [build-logic/convention/build]`, because `fdroid build` scans the source tree after Gradle built `build-logic` and rejects the compiled classes; (2) `build/org.vndba.app` must exist before `fdroid build` (the job clones the checkout into it); (3) the PyPI wheel of fdroidserver 2.4.6 lacks `gradlew-fdroid`, which the job takes from the verified sdist; (4) `gradlew-fdroid` of 2.4.6 has no hash for Gradle 9.9.4 (the version of the wrapper), so the job adds the official SHA-256 of that version to its copy of the table: the real F-Droid server may lack that hash too and refuse the build (Open, for lot L16); (5) `apksigcopier` calls `apksigner` from the `PATH`, which the runner does not set, so the job adds the build-tools directory to the `PATH`.
- Gate G2 and G3 on the skeleton: see below.

## Gates G2 and G3 on the skeleton (lot L0)
Status: measured on 2026-12-15, passed.
- G2, local `fdroid build` (WSL2 Ubuntu 24.04, Python 3.12, fdroidserver 2.4.6, Temurin 21.0.13.1, `sdk_path` with platform `android-37.2` and build-tools 36.0.0 installed beforehand, a local copy of the recipe, commit `0324aa0d`): "1 build succeeded", 2 min 16 s from start to finish (indicative, warm Gradle and Maven caches not guaranteed). The unsigned APK has 5,622,975 bytes and the SHA-256 `ab8f65a223a78fc07bfcfa22684e787bd05aaa51f02549d80eecf43824c92296`, which is exactly the SHA-256 of the APKs of the gate G3 measure above: F-Droid's build and a plain `assembleRelease --no-build-cache` give the same APK.
- What it needed on a machine without root: a Python 3.9 or newer (the default WSL of the machine was Ubuntu 20.04 with Python 3.8, so Ubuntu 24.04 was installed), a virtual environment without `python3-venv` (created `--without-pip`, then bootstrapped with `get-pip.py`), a JDK 21 and the Android command-line tools unpacked in the home folder, the findings (1) to (4) above, and a Python stand-in for the missing `unzip`. `sdkmanager "platforms;android-37.2"` works on a Linux machine, which answers the platform question of gate G2 for a Linux environment; whether the F-Droid build server does the same stays Open until lot L16.
- The JDK that `fdroid build` used is the one named by `java_paths` in `config.yml` (21); on the build server it is the server's own and is Open.
- G3 on the skeleton, in CI: the signed release APK and the APK rebuilt by F-Droid with the release signature copied onto it have the same SHA-256 (job `reproducibility`, above). Together with the measure of the two clean clones, G3 holds for the skeleton. It still has to hold for the real app (lot L16).

## End-to-end rehearsal of `release` (lot L0)
Status: done on 2026-12-15 with the final keystore and the four secrets in the environment `release`, on the tags `v0.0.1` and `v0.0.2` of the throwaway branch `test/release-rehearsal` (placeholder `versionName` 0.0.1 and 0.0.2, `versionCode` 1 and 2, a changelog file `1.txt` and `2.txt`). Both runs produced a public GitHub release with the two assets. The throwaway releases, tags and branch still exist and are to be removed once the owner agrees (a public release and a tag are outward-facing).
- Release certificate SHA-256 (not a secret): `3d8f346c6a12db31c07eaa76a4b900720872451b325137cd5a9ba40e9e2642b5`. It is the value of `AllowedAPKSigningKeys` for the recipe, in lower case.
- The release APK of `v0.0.2` has 5,627,067 bytes and the SHA-256 `730c2b8043a6e75f2a5f876fb4fecb8be138dc9537f23b134adad330416c9d6c`; `mapping-2.txt` has 12,761,344 bytes. The APK is verified with the v2 scheme only (`Verified using v2 scheme: true`; v1, v3 and v3.1 false), which `apksigcopier` handled.
- What the runs taught: (1) the environment `release` refused the tag at first ("Protected branches only"): it needs a deployment rule for the tags `v*`, which the owner added; (2) `apksigner` of build-tools 37 prints `V2 Signer: certificate SHA-256 digest: ...` where build-tools 36 prints `Signer #1 certificate SHA-256 digest: ...`: the fingerprint step reads both forms; (3) the Gradle Plugin Portal failed to serve `org.gradle.kotlin.kotlin-dsl:6.7.13` in jobs of the same run that start together (`scan`, `scanner-control` and `reproducibility` on `v0.0.1`, `scan` on `v0.0.2`): a transient failure of the single point of failure named by [ADR 0017](../decisions/0017-gradle-plugin-portal-allowed-for-build-logic.md), passed on `gh run rerun --failed` each time; (4) GitHub masks the key alias in logs, which is harmless; (5) the first full run to be green is `v0.0.2`, after one re-run of `scan`.
- `publish` created the release with the changelog file as notes.

## Secrets and keystore
Status: names Decided (lot L0 specification, 2026-12-14). The secrets exist and are exercised by the end-to-end rehearsal above.

What is secret and what is not ([security and privacy](../architecture/security-and-privacy.md)):
| Item | Secret |
|---|---|
| Keystore file, store password, key password, key alias | Yes |
| VNDB test token | Yes (local environment variable `VNDB_TOKEN`, never a GitHub secret of the release) |
| PostHog personal key `phx_...` | Yes |
| PostHog project token `phc_...` | No, public by design, committed as a constant, not copied into documents |
| Signing certificate SHA-256 | No |

Procedure (Recommended), done by the owner at the end of lot L1:
1. Create a new keystore with `keytool` from JDK 21. The earlier certificate is abandoned. Never use a throwaway keystore of an experiment. The default keystore type of JDK 21 is PKCS12, which has one password: `keytool` prints "Different store and key passwords not supported for PKCS12 KeyStores. Ignoring user-specified -keypass value" (measured on JDK 21, Windows, 2026-12-15). So `RELEASE_KEY_PASSWORD` must hold the same value as `RELEASE_KEYSTORE_PASSWORD`, or the signing step fails.
2. Back the keystore and its passwords up somewhere that is not the repository and not the developer machine alone.
3. Add the secrets to the GitHub repository settings. Never type their values into a chat, a prompt, a file or a log.
4. Run the `release` workflow by `workflow_dispatch` and read the fingerprint in the job summary.
5. Write the fingerprint in the `AllowedAPKSigningKeys` field of the `fdroiddata` recipe ([fdroid](fdroid.md)).
6. Never commit the keystore. `.gitignore` must exclude keystores and `local.properties`.

### Where the keystore lives and how the CI gets it
Status: Recommended. The decoding, the signing and the cleanup were exercised on 2026-12-15 (rehearsal above). The master copy location is Open.
- The CI does need the keystore file, not only the passwords. A GitHub secret holds text, so the file is stored as base64 in the secret `RELEASE_KEYSTORE_BASE64`. The other three secrets hold the two passwords and the alias.
- In the `build` job of `release` only, a step decodes the secret into `$RUNNER_TEMP/release.keystore`, outside the checkout, and gives its path to the `signingConfig` through the variable `RELEASE_KEYSTORE_PATH`. The step never prints the value. The runner is discarded after the job, and a final step deletes the file anyway.
- Only the `release` workflow (tag or `workflow_dispatch`) reads these secrets. The `checks` workflow, pull requests and the reproducibility job never do (`REL-4`).
- GitHub secrets cannot be read back. The master copy of the keystore and its passwords is kept by the owner outside the repository and outside the developer machine alone. Where exactly is Open.
Names, Decided: `RELEASE_KEYSTORE_BASE64`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`. The `signingConfig` reads four environment variables: `RELEASE_KEYSTORE_PATH` (made by the decoding step) and the last three names above. `RELEASE_KEYSTORE_BASE64` is read by the decoding step only. It exists only when all four are present and not blank; an incomplete set leaves the APK unsigned and prints the names of the missing variables, never a value. Proved locally with a throwaway key (2026-12-15, Windows): `app-release.apk` is 4,096 bytes larger than the unsigned APK and `apksigner verify` accepts it. Key algorithm, key size and validity are not decided.

## Changelog and fastlane texts
- The descriptive texts live in the application repository under `fastlane/metadata/android/en-US/`: `title.txt`, `short_description.txt`, `full_description.txt`, `changelogs/<versionCode>.txt`, `images/icon.png` (512 by 512) and `images/phoneScreenshots/`.
- The changelog file is named after the `versionCode` (for 5.0.0, `50000.txt`).
- The `fdroiddata` recipe does not repeat the descriptive text.
- The texts, the icon and the screenshots are written in lot L16. The limits that F-Droid sets on each text are not recorded here: check them in lot L16 (Open).
- The GitHub release notes and the changelog file say the same thing. English only.

## The privacy policy page
Status: Decided (owner, 2026-12-26, [lot LT](../specs/LT/behaviour.md#the-privacy-policy)).
- The page is `site/privacy/index.html`, at `https://herbeth1u.github.io/VNDBA/privacy/`. The workflow `pages` (`.github/workflows/pages.yml`) publishes the folder `site` at each push to `v5` that changes this folder or the workflow, and on request (`workflow_dispatch`). It uses no secret.
- The address never changes once a version is released: the installed versions open it.
- A change of meaning gives the page a new version and a new date, and is published before the version of the app that needs it.
- `TelemetryGuardsTest` fails when the page does not name the two hosts of PostHog.

## Roll back
Status: Recommended. Nothing here was exercised.
- Never move or delete a published tag, and never reuse a `versionCode`.
- If a release is bad, publish a new patch version with a higher `versionCode` and a changelog line. Android does not install an APK with a lower `versionCode` over a higher one.
- If the release is not yet referenced by the `fdroiddata` recipe, mark the GitHub release as a pre-release or remove its asset, and say so in the issue tracker.
- If the recipe already references it, update the recipe to point to the fixed version through a new submission to `fdroiddata`.
- If the keystore is lost or leaked, the certificate in `AllowedAPKSigningKeys` must change through a new submission, and users with the old certificate cannot update in place. This case is not handled by any decision yet.

## Open points
- Key algorithm, size and validity.
- Whether a GitHub protected `environment` is available for the release secrets. Declared in the workflow as `release`; if the repository cannot restrict it to tags `v*`, the job still runs and reads the repository secrets (the stated fallback).
- Rehearsal by `workflow_dispatch`: the environment `release` is restricted to tags `v*`, so a run dispatched on a branch is refused (the first run of the rehearsal showed the same refusal for a tag before the rule existed). A workflow that is not on the default branch of the repository (`v3` today) may not be dispatchable at all. Not verified: the rehearsal used tags instead.
- The residual exposure to the repositories ([ADR 0018](../decisions/0018-build-logic-without-kotlin-dsl-and-the-plugin-portal.md), Accepted): the first run after a change of a Gradle file or of a workflow file is cold (on `v5`) and can meet an HTTP 429 from Maven Central. Decided: no retry, no mirror, canonical URLs only. A real tag run is not measured: it reads the `v5` cache of the release key, so the push workflows of the version bump must have run first.
- The hash of Gradle 9.9.4 in `gradlew-fdroid` of fdroidserver 2.4.6 (finding 4 above): to check on the F-Droid build server at lot L16.
- The asset names `org.vndba.app_<versionCode>.apk` and `mapping-<versionCode>.txt`, and whether `mapping.txt` is a public release asset or only a workflow artifact (`REL-7`).
- The limits of the F-Droid fastlane texts.
- The procedure after a keystore loss or leak.
- Where the master copy of the keystore and its passwords is kept, and the name of the environment variable that carries the keystore path.
- Reproducibility on the real app (gate G3, lot L16).
