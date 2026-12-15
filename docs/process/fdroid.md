# F-Droid

Purpose: explain the F-Droid distribution path chosen for VNDBA, the metadata fields, how F-Droid verifies the APK, the `fdroiddata` procedure, the local rehearsal of lot L0 and the known unknowns.
Status: draft for 5.0.0, last reviewed 2026-12-14

The decision is in [ADR 0010](../decisions/0010-fdroid-distribution.md). The build side is in [build and toolchain](../architecture/build-and-toolchain.md) and the release flow in [release](release.md). Nothing here has been submitted to F-Droid yet.

## Rules
| ID | Rule | Status |
|---|---|---|
| FDR-1 | The app is distributed through F-Droid only. Licence `GPL-3.0-only`. Categories `Game Helper` and `Internet`. | Decided |
| FDR-2 | Signing path B: the developer signs the release APK with a new keystore, and F-Droid publishes that signature on its own reproducible build. | Decided |
| FDR-3 | No anti-feature is declared at first. Only what is strictly necessary is declared, and the reviewers may decide otherwise. | Decided |
| FDR-4 | `AllowedAPKSigningKeys` holds the lower-case SHA-256 of the signing certificate and is always quoted in YAML. | Measured |
| FDR-5 | The scanner runs in APK mode in CI with `--exit-code`. The verdict reads its exit code, its JSON (empty or `{}` in APK mode) and its log (`QUAL-9`). | Decided; Measured on a clean APK (2026-12-15); Open (the flagged-APK control is the job `scanner-control` of the `release` workflow, written and not yet run) |
| FDR-6 | No library that F-Droid rejects: free software only, no Google proprietary library, no Firebase, no Play Services, no `com.posthog:posthog-android` (`DEPS-2`, `DEPS-8`). | Decided |

## Path B explained
- F-Droid builds the app from the source of the tagged commit and produces an unsigned APK.
- The developer builds and signs the same release in GitHub Actions and publishes the signed APK as a release asset.
- F-Droid downloads that signed APK from the `Binaries:` URL and compares it with its own build. If the two are identical except for the signature, F-Droid publishes the developer-signed APK, signature included. If they differ, the build is not published.
- The certificate is pinned by `AllowedAPKSigningKeys`, so that only APKs signed with it are accepted.
- Consequence: the developer must keep the signing key safe and must publish the signed APK of every version. The alternative, where F-Droid signs with its own key, is not used.

## How F-Droid verifies the APK
1. F-Droid reads `versionName` and `versionCode` by regular expression from `app/build.gradle.kts` (literals only, [release](release.md)).
2. It builds the unsigned APK with the recipe: `subdir: app`, Gradle, and the output path of the unsigned release APK. AGP names it `app-release-unsigned.apk` when there is no signing config.
3. It replaces the `gradlew` files and does not need `gradle-wrapper.jar`.
4. It downloads the signed APK from `Binaries:` and compares the two, ignoring the signing block.
5. It copies the signature (the `apksigcopier` mechanism) when they match, and verifies the signing certificate against `AllowedAPKSigningKeys`.
6. It runs its scanner on the source and on the APK.

Facts that the reproducibility depends on, all measured on a small app:
- `dependenciesInfo { includeInApk = false; includeInBundle = false }` removes the only source of difference found, the "Dependency metadata" block of the signing block. The scanner also flags that block.
- `vcsInfo.include = false` is a precaution not tested with a Git repository.
- R8 obfuscation is on by default and the result was still byte-identical across folders, operating systems and JDK 21.
- `--no-build-cache` is used for the build that is compared.

## Metadata fields
The recipe is `metadata/org.vndba.app.yml` in `fdroiddata`. A draft was made on a spike and checked with `fdroid lint` and `fdroid rewritemeta`; the final file is written in lot L16. Descriptive text stays in the application repository (fastlane), not in the recipe.

| Field | Content | Status |
|---|---|---|
| `Categories` | `Game Helper`, `Internet` | Decided |
| `License` | `GPL-3.0-only` | Decided |
| `WebSite`, `SourceCode`, `IssueTracker`, `Changelog` | The GitHub repository, issues and releases | Recommended |
| `AntiFeatures` | None at first (`FDR-3`) | Decided |
| `RepoType`, `Repo` | `git` and the GitHub repository | Recommended |
| `Binaries` | The URL of the signed APK asset, with `%v` for `versionName` and `%c` for `versionCode`. The draft was `https://github.com/herbeth1u/VNDBA/releases/download/v%v/org.vndba.app_%c.apk`; the asset naming is a proposal | Open |
| `AllowedAPKSigningKeys` | The lower-case SHA-256 of the signing certificate, quoted. Known only after the keystore exists (end of lot L1) | Open |
| `Builds` | `versionName`, `versionCode`, `commit` (full hash of the tag), `subdir: app`, `gradle: [yes]`, `output: build/outputs/apk/release/app-release-unsigned.apk` | Recommended |
| `Builds.sudo` | Lines that install JDK 21 if the build server's default differs, because the server has no JDK resolver | Open |
| `UpdateCheckMode`, `AutoUpdateMode` | The draft used `Tags` with a `vX.Y.Z` pattern and `Version`, so that each tag adds a build | Open |

The category list of `fdroiddata` has 118 categories. `Visual Novel` exists but is used only by readers and engines of visual novels. `Games` does not exist. The owner chose `Game Helper` and `Internet`.

## Anti-features policy
- None at first. `Tracking` does not apply to telemetry that is opt-in, off by default, with informed consent and minimal data.
- Comparable clients of anime and manga databases declare `NonFreeNet`. A board game database client declares none.
- VNDB is a site whose code is open, but this was not verified. `NonFreeNet` and `TetheredNet` are decisions the F-Droid reviewers may take. If they ask, the owner decides, and a decision record is written.

## The `fdroiddata` procedure
Status: Open. No submission was made. The steps below are what the analysis supports; the review process itself was not observed.
1. Rehearse locally first (below), with the recipe in a local copy of `fdroiddata`.
2. Write the recipe with the real certificate fingerprint, `commit`, `versionName`, `versionCode`.
3. Run `fdroid lint` and `fdroid rewritemeta` on it. `fdroid lint` needs the `config/*.yml` files of `fdroiddata`.
4. Run a real `fdroid build` of the tag.
5. Submit the recipe to the `fdroiddata` repository and answer the reviewers.
6. After the first inclusion, each new tag is added to `Builds` (automatically if `AutoUpdateMode` is configured).
The first submission is in lot L16. It is the final test of the JDK and platform questions below.

## Local rehearsal at lot L0
Goal: gate G2. Run a local `fdroid build` of the skeleton and observe what F-Droid does.
- Environment: a Linux environment (native Linux, or WSL2 Ubuntu on Windows) with `fdroidserver` 2.4.6 in a Python virtual environment.
- `fdroid scanner` in APK mode needs `dexdump` from the Android build-tools under `ANDROID_HOME`.
- Observe: which JDK the build uses, what it downloads, whether platform 37.2 downloads, and whether the unsigned APK is identical to the one built in CI.
- Result (2026-12-15, WSL2 Ubuntu 24.04, fdroidserver 2.4.6, Temurin 21.0.13.1): "1 build succeeded", and the unsigned APK is identical to the one of a plain `assembleRelease --no-build-cache` (SHA-256 `ab8f65a2...2296`, 5,622,975 bytes). The JDK is the one named by `java_paths` in `config.yml`. Platform 37.2 and the build-tools were installed beforehand with `sdkmanager "platforms;android-37.2" "build-tools;36.0.0"` (they install on Linux); the log of `fdroid build` shows no SDK download, and the build fetched the Gradle distribution (through `gradlew-fdroid`) and the Gradle dependencies. Details and the five findings (`scandelete` for `build-logic/convention/build`, a pre-existing `build/<appid>` folder, `gradlew-fdroid` missing from the PyPI wheel, no hash for Gradle 9.9.4 in its table, `apksigner` on the `PATH` for `apksigcopier`) are in [release](release.md#gates-g2-and-g3-on-the-skeleton-lot-l0).
- In source mode the scanner does not read the version catalog and its exit code is unreliable: parse the JSON `errors`. APK mode is the real guard. The scanner does not inspect `.so` files.
- In APK mode (fdroidserver 2.4.6, `scanner.py`, read on 2026-12-14): the JSON on stdout is empty, because `scan_binary` only logs "Found N problems in <apk>" (level CRITICAL) and counts them. Measured on a GitHub Actions runner on 2026-12-15 (fdroidserver 2.4.6, Python 3.12.3, `dexdump` of build-tools 37.0.0, signatures from `suss`) on the unsigned release APK: exit code 0, nothing on stdout, both INFO lines present. Reading the source had suggested `{}`, so the verdict accepts an empty JSON and `{}`. The exit code is non-zero only with `--exit-code`. The two INFO lines "Scanning APK with dexdump for known non-free classes." and "Scanning APK for extra signing blocks." prove that the scan ran; `--verbose` shows them with `--json`. The check of the "Dependency metadata" block works only on a signed APK, because it reads the v2 and v3 signing block: the unsigned APK of `release-build` has none (measured: no `APK Sig Block 42` in the 5,622,975 byte skeleton APK, local Windows build).
- A clean scanner result is silent: a clean APK scan prints only information lines. Negative controls exist: `com.posthog:posthog-android` is flagged in source and in the APK, and an APK built without the `dependenciesInfo` setting is flagged for its "Dependency metadata" block.
- Record the result in the pull request of lot L0.

## Known unknowns
| Unknown | Where it is settled |
|---|---|
| The JDK of the F-Droid build server | The rehearsal of lot L0 and the first submission (lot L16) |
| Whether platform 37.2 downloads on the build server (gate G2). Fallback: an older Compose BOM. Known: it installs on Linux with `sdkmanager` (lot L0) | Lot L16 |
| Whether the build server accepts Gradle 9.9.4: `gradlew-fdroid` of fdroidserver 2.4.6 has no hash for it | Lot L16 |
| Whether `NonFreeNet` or `TetheredNet` are required by the reviewers | The first submission |
| The licence of the SQLite source compiled in the bundled library (the scanner does not inspect `.so` files) | Not planned |
| Reproducibility on the real app, with KSP outputs, Room schemas and generated sources (the skeleton passed: [release](release.md)) | Gate G3, lot L16 |
| `mapping.txt` equality across builds | Skeleton: identical in two clean clones and between the GitHub build and `fdroid build` (2026-12-15); real app: lot L16 |
| The asset naming scheme of `Binaries:` | Lot L16 |
| `UpdateCheckMode` and `AutoUpdateMode` values | Lot L16 |

## Open points
- The values marked Open in the metadata table.
- The anti-feature decisions of the reviewers.
- The F-Droid limits on the fastlane texts.
