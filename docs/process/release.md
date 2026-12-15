# Release

Purpose: describe the release flow: the tag, the version literals and their check, the workflows, the reproducibility job, the secrets and keystore procedure, the changelog texts and how to roll back.
Status: draft for 5.0.0, last reviewed 2026-12-14

The decisions are in [ADR 0009](../decisions/0009-build-signature-and-release-by-github-actions.md) and [build and toolchain](../architecture/build-and-toolchain.md). The F-Droid side is in [fdroid](fdroid.md). The workflows are written in lot L0 and rehearsed at the end of lot L1. All three exist as code (`.github/workflows`). `release` passes `actionlint` and has never run: its secrets are created at the end of lot L1.

## Rules
| ID | Rule | Status |
|---|---|---|
| REL-1 | A release is made by pushing a tag `vX.Y.Z` on a commit of `v5` (or of `main` once it exists at 5.0.0). Build, signing and publication are done by GitHub Actions only. There is no local release build (`BUILD-10`). | Decided |
| REL-2 | The tag equals `versionName`, and `versionCode = major * 10000 + minor * 100 + patch`. Both are literals in `defaultConfig` of `app/build.gradle.kts`, and nowhere else (`BUILD-7`, `BUILD-8`). | Decided (formula); Recommended (the check) |
| REL-3 | The release build runs `./gradlew assembleRelease --no-build-cache`. Signing is done by Gradle through a `signingConfig` that reads environment variables and exists only when they are present. | Decided |
| REL-4 | The keystore, its passwords and its alias are GitHub secrets. They are never committed, never printed, and never available to pull requests. The workflow never uses `pull_request_target` (`SEC-9`). | Decided |
| REL-5 | The SHA-256 fingerprint of the signing certificate is printed in the job summary. The signed APK is a release asset (the target of `Binaries:`). | Decided |
| REL-6 | A reproducibility job runs on a tag and on demand, never on pull requests. It runs a real `fdroid build` with a local copy of the `fdroiddata` recipe, then compares the result with the signed APK of the release using `apksigcopier`. | Decided |
| REL-7 | `mapping.txt` is kept for every release. | Decided |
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
| `checks` | Pull request, push | Spotless, Detekt, the Compose stability task with `--no-build-cache`, architecture tests alone, all unit tests | None |
| `release-build` | Pull request, push | Unsigned `assembleRelease --no-build-cache`, the APK as an artifact, the scanner in APK mode and `checkScannerOutput` on its exit code, JSON and log | None |
| `release` | Tag `vX.Y.Z`, and `workflow_dispatch` for rehearsals | Five jobs, below | The release secrets, in the job `build` only |

- The jobs of `release`: `build` (environment `release`; the tag check, the keystore decoded under `RUNNER_TEMP`, `assembleRelease --no-build-cache`, `apksigner verify`, the certificate fingerprint in the job summary, the signed APK and `mapping.txt` as an artifact); `publish` (a tag only, `contents: write`, no secret: `gh release create` with the changelog file of the `versionCode` as notes, the APK and `mapping-<versionCode>.txt` as assets); `scan` (the scanner in APK mode on the signed APK, then `checkScannerOutput`); `scanner-control` (the real flagged-APK control, below); `reproducibility` (below). Only `build` has a secret (`REL-4`), and `publish` is the only job that can write.
- A rehearsal (`workflow_dispatch`) runs every job except `publish`. It has no tag, so the tag check runs against the tag that the literals give (`v` and `versionName`): it still checks the formula and the stray assignments, not the tag itself.
- The signing step fails when `app-release.apk` is missing (an unsigned build is named `app-release-unsigned.apk`) or when `apksigner verify` fails, so a missing secret cannot publish an unsigned APK.
- The control of the scanner (`QUAL-7`, Errata E2 of the L0 specification): the job edits `includeInApk = false` to `true` in its own checkout, signs with a key that it makes itself (never the release key), builds, runs the scanner, and passes only when `checkScannerOutput` fails, the exit code is not 0 and the log has a "Found N problems" line. Not run yet.
- The JDK is read from `gradle/gradle-daemon-jvm.properties` in one shell line and passed to `actions/setup-java`: `sed -n 's/^toolchainVersion=//p' gradle/gradle-daemon-jvm.properties | tr -d '\r'` (`BUILD-3`).
- Chain tasks in one Gradle invocation so that one daemon is reused. Measured on a small spike (indicative): a clean release build took 124 s without a daemon and 42 s with a warm daemon.
- Estimated durations, not measured on GitHub: `checks` 8 to 15 minutes, `release-build` 8 to 12, reproducibility 20 to 30.
- A rehearsal with `workflow_dispatch` produces the APK as an artifact and publishes no release. It is done at the end of lot L1.
- Every action is pinned by commit hash with its version in a comment (`uses: org/action@<sha> # vX.Y.Z`). The hashes are resolved from the release tag of each action with `gh api`, not typed from memory.
- `checks` and `release-build` run on pull requests and on pushes to `v5`, on `ubuntu-24.04`, with `permissions: contents: read`. They use no secret and never `pull_request_target` (`SEC-9`).
- `actions/setup-java` needs a `distribution`: it is `temurin`, chosen by the owner on 2026-12-14 (it matches the JDK of the development machine). The version comes from `gradle/gradle-daemon-jvm.properties` (`BUILD-3`).
- Platform 37.2 is installed with `sdkmanager "platforms;android-37.2"` before the build (`BUILD-2`, gate G2). Whether that package id exists on the runner is Open until the first run.
- The scanner is fdroidserver 2.4.6 in a Python virtual environment under `RUNNER_TEMP`. Its own dependencies are not pinned (Open). The reproducibility job also installs apksigcopier 1.1.1 in that environment: it is not a dependency of fdroidserver 2.4.6.

## The reproducibility job
- Purpose: prove that F-Droid can rebuild the same APK and copy the developer's signature onto it.
- Steps: run `fdroid build` (fdroidserver 2.4.6) with a local copy of the `fdroiddata` recipe, which gives an unsigned APK; compare it with the signed APK of the release using `apksigcopier`; the SHA-256 values must match.
- Known limit: the JDK and the SDK are those of the runner, not those of the F-Droid build server. The submission to `fdroiddata` remains the final test.
- Measured on a spike: the unsigned APK was exactly the size of the signed one minus the signing block (4,096 bytes); `apksigcopier` made the signed APK again, same SHA-256; `apksigner verify` accepted it.
- Gate G3 repeats the proof on the skeleton (lot L0) and on the real app (lot L16).
- Measured, skeleton, commit `7f71d9c2` (2026-12-15, local Windows machine, JDK 21, two clean clones in two folders, `assembleRelease --no-build-cache`, unsigned): both APKs have the SHA-256 `ab8f65a223a78fc07bfcfa22684e787bd05aaa51f02549d80eecf43824c92296` and 5,622,975 bytes; both `mapping.txt` files have the SHA-256 `b931e00df4e58ac2c320307116da4cef282be6dd9dd9f35289a8f79031da64b0`. The builds took 58 s and 66 s (indicative; a cold configuration cache, a warm dependency cache).
- The job `reproducibility` of `release` is written from this description and from the draft recipe of [fdroid](fdroid.md). It has never run. What is not known until its first run: the `config.yml` keys of `fdroid build` for the SDK and the JDK (`sdk_path`, `java_paths`), the path of the unsigned APK under `unsigned/`, and the exact `apksigcopier` command line. The log of `fdroid build` is kept as an artifact for that reason.

## Secrets and keystore
Status: names Decided (lot L0 specification, 2026-12-14). The `release` workflow refers to them; the secrets are created at the end of lot L1.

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
Status: Recommended. Nothing here was exercised, and the master copy location is Open.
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
- Rehearsal by `workflow_dispatch`: if the environment `release` is restricted to tags `v*`, a run dispatched on a branch is refused. Whether the rehearsal is dispatched on a tag, or the environment also allows `v5`, is to settle at the end of lot L1. A workflow that is not on the default branch of the repository (`v3` today) may not be dispatchable at all: to verify then.
- The asset names `org.vndba.app_<versionCode>.apk` and `mapping-<versionCode>.txt`, and whether `mapping.txt` is a public release asset or only a workflow artifact (`REL-7`).
- The limits of the F-Droid fastlane texts.
- The procedure after a keystore loss or leak.
- Where the master copy of the keystore and its passwords is kept, and the name of the environment variable that carries the keystore path.
- Reproducibility on the real app (gate G3, lot L16).
