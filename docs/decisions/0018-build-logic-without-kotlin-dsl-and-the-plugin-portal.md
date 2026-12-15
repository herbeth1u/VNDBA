# ADR 0018: `build-logic` does not apply `kotlin-dsl`, so no build resolves anything from the Gradle Plugin Portal

Purpose: record why `build-logic` is built with `java-gradle-plugin`, the Kotlin JVM plugin and the SAM-with-receiver plugin instead of `kotlin-dsl`, and what that removes.
Status: Proposed
Date: 2026-12-15

This record supersedes [ADR 0017](0017-gradle-plugin-portal-allowed-for-build-logic.md) once the owner accepts it. Until then the code of the pull request is the proposal.

## Context
- [ADR 0017](0017-gradle-plugin-portal-allowed-for-build-logic.md) allowed the Gradle Plugin Portal in `build-logic`, restricted to the group `org.gradle`, because the plugin marker `org.gradle.kotlin.kotlin-dsl` is published there only. It rejected "drop `kotlin-dsl`" as "not worth a rewrite".
- The end-to-end rehearsal of the `release` workflow (2026-12-15) showed the cost of that choice. The Portal failed to serve `org.gradle.kotlin.kotlin-dsl:6.7.13` in four CI jobs of two runs (`scan`, `scanner-control` and `reproducibility` on `v0.0.1`; `scan` on `v0.0.2`), each time with "could not resolve plugin artifact ... Searched in: Google, MavenRepo, Gradle Central Plugin Repository". Every job passed on `gh run rerun --failed`. A job that starts with an empty Gradle cache depends on the Portal being up at that second.
- A retry step or a cache would hide the failure, not remove it, and the owner asked for a deterministic fix.
- Measured on 2026-12-15 (HTTP status of a `HEAD` request): the POM of `org.gradle.kotlin:gradle-kotlin-dsl-plugins:6.7.13` is 404 on Maven Central and on Google Maven and 200 on the Portal. The markers of `org.jetbrains.kotlin.jvm` and `org.jetbrains.kotlin.plugin.sam.with.receiver` are 200 on Maven Central.

## Decision
Status: Proposed (the owner decides).
- `build-logic/convention` applies `java-gradle-plugin`, `org.jetbrains.kotlin.jvm` and `org.jetbrains.kotlin.plugin.sam.with.receiver` (the last two from the version catalog, on the same `kotlin` version), declares `implementation(gradleKotlinDsl())`, and configures `samWithReceiver { annotation("org.gradle.api.HasImplicitReceiver") }`. That is what `kotlin-dsl` does for convention plugins written as classes.
- Kotlin `apiVersion` and `languageVersion` of `build-logic` are 2.4, the Kotlin that Gradle 9.9.4 embeds (`./gradlew --version`), because the plugin classes run on Gradle's runtime.
- `build-logic/settings.gradle.kts` declares `google()` and `mavenCentral()` in `pluginManagement`, with no Portal. No build of the project resolves anything from the Portal. `BUILD-4` is unchanged (it never mentioned the Portal after ADR 0017).
- The new catalog entry is a plugin of the Kotlin distribution, at the same version as the Kotlin plugin, used by `build-logic` only. It is not a new third-party library; the owner confirms it all the same (`DEPS-5`).

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| A retry step in each CI job | Not deterministic: it lowers the chance of a failure, and every retry costs minutes of every run |
| A cache of `~/.gradle` between jobs, as the only answer to the failure | Not deterministic: an empty or evicted cache brings the failure back, and the cold start is also what F-Droid does. Accepted by the owner on 2026-12-15 as a complement, not as the fix: see "Dependency cache in CI" below |
| Mirror the Portal artifacts in the repository or another host | A repository outside Google Maven and Maven Central needs its own decision, and a copy of binaries in the source tree breaks `FDR` scanner rules |
| Keep `kotlin-dsl` and pin a Gradle distribution that bundles it | `kotlin-dsl` is a plugin resolved from a repository, not a part of the distribution |
| Rewrite the convention plugins without receivers (no `sam-with-receiver`) | Measured: at least 36 compile errors in at least six files (the log of the failed build is truncated), in `register(...) { }` and `configureEach { }` blocks. More code to change and to keep, for no gain |

## Consequences
- The only hosts that a build contacts are `services.gradle.org` (the wrapper), Google Maven and Maven Central. The Portal, the only host that failed, is out of the picture, and so is the open question of ADR 0017 about the F-Droid build server resolving it.
- Not removed: the availability of Maven Central, Google Maven and `services.gradle.org`. No design can remove it for a build that starts with an empty cache. Measured on 2026-12-15, after this record was first written: Maven Central also fails. In the `reproducibility` job of the run of `v0.0.3` (three attempts, on three runners, between 14:10 and 14:45 UTC), `repo.maven.apache.org` answered `HTTP 429` to every request for the marker POM of `org.jetbrains.kotlin.jvm` 2.5.0, Gradle gave up after its three attempts and reported the plugin as not found. The same URL answered 200 to 40 of 40 requests from another runner (both hosts, curl and a Gradle-like user agent). So the failure is a throttling of the runner, not a missing artifact, and it can hit the Portal and Maven Central alike. This record removes one host from the build; it does not make resolution deterministic.
- `build-logic` has two more plugins to keep in step with Kotlin. The Kotlin version is already the single `kotlin` entry of the catalog.
- If a future convention plugin needs a plugin that only the Portal hosts, it needs a new record.

## Dependency cache in CI
Decided by the owner on 2026-12-15, after the throttling by Maven Central above. Canonical repository URLs only (`google()` and `mavenCentral()`): no origin host as a primary or a fallback, and no change of Gradle's retry settings.
- Every job that runs Gradle sets `cache: gradle` on `actions/setup-java` (no new action). That caches `~/.gradle/caches` and `~/.gradle/wrapper`, keyed on the hash of the Gradle build files, the wrapper properties and the version catalog. There is no fallback to an older key (measured: a changed `app/build.gradle.kts` gave `gradle cache is not found`), so the first run after a change of those files is cold, and that run is the push to `v5`, before any tag.
- One key per dependency set, not one for all jobs. The first job to save a key wins and the others get "Unable to reserve cache"; measured on the first push to `v5`: `checks` saved, `release-build` did not, and the cache lacked `org.jetbrains.kotlin:compose-group-mapping:2.5.0`, which only a release build resolves. The `release` dispatch on `v5` then went to Maven Central for it and got HTTP 429, with both caches restored. So `checks` hashes `checks.yml` as well (its own key), and `release-build.yml` and every job of `release.yml` hash `release-build.yml` (one key, saved by the pushes to `v5` and read by a tag). A change of a workflow file starts that key cold once.
- The build cache is a different thing and stays off: every Gradle call of CI has `--no-build-cache` (the two calls of `checkScannerOutput` and `checkVersionTag` that did not have it now do). The F-Droid recipe cannot pass the flag and `gradle.properties` has `org.gradle.caching=true`, so the `reproducibility` job deletes `~/.gradle/caches/build-cache-*` before `fdroid build` and again at the end, so that it neither reads nor saves a build cache.
- Scope: GitHub gives a run the caches of its own ref and of the default branch (`v5`). A tag run reads what the pushes to `v5` saved; a pull request reads its own and `v5`'s. A cache only helps when it exists: a cold or evicted cache gets the same network resolution as before, so this reduces the exposure to throttling and does not remove it. That is why the record does not claim a deterministic fix.
- No dependency verification (`verification-metadata.xml`) exists, so a restored cache is trusted as it is. The scope rule above is the protection: only runs of the repository write the caches that its release runs read.

## Evidence summary
- Local, Windows, JDK 21, Gradle 9.9.4, a new empty `GRADLE_USER_HOME` for each run (indicative, not a CI figure): `:build-logic:convention:compileKotlin` passes; then `spotlessCheck detekt checkModuleGraph` (176 s), `clean checkComposeStability --strict` (76 s) and `test` (130 s) all pass with the three commands of the `checks` workflow, and `--info` logs of those runs name `plugins.gradle.org` zero times. The fresh cache holds 141 artifact groups and none of them starts with `org.gradle`.
- Without `samWithReceiver`, the same build fails with at least 36 unresolved references in at least six files (`ComposeStabilityCheckPlugin`, `ComposeStabilityConventionPlugin`, `ModuleGraphPlugin`, `QualityConventionPlugin`, `ScannerOutputPlugin`, `VersionTagPlugin`): the lambdas lose their receiver.
- GitHub, pull request 153, on the commit of this change: `checks` and `release-build` pass. Release rehearsal on `v0.0.3`: `build`, `publish`, `scan` and `scanner-control` pass. `reproducibility` fails three times with the 429 above; it never reached the code of this change.
- GitHub, pull request 153, commit `25214570` (2026-12-15), the dependency cache: the first `checks` run, with an empty cache, failed on the same HTTP 429 for the Kotlin JVM plugin marker (so the cache cannot help a cold start). `release-build` passed in the same push and saved two caches: dependencies 684 MiB and wrapper 128 MiB. The re-run of `checks` restored both ("Cache restored successfully"), its three Gradle steps passed in 32 s, 26 s and 48 s, and its log has no `Downloading https` line. These caches belong to the ref of the pull request: a tag run cannot read them.
- A local `fdroid build` (WSL) of the changed tree passed with a warm Gradle cache, which proves little; with an empty cache the same build did not finish in 5 minutes on that machine (not a figure of the CI).
- Not verified: the F-Droid scanner on the changed `settings.gradle.kts` in the F-Droid flow.

## Open points
- The owner accepts or rejects the record, and the new catalog entry.
- The throttling of the runners by Maven Central (see the consequences): mitigated by the dependency cache above, not removed. Not measured yet: a `release` run (tag) with a warm cache, which needs the caches to exist on `v5` first (the first pushes to `v5` after the merge save them), and whether the `fdroid build` of the `reproducibility` job reads `~/.gradle` at all.
