# ADR 0005: One JDK (21), one source of truth, no Foojay

Purpose: record why the project uses a single JDK and how that choice is written once and read everywhere.
Status: Accepted
Date: 2026-12-14

## Context
- Earlier experiments used several JDKs (17 and 25 among them) in code, tests, CI and Android Studio. A mismatch between the launcher JDK, the project JDK and the JDK of the F-Droid build server is a common source of "works on my machine".
- F-Droid rejects the Foojay toolchain resolver, and its build server has no JDK resolver. (Correction of fact, 2026-12-15: this line also said that F-Droid rejects the Gradle Plugin Portal. That was not verified and is wrong for the scanner; see [ADR 0017](0017-gradle-plugin-portal-allowed-for-build-logic.md).)
- The project owner wants one JDK and one place to change it.

## Decision
Status: Decided; Measured on a spike.
- One JDK for everything: 21 (`BUILD-3`). Its single source of truth is the hand-written file `gradle/gradle-daemon-jvm.properties`, which contains exactly one line `toolchainVersion=21` (no vendor, no URL).
- No Foojay resolver and no `org.gradle.java.home` in a committed file (`BUILD-4`). The Gradle Plugin Portal clause that stood here is superseded by [ADR 0017](0017-gradle-plugin-portal-allowed-for-build-logic.md): the Portal is allowed for plugin resolution in `build-logic`, restricted to `org.gradle`. ADR 0017 is itself superseded by [ADR 0018](0018-build-logic-without-kotlin-dsl-and-the-plugin-portal.md): `BUILD-4` bans the Portal again, for availability and not because F-Droid rejects it.
- JDK 17 and JDK 25 are not used anywhere. `jvmTarget` is 21 for every module (`BUILD-5`).
- `build-logic` reads the file with `providers.fileContents` and derives the toolchain, `jvmTarget`, `compileOptions` and the KSP target. CI reads it in one shell line (with `tr -d '\r'` for Windows checkouts) and passes it to `actions/setup-java`.
- The file must always exist: a project without it cannot run any task, including the one that would generate it.

Status: Recommended.
- The `fdroiddata` recipe installs JDK 21 itself (`sudo:` lines) if the build server's default differs. The recipe is rehearsed with a local `fdroid build` at lot L0 (gate G2).

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| `./gradlew updateDaemonJvm` to generate the file | It needs a toolchain download repository (Foojay), which F-Droid rejects |
| The Foojay resolver plugin | Rejected by F-Droid; downloads a JDK silently |
| `org.gradle.java.home` in `gradle.properties` | A machine-specific path in a committed file |
| JDK 17 as the target | Not retained by the owner. JDK 17 is not used |
| JDK 25 | Not used, because Detekt 1.x is not compatible with a JDK above 21 (see below) |

### Why 21: the Detekt constraint
Detekt 1.x (1.23.8, the last stable version) is not compatible with a JDK above 21. This is the reason JDK 21 was chosen and JDK 25 is not used. Decided (project owner, pull request review).
- The JDK may be raised to 25 once Detekt 2.0 is released as a stable version and no other blocker remains. Detekt 2.0 is only a pre-release today, and pre-releases are not used (`DEPS-1`).
- Changing the JDK then takes a new ADR that supersedes this one, and one edit of `gradle/gradle-daemon-jvm.properties` (see above).
- Status: the incompatibility is a statement of the project owner. It was not reproduced in the spike: Detekt 1.23.8 was run on JDK 21 only.

## Consequences
- Each developer machine, CI runner and F-Droid recipe must provide a JDK 21 that Gradle detects. No JDK is downloaded.
- Changing the JDK means editing one number in the file, then installing the JDK on developer machines and updating the `fdroiddata` recipe.
- A stale `JAVA_HOME` or a `gradleJvm` entry in `.idea/gradle.xml` that points to another JDK makes the build fail instead of silently succeeding. Which of Android Studio's Daemon JVM criteria and a leftover `gradleJvm` entry wins when they disagree was not tested.
- Older shell scripts from experiments mention other JDKs and must not be copied.

## Evidence summary
Measured on a spike (JDK 21 only).
- Without a matching JDK 21 Gradle refuses to run ("Unable to download toolchain matching the requirements ... No defined toolchain download url"). This is the guard.
- With a launcher JDK other than 21 and a JDK 21 found by auto-detection, `gradlew --version` reported "Daemon JVM: Compatible with Java 21, any vendor" and `assembleDebug` succeeded.
- Class files version 65, D8 and R8 at minSdk 26, the Compose compiler and the stability check, the Koin and Konsist tests, Spotless and Detekt 1.23.8 (no unsupported-version error) all worked on JDK 21.
- A reproducible release build was byte-identical across two Windows folders and Windows against Linux (JDK 21 only; 1,137,200 bytes in the last run).
- Not tested: Java 21 APIs that need desugaring on API 26; the build server's own JDK; Detekt 1.23.8 on Kotlin 2.4 and 2.5 syntax.

## Open points
- The JDK of the F-Droid build server and whether platform 37.2 downloads there (gate G2).
- Android Studio's preference between the Daemon JVM criteria and `gradleJvm`.
- Detekt 1.23.8 with Kotlin 2.5 syntax: lot L0.
