# ADR 0017: The Gradle Plugin Portal is allowed for plugin resolution, restricted to `org.gradle`

Purpose: record why `BUILD-4` no longer bans the Gradle Plugin Portal, and how the Portal is used.
Status: Superseded by [ADR 0018](0018-build-logic-without-kotlin-dsl-and-the-plugin-portal.md)
Date: 2026-12-15

Superseded on 2026-12-15: `build-logic` no longer needs the Portal, and `BUILD-4` bans it again. The facts below (F-Droid accepts the Portal) stay true; the ban of ADR 0018 rests on availability, not on F-Droid policy.

## Context
- `BUILD-4` and [ADR 0005](0005-one-jdk-21-one-source-of-truth.md) said that F-Droid rejects the Gradle Plugin Portal, and listed only `google()` and `mavenCentral()` as repositories. No evidence for the Portal part was recorded: the rejection was proven for the Foojay resolver only.
- Pull request 3 of lot L0 added CI. On a runner with an empty Gradle cache, `build-logic` failed to resolve its plugins. `build-logic` applies `kotlin-dsl`, whose plugin marker `org.gradle.kotlin.kotlin-dsl` is published on the Gradle Plugin Portal only. With no `pluginManagement` block, Gradle falls back to the Portal for `build-logic`, and the Portal does not carry every Kotlin artifact (`kotlin-gradle-plugins-bom:2.4.21` was missing). Local builds passed only because the artifacts were cached.
- The owner asked to verify, before changing the rule, that F-Droid accepts the Portal.

## Decision
Status: Decided (project owner, pull request 3 of lot L0); Measured (scanner).
- The Gradle Plugin Portal is allowed, for plugin resolution only. `build-logic/settings.gradle.kts` declares `pluginManagement.repositories` as `google()`, `mavenCentral()` and `gradlePluginPortal()`, and the Portal is restricted with `content { includeGroupByRegex("org\\.gradle(\\..*)?") }`. Everything else is resolved from Google Maven and Maven Central.
- `BUILD-4` keeps "No Foojay resolver" and "No `org.gradle.java.home` in any committed file". It no longer bans the Portal.
- No other repository is added. A repository outside Google Maven, Maven Central and this restricted Portal needs a new decision record.

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| `google()` and `mavenCentral()` only in `pluginManagement` | Measured: fails, the `org.gradle.kotlin.kotlin-dsl` marker exists on the Portal only |
| Drop `kotlin-dsl` from `build-logic` | It is the plugin of the Gradle documentation for precompiled script plugins. Not worth a rewrite of the convention plugins to avoid a repository the scanner accepts |
| A plain `gradlePluginPortal()` with no filter | Works, but every plugin could then be resolved from the Portal. The filter keeps it to the Gradle-owned group |

## Consequences
- `build-logic` resolves on a fresh runner. The CI jobs `checks` and `release-build` no longer depend on a populated cache.
- The restriction is part of the contract: if a convention plugin needs a plugin of another group that only the Portal hosts, the filter must be widened by a new record.
- Risk accepted: the human review of the F-Droid inclusion request is not automated (see the open points).

## Evidence summary
- Policy text. The current official page (`f-droid.org/docs/Inclusion_Policy/`, read on 2026-12-15) lists Maven Central, Google Maven, OSS Sonatype, OSS JFrog, JitPack.io and Clojars as trusted Maven repositories, and does not mention the Gradle Plugin Portal, Foojay or toolchain provisioning. An older snapshot of the policy (a 2023 mirror) lists nine repositories, among them "Gradle plugin repo - hardcoded in Gradle, this repo hosts Gradle plugins". So the Portal was an explicit entry once, and is absent from the current list without a stated prohibition.
- Scanner source. `fdroidserver` 2.4.6, `scanner.py`, `scan_source`: the allowed repository patterns include `plugins.gradle.org/m2` with the comment "Gradle plugin repo". The `maven { url ... }` check (`MAVEN_URL_REGEX`) does not match the call `gradlePluginPortal()`.
- Real scanner run. `fdroidserver` 2.4.6 on Python 3.12.3, Ubuntu 24.04 (GitHub Actions runner), `fdroid scanner --verbose --exit-code org.vndba.app` in source mode on copies of the repository, one change per copy. Zero problems found for: the repository as it is; the proposed `build-logic/settings.gradle.kts` (restricted Portal); a bare `gradlePluginPortal()`; `maven { url = uri("https://plugins.gradle.org/m2/") }` in Kotlin and in Groovy syntax. Problems found (controls, so the run can fail): `maven { url = uri("https://example.com/maven") }` ("unknown maven repo"), a look-alike host `plugins.gradle.org.evil.example` ("unknown maven repo"), a `.jar` file in the tree ("Java JAR file"). In source mode the exit code was 0 even when a problem was found, so the verdict of that run reads the "N problems found" line, not the exit code.
- Used in practice. A code search on GitHub found `gradlePluginPortal` in `settings.gradle(.kts)` of Thunderbird for Android, NewPipe, StreetComplete and AntennaPod, which are distributed on F-Droid. The search shows the word in the file, not that the line is the active repository.
- Not verified. A full `fdroid build` of this project on the F-Droid build server (gate G2), and the decision of the F-Droid reviewers on the inclusion request. The Foojay resolver plugin (`id("org.gradle.toolchains.foojay-resolver-convention")`) was not flagged by the scanner in source mode in this run (zero problems), so the Foojay ban rests on the project's own rule and on `ADR 0005`, not on a scanner finding.

## Open points
- Does the F-Droid build server resolve the Portal for `build-logic` during the real build? Answered by the rehearsal of the `fdroiddata` recipe (gate G2).
- Is the Foojay resolver flagged by the scanner in another mode or with newer signatures? Not answered; the ban stays.
