# Build and toolchain

Purpose: define the toolchain versions, the single JDK rule, the version catalog, versioning, R8, reproducibility and the release pipeline.
Status: draft for 5.0.0, last reviewed 2026-12-14

## Rules
| ID | Rule | Status |
|---|---|---|
| BUILD-1 | Gradle 9.9.4, Android Gradle Plugin 9.5.3 with its built-in Kotlin, Kotlin 2.5.0 declared explicitly in the version catalog. | Measured |
| BUILD-2 | `compileSdk` is 37.2 (`release(37) { minorApiLevel = 2 }`), `targetSdk` 37, `minSdk` 26. | Measured; Open (risk G2) |
| BUILD-3 | One JDK for everything: 21. Its single source of truth is the hand-written file `gradle/gradle-daemon-jvm.properties` with one line `toolchainVersion=21`. | Decided; Measured |
| BUILD-4 | No Foojay resolver. No `org.gradle.java.home` in any committed file. No Gradle Plugin Portal: `gradlePluginPortal()` appears in no settings or build file, and `google()` and `mavenCentral()` are the only repositories, in every build, `build-logic` included. | Decided |
| BUILD-5 | JDK 17 and JDK 25 are not used anywhere (code, tests, CI, project, Android Studio). `jvmTarget` is 21 for every module. | Decided |
| BUILD-6 | The version catalog `gradle/libs.versions.toml` is mandatory. No dependency, plugin or version is declared inline. | Decided |
| BUILD-7 | `versionCode` and `versionName` are literals in `defaultConfig` of `app/build.gradle.kts`, and nowhere else. `versionCode = major * 10000 + minor * 100 + patch` (5.0.0 gives 50000). | Decided (formula); Measured (literals) |
| BUILD-8 | A continuous integration check fails when the tag `vX.Y.Z` differs from `versionName`. | Recommended |
| BUILD-9 | Release builds are reproducible: `dependenciesInfo { includeInApk = false; includeInBundle = false }`, `vcsInfo.include = false`, R8 defaults, `--no-build-cache`. | Measured |
| BUILD-10 | Build, signing and release are done by GitHub Actions on a tag `vX.Y.Z`, with `assembleRelease`. A local release build is allowed for tests that need R8 (for example the telemetry tests); it is never signed with the release key and never published. The Gradle property `vndba.debugSignedRelease=true`, in the `gradle.properties` of the user, signs it with the debug key, so that it can be installed; CI refuses the property. | Decided; the property: owner, 2026-12-30, review of the pull request 228 |
| BUILD-11 | One universal APK, no ABI splits. | Decided |
| BUILD-12 | `gradle.properties` carries the performance and AndroidX settings listed below. | Measured |
| BUILD-13 | Dependencies between modules are declared with typesafe project accessors (`implementation(projects.data.vnlist)`), never with `project(":data:vnlist")`, whenever the accessor exists. The feature preview `TYPESAFE_PROJECT_ACCESSORS` is enabled in `settings.gradle.kts`. | Decided |
| BUILD-14 | `gradle-wrapper.properties` has `distributionSha256Sum`, the checksum that Gradle publishes for the distribution (`<distributionUrl>.sha256`). It changes with the version, and the wrapper refuses a download that does not match. | Decided (owner, 2026-12-31); Measured |

## Versions
Starting versions, stable only, resolved from Maven metadata on 2026-12-13 (KSP: 2026-12-31). The full table is in [dependencies](dependencies.md).
- Gradle 9.9.4, AGP 9.5.3, Kotlin 2.5.0, KSP 2.3.16, Compose BOM 2026.12.00, fdroidserver 2.4.6.
- AGP 9 has its own built-in Kotlin (2.2.10). Declaring Kotlin 2.5.0 explicitly in the catalog and applying `kotlin("jvm")` upgrades Kotlin for the whole build, `:app` included. It works and is accepted as a global effect.
- Compose BOM 2026.12.00 requires `compileSdk` 37.1 or higher. Platform 37.2 is installed manually on the development machine. Risk (gate G2): the F-Droid build server must be able to download platform 37.2. Fallback: an older BOM.

## One JDK, one source of truth
Status: Decided; Measured on a spike.

Rules of `BUILD-3` to `BUILD-5` in practice:
- The file `gradle/gradle-daemon-jvm.properties` contains exactly one line: `toolchainVersion=21`. No vendor, no download URL. It is written by hand.
- `build-logic` reads that file (with `providers.fileContents`, configuration-cache safe) and derives the toolchain, `jvmTarget`, `compileOptions`, and the KSP target. `build-logic`'s own build reads it too.
- CI reads the file in one shell line and passes the value to `actions/setup-java`: `sed -n 's/^toolchainVersion=//p' gradle/gradle-daemon-jvm.properties | tr -d '\r'`. The `tr -d '\r'` is needed on a Windows checkout (otherwise the value is `21\r`).
- To change the JDK, edit that one number. Outside the repository, install the new JDK on developer machines and update the `fdroiddata` recipe (`sudo:` lines installing the JDK, if the build server's default JDK differs).
- The file must always exist: because `build-logic` reads it at configuration time, a project without it cannot run any task, including the one that would generate it (the bootstrap trap).
- `./gradlew updateDaemonJvm` cannot be used: it needs a toolchain download repository (Foojay), which is on the Gradle Plugin Portal only, and F-Droid rejects Foojay. So no JDK is downloaded: each developer machine, CI runner and F-Droid recipe must provide a JDK 21 that Gradle detects (JAVA_HOME, `~/.jdks`, `~/.gradle/jdks`, Program Files, package-manager locations).
- Measured: without a matching JDK 21 Gradle refuses to run the build ("Unable to download toolchain matching the requirements ... No defined toolchain download url") instead of silently using another JDK. This is the guard that keeps any other JDK out.
- Measured: with a launcher JDK other than 21 and a JDK 21 found by auto-detection, `gradlew --version` reported "Daemon JVM: Compatible with Java 21, any vendor" and `assembleDebug` succeeded in the project folder.
- Measured on JDK 21 only: class files version 65, D8 and R8 at minSdk 26, Compose compiler and stability check, Koin and Konsist tests, Spotless, Detekt 1.23.8 (no unsupported-version error) all work. Not tested: Java 21 APIs that would need desugaring on API 26.

### Developer machine checks
Details and the checklist are in [machine setup](../process/machine-setup.md). Facts that the architecture depends on:
- `JAVA_HOME` must point to a JDK 21 (or be unset with a JDK 21 in a detected location). A stale `JAVA_HOME` makes Gradle refuse the build.
- In Android Studio, Settings, Build Tools, Gradle must show the Daemon JVM criteria "Java 21", and `.idea/gradle.xml` must not keep a `gradleJvm` entry that points to another JDK. Which of the two wins when they disagree was not tested.
- Shell scripts written for earlier experiments still mention other JDKs. Do not copy them as they are.

## Project accessors
Status: Decided; Measured on Gradle 9.9.4.
- `settings.gradle.kts` calls `enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")` (`BUILD-13`). Measured: without it, Gradle 9.9.4 does not generate the accessors and `projects.feature.vnlist` does not compile.
- A module path maps to an accessor segment by segment: `:data:vnlist` is `projects.data.vnlist`, `:core:common` is `projects.core.common`.
- `project(":x:y")` is allowed only where no accessor exists (for example a path built at run time). None is needed so far.
- A new module ([modules](modules.md)) is added to `settings.gradle.kts` and used through its accessor.

## Version catalog
`gradle/libs.versions.toml` holds every library, plugin and version (`BUILD-6`). The Spotless and Detekt plugins used by a convention plugin as `compileOnly` must also be declared in the root `plugins {}` block with `apply false`. Convention plugins live in `build-logic`. `google()` and `mavenCentral()` are the only repositories, in every build, `build-logic` included. `build-logic` does not apply `kotlin-dsl` (its plugin marker is on the Gradle Plugin Portal only, which failed in CI): it applies `java-gradle-plugin`, the Kotlin JVM plugin and the SAM-with-receiver plugin ([ADR 0018](../decisions/0018-build-logic-without-kotlin-dsl-and-the-plugin-portal.md), Accepted; it replaces [ADR 0017](../decisions/0017-gradle-plugin-portal-allowed-for-build-logic.md)). The Portal is banned for availability and determinism, not because F-Droid rejects it (it does not). The URLs are the canonical ones of `google()` and `mavenCentral()`: no origin host, no mirror.

## `gradle.properties`
```properties
org.gradle.jvmargs=-Xmx3g -Dfile.encoding=UTF-8
org.gradle.parallel=true
org.gradle.configuration-cache=true
org.gradle.caching=true
android.useAndroidX=true
kotlin.code.style=official
```
- 3 GB of heap was enough for a small spike; the real app may need more.
- CI caches the Gradle dependencies (`cache: gradle` of `actions/setup-java`: `~/.gradle/caches` and `~/.gradle/wrapper`) in every job, and never the build cache: every Gradle call of CI has `--no-build-cache`, and the reproducibility job deletes `~/.gradle/caches/build-cache-*` because the F-Droid recipe cannot pass the flag ([ADR 0018](../decisions/0018-build-logic-without-kotlin-dsl-and-the-plugin-portal.md)).
- Release builds, reproducibility builds and Compose stability checks always run with `--no-build-cache`: a build cache hit could hide a non-deterministic task, and a cache hit leaves the Compose report files empty.
- Measured (spike, tiny code base, indicative): clean release build 124 s without a daemon, 42 s with a warm daemon; a clean release with a build cache hit 6 s; the incremental loop 4 to 5 s. Chain tasks in one Gradle invocation in CI.

## Versioning
- Literals only, because F-Droid reads `versionName` and `versionCode` with a regular expression from `build.gradle(.kts)` without running Gradle. Measured: literals in `defaultConfig` (with a convention plugin applied by id or by alias) are parsed correctly; values read through `providers.gradleProperty`, a top-level `val`, or computed from `versionName` fail or give wrong results.
- The convention plugin must not set `versionName` or `versionCode`.
- A unit test or Gradle task asserts the formula; a CI check compares the tag to `versionName` (`BUILD-8`).
- Do not keep `VERSION_NAME` in `gradle.properties`.

## R8 and reproducibility
Status: Measured on a spike. To redo on the real app (lot L0 for the skeleton, lot L16 for the app).
- R8 default obfuscation is on. `proguard-rules.pro` has `-keepattributes SourceFile,LineNumberTable`, `-renamesourcefileattribute SourceFile` and the one Room rule of `ARCH-DATA-9`. No other keep rule was needed for Navigation 3 keys, Room, Koin, Ktor, Coil, DataStore and PostHog.
- `mapping.txt` is kept for every release (used to read crash traces with R8 `retrace`; the procedure is in `docs/telemetry/operations.md`). `-dontobfuscate` is forbidden.
- Reproducibility was proven on a small app: two `assembleRelease` builds were byte-identical across two Windows folders, Windows against Linux, and JDK 21 only (same size, 1,137,200 bytes, in the last run).
- The only source of non-determinism found was the "Dependency metadata" block of the APK signing block, removed by `dependenciesInfo { includeInApk = false; includeInBundle = false }`. The F-Droid scanner also flags that block.
- `vcsInfo.include = false` is a precaution, not tested with a Git repository.
- F-Droid's flow (unsigned build, then copying the developer's signature with `apksigcopier`) reproduced the developer-signed APK exactly on the spike.
- Not covered: KSP outputs, Room schemas and generated sources of the real app, and `mapping.txt` equality across builds.

## Release pipeline
Status: Decided (A8), Recommended (details). The workflow files are written at lot L0.
1. A tag `vX.Y.Z` triggers a GitHub Actions workflow. Build, signing and release are done there only.
2. `./gradlew assembleRelease --no-build-cache`, with Gradle signing: a `signingConfig` reads the keystore, passwords and alias from environment variables and exists only when they are present. Without the secrets (including the F-Droid build) the APK stays unsigned, unless a developer asks for the debug key (`BUILD-10`).
3. The keystore, passwords and alias are GitHub secrets. They are never committed. Pull requests get no secrets and the workflow never uses `pull_request_target`.
4. The SHA-256 fingerprint of the signing certificate is printed in the job summary. The signed APK is published as an asset of the GitHub release (the target of `Binaries:` in the F-Droid metadata).
5. A reproducibility job runs on a tag (and on demand), never on pull requests. It runs a real `fdroid build` (fdroidserver, with a local copy of the `fdroiddata` recipe) and compares the result with the signed APK of the release using `apksigcopier`. A second `assembleRelease` would add nothing over the release job.
6. Known limit: the job's JDK and SDK are the runner's, not the F-Droid build server's. The submission to `fdroiddata` remains the final test. The availability of a protected GitHub `environment` is not verified.
7. The keystore is created at the end of lot L1 (JDK 21 `keytool`, backed up elsewhere) and the secrets added then. Secret names are fixed at that time.

Other jobs (workflows `checks` and `release-build`, scanner step) are in [quality gates](quality-gates.md). CI duration estimates, not measured on GitHub: `checks` 8 to 15 min, `release-build` 8 to 12 min, reproducibility 20 to 30 min.

## F-Droid facts that shape the build
- Licence: `GPL-3.0-only`. Categories: `Game Helper` and `Internet`. Anti-features: none declared at first.
- Signing path B: the developer signs the APK with a new keystore (the earlier certificate is abandoned). The certificate SHA-256 goes in `AllowedAPKSigningKeys`, which must be quoted in YAML (an all-digit value is parsed as a number).
- F-Droid replaces `gradlew` files and does not need `gradle-wrapper.jar`.
- The F-Droid scanner reads the project and the APK. In source mode it does not read the version catalog and its exit code is unreliable: parse the JSON. APK mode is the real guard and needs `dexdump`; in APK mode the JSON is empty (or `{}`) and the verdict comes from `--exit-code` and the log ([fdroid](../process/fdroid.md), `FDR-5`). It does not inspect `.so` files.
- `com.posthog:posthog-android` is flagged by the scanner and must never be used.
- A local `fdroid build` (WSL) was rehearsed on the skeleton at lot L0 (gate G2, passed on 2026-12-15): it uses the JDK named by `java_paths` in its `config.yml`, and its APK is identical to the one of a plain `assembleRelease`. The F-Droid build server has no JDK resolver (`BUILD-4`), so the recipe installs JDK 21 itself. Findings: the recipe needs `scandelete` for `build-logic/convention/build`, and `gradlew-fdroid` of fdroidserver 2.4.6 has no hash for Gradle 9.9.4 ([release](../process/release.md)).
- The fastlane layout and the F-Droid metadata draft are written at lot L16 (and described in [release](../process/release.md) and [fdroid](../process/fdroid.md)).

## Open points
- Whether platform 37.2 downloads on the F-Droid build server, and the build server's JDK (platform 37.2 installs on Linux with `sdkmanager`: measured on the GitHub runner and in WSL, 2026-12-15). Whether the build server accepts Gradle 9.9.4, which `gradlew-fdroid` 2.4.6 has no hash for. Lot L16.
- Whether Android Studio prefers the Daemon JVM criteria or a leftover `gradleJvm` entry.
- Reproducibility on the real app and with R8 on the real code (lots L0 and L16).
- Detekt 1.23.8 on Kotlin 2.4 and 2.5 syntax: lot L0.
