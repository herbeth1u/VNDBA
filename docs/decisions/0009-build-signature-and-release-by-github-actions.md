# ADR 0009: Build, signature and release by GitHub Actions

Purpose: record who builds, signs and publishes a release, and how the release stays reproducible for F-Droid.
Status: Accepted. Amended 2026-12-30 (the debug key for a local release build)
Date: 2026-12-14

## Context
- F-Droid builds the app from source and, for a reproducible build, can publish the developer's signature on its own build (signing path B).
- A release built on a developer machine depends on that machine's JDK, SDK and folders. The owner wants the build to happen in a controlled place.
- Secrets (keystore, passwords, alias) must never be committed (`SEC-9`).

## Decision
Status: Decided (who does what); Recommended (details). The workflow files are written at lot L0.
- A tag `vX.Y.Z` triggers a GitHub Actions workflow. Build, signing and release are done there only. There is no local release build (`BUILD-10`).
- The command is `./gradlew assembleRelease --no-build-cache`. A `signingConfig` reads the keystore, passwords and alias from environment variables and exists only when they are present. Without them (including the F-Droid build) the APK stays unsigned.
- A local release build can be signed with the debug key, so that it can be installed: `vndba.debugSignedRelease=true` in the `gradle.properties` of the user (`BUILD-10`). CI refuses the property, an architecture test keeps it out of the repository, and the release key wins when both are there. Added by the owner on 2026-12-30, in the review of the pull request 228.
- The keystore, its passwords and its alias are GitHub secrets. Pull requests receive no secrets and the workflow never uses `pull_request_target` (`SEC-9`).
- The SHA-256 fingerprint of the signing certificate is printed in the job summary. The signed APK is published as an asset of the GitHub release, the target of `Binaries:` in the F-Droid metadata.
- Release builds are reproducible: `dependenciesInfo { includeInApk = false; includeInBundle = false }`, `vcsInfo.include = false`, R8 defaults, `--no-build-cache` (`BUILD-9`). One universal APK, no ABI splits (`BUILD-11`).
- `versionCode` and `versionName` are literals in `defaultConfig` of `app/build.gradle.kts` (`BUILD-7`), and a check compares the tag with `versionName` (`BUILD-8`).
- A reproducibility job runs on a tag and on demand, never on pull requests. It runs a real `fdroid build` (fdroidserver with a local copy of the `fdroiddata` recipe) and compares the result with the signed APK of the release using `apksigcopier`.
- The keystore is created at the end of lot L1 (JDK 21 `keytool`, backed up elsewhere) and the secrets are added then. The secret names are fixed at that time.

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| Local release build and manual upload | Decided: no local release build (`BUILD-10`) |
| The debug key by default outside CI | F-Droid builds outside this CI and needs an unsigned APK, named `app-release-unsigned.apk` |
| Reuse the earlier signing certificate | Abandoned (signing path B with a new keystore) |
| F-Droid signs with its own key | Signing path B was chosen: the developer signs and F-Droid copies the signature onto its reproducible build |
| A second `assembleRelease` as the reproducibility check | Adds nothing over the release job. A real `fdroid build` tests the F-Droid path |
| Reproducibility job on every pull request | Too long (20 to 30 minutes estimated) and no secret is available there |
| Version values from `gradle.properties` or computed | F-Droid reads them with a regular expression without running Gradle: only literals parse correctly |

## Consequences
- The job's JDK and SDK are the runner's, not the F-Droid build server's. The submission to `fdroiddata` remains the final test.
- The `AllowedAPKSigningKeys` value is the certificate SHA-256 and must be quoted in YAML (an all-digit value is read as a number).
- `mapping.txt` is kept for every release so that crash traces can be read.
- Reproducibility is proven only on a small app. KSP outputs, Room schemas, generated sources and `mapping.txt` equality of the real app are not covered.
- CI duration estimates (not measured on GitHub): `release-build` 8 to 12 minutes, reproducibility 20 to 30 minutes.

## Evidence summary
Measured on a small app (spike), JDK 21 only.
- Two `assembleRelease` builds were byte-identical across two Windows folders, and Windows against Linux (1,137,200 bytes in the last run).
- The only source of non-determinism found was the "Dependency metadata" block of the APK signing block, removed by `dependenciesInfo { includeInApk = false; includeInBundle = false }`. The F-Droid scanner also flags that block.
- F-Droid style: a Linux build with no keystore produced an unsigned APK 4,096 bytes smaller than the developer-signed one (exactly the signing block). `apksigcopier` copied the signing block onto it and the SHA-256 equalled the developer's APK. `apksigner verify` accepted it (v2 scheme, 1 signer).
- Literals in `defaultConfig` are parsed correctly by the F-Droid regular expression, with a convention plugin applied by id or by alias. Values read with `providers.gradleProperty`, a top-level `val`, or computed from `versionName` fail or give wrong results.
- Clean release build on a small spike (indicative): 124 s without a daemon, 42 s with a warm daemon, 6 s with a build cache hit.
- `vcsInfo.include = false` is a precaution, not tested with a Git repository.

## Open points
- Names of the GitHub secrets: lot L1.
- Whether a GitHub protected `environment` is available for the release secrets: not verified.
- Reproducibility on the real app and with R8 on the real code: lots L0 and L16 (gate G3).
- Pinning GitHub Actions by commit hash: the draft used version tags. Decided in the specification of lot L0: by commit hash, with the version in a comment. `checks` and `release-build` apply it.
