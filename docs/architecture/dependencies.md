# Dependencies

Purpose: list the validated stack with versions and licences, the pre-releases deliberately not used, and the rule for adding a library.
Status: draft for 5.0.0, last reviewed 2026-12-15

## Rules
| ID | Rule | Status |
|---|---|---|
| DEPS-1 | Only stable versions of libraries are used (no alpha, beta, rc, milestone, snapshot). Experimental APIs of a stable version (`@OptIn`) are allowed. | Decided |
| DEPS-2 | Every library is free and open source, official and well maintained, and comes from Maven Central or Google Maven. No JitPack. No Google proprietary library, no Firebase, no Play Services. | Decided |
| DEPS-3 | Every dependency, plugin and version is declared in the version catalog. | Decided |
| DEPS-4 | A thin library that would contain little logic is implemented by hand instead. | Decided |
| DEPS-5 | A new library needs a proposal, a validation by the project owner, then an entry in the catalog. Adding a library never requires touching the Konsist or Detekt rules. | Decided |
| DEPS-6 | The latest stable version is resolved from Maven metadata at the time of adding, not from memory. The date is recorded in the proposal. | Decided |
| DEPS-7 | There is one HTTP stack: Ktor with the OkHttp engine, Coil and PostHog run on OkHttp too, each library with its own `OkHttpClient` built by a factory of `:core:network` ([ADR 0016](../decisions/0016-one-okhttpclient-per-library.md)). Gradle resolves OkHttp to 5.5.1. | Decided; Measured |
| DEPS-8 | PostHog is `com.posthog:posthog` (core) behind a wrapper. `com.posthog:posthog-android` is never used: the F-Droid scanner flags it. | Decided; Measured |
| DEPS-9 | The Coil network artifact is `coil-network-okhttp`. The `coil-network-cache-control` artifact is not used (default cache behaviour kept). | Decided |
| DEPS-10 | Every version declared in the `[versions]` table of the catalog has, on the line above it, a comment with the URL of the release notes of that version. A version is never added, or changed, without its URL, and the URL is checked to resolve. | Decided |

## Validated stack
Versions were resolved from Maven metadata on 2026-12-13. Licences are those of the POM of the exact version, unless noted. The versions of the libraries that lot L1 adds to the catalog (Navigation 3, `lifecycle-viewmodel-navigation3`, `material3-adaptive-navigation-suite`, `adaptive`, `adaptive-navigation3`, `androidx.window`, `savedstate-compose`, `core-splashscreen`) were resolved again from Google Maven metadata on 2026-12-15: each is the latest stable version and none changed.

| Library | Version | Licence | Role | Note |
|---|---|---|---|---|
| Gradle | 9.9.4 | Apache-2.0 | Build tool | |
| Android Gradle Plugin | 9.5.3 | Apache-2.0 | Build | Built-in Kotlin; see [build and toolchain](build-and-toolchain.md) |
| Kotlin (plugin, stdlib, Compose compiler plugin) | 2.5.0 | Apache-2.0 | Language | |
| Kotlin SAM-with-receiver plugin (`org.jetbrains.kotlin.plugin.sam.with.receiver`) | 2.5.0 (the Kotlin version) | Apache-2.0 | `build-logic` only, in place of `kotlin-dsl` | Accepted by the owner on 2026-12-15 in [ADR 0018](../decisions/0018-build-logic-without-kotlin-dsl-and-the-plugin-portal.md) |
| KSP | 2.3.16 | Apache-2.0 | Annotation processing | Applied in `:app` only for Room. Updated from 2.3.15 (resolved from Maven Central on 2026-12-31) for the fix of the incremental snapshots ([testing](../process/testing.md#commands)) |
| Compose BOM | 2026.12.00 | Apache-2.0 | UI | Requires compileSdk 37.1 or higher |
| Material 3 | 1.5.0 (from the BOM) | Apache-2.0 | UI | |
| `activity-compose` | 1.13.0 | Apache-2.0 | Activity integration | |
| Lifecycle (`viewmodel-compose`, `runtime-compose`) | 2.11.1 | Apache-2.0 | State collection | |
| `lifecycle-viewmodel-navigation3` | 2.11.1 | Apache-2.0 | ViewModel store decorator | |
| Navigation 3 (`navigation3-runtime`, `navigation3-ui`) | 1.2.2 | Apache-2.0 | Navigation | |
| `material3-adaptive-navigation-suite` | 1.5.0 | Apache-2.0 | Bottom bar and rail | |
| `adaptive` | 1.3.0 | Apache-2.0 | Window adaptive info | |
| `adaptive-navigation3` | 1.3.0 | Apache-2.0 | `ListDetailSceneStrategy` | Needs `ExperimentalMaterial3AdaptiveApi`, allowed |
| `androidx.window` | 1.5.1 | Apache-2.0 | Window size | |
| `savedstate-compose` | 1.5.0 | Apache-2.0 | Saved state | |
| `datastore-preferences` | 1.3.0 | Apache-2.0 | Preferences, token, consent | Brings one `.so` per ABI. In the catalog since lot L4 (step 2) |
| `datastore-tink` | 1.3.0 | Apache-2.0 | Encrypts the DataStore file of the session | Validated by the owner on 2026-12-22, review of the pull request 180 (`DEPS-5`). In the catalog since lot L4 (step 2) |
| `com.google.crypto.tink:tink-android` | 1.20.0 | Apache-2.0 (POM) | `Aead` and `AndroidKeystore` | Transitive, brought by `datastore-tink`; brings `gson`. Not declared in the catalog. The F-Droid scanner in APK mode finds nothing in an APK that holds both libraries (measured on 2026-12-22, prototype P5 of the [references of lot L4](../specs/L4/references.md#prototypes-and-measurements)) |
| `androidx.browser` | 1.10.0 | Apache-2.0 | Custom tabs for external links | Works on API 26 and 36. In the catalog since lot L4 (step 6) |
| `core-ktx` | 1.20.0 | Apache-2.0 (POM) | `String.toUri()` in `:domain:web` and `:core:ui` | Validated by the owner on 2026-12-22, review of the pull request 184 (`DEPS-5`). Latest stable. Other libraries already bring `core` and `core-ktx` 1.19.0 into the APK. In the catalog since lot L4 (step 6) |
| `core-splashscreen` | 1.2.0 | Apache-2.0 (POM, 2026-12-15) | Splash screen at startup | Latest stable (the POM on Google Maven is dated 2025-11-05). In the catalog since lot L1; the scanner run in APK mode is done when a module first uses it |
| Koin (`koin-core`, `-android`, `-compose`, `-compose-viewmodel`, `-core-viewmodel`) | 4.2.2 | Apache-2.0 | Dependency injection | No annotations, no `koin-compose-navigation3` |
| `koin-test`, `koin-test-junit4` | 4.2.2 | Apache-2.0 | Tests | `verify()` is experimental, tests only |
| Ktor (`ktor-client-core`, `ktor-client-okhttp`, `ktor-client-content-negotiation`, `ktor-serialization-kotlinx-json`, `ktor-client-encoding`, `ktor-client-logging`; `ktor-client-mock` for tests) | 3.6.3 | Apache-2.0 | HTTP client | Engine OkHttp. Plugins: `ContentNegotiation` with `json(NetworkJson)`, `ContentEncoding` (gzip) and `HttpTimeout` always, `Logging` in debug builds only ([ADR 0022](../decisions/0022-vndb-client-in-two-support-modules.md)). In the catalog from lot L2, step 2 |
| OkHttp (`com.squareup.okhttp3:okhttp`) | 5.5.1 | Apache-2.0 | HTTP stack | Chosen by conflict resolution over PostHog's 4.12.1. A direct dependency of `:core:network` from lot L2 |
| `mockwebserver3` | 5.5.1 | Apache-2.0 | Tests | In the catalog from lot L2, step 2 |
| `kotlinx-serialization-json` and plugin | 1.13.0 and 2.5.0 | Apache-2.0 | JSON | In the catalog since lot L1 pull request 3, for the `@Serializable` navigation keys. Already in this table, so no new proposal |
| `kotlinx-coroutines` (`core`, `test`) | 1.11.0 | Apache-2.0 | Coroutines | |
| `kotlinx-collections-immutable` | 0.5.2 | Apache-2.0 | Stable collections for UiState | |
| Coil 3 (`coil-compose`, `coil-network-okhttp`) | 3.7.0 | Apache-2.0 | Images | `:core:media` only, lot L7 |
| Room 3 (`room3-runtime`, `room3-compiler`, plugin `androidx.room3`) | 3.0.3 | Apache-2.0 | Local database | |
| `room3-testing` | 3.0.3 (the version of `room3`, resolved on Google Maven on 2026-12-21, `DEPS-6`) | Apache-2.0 | `MigrationTestHelper`, to test the migrations of the real database after 5.0.0 | Allowed, and not in the catalog: nothing is tested with it before 5.0.0, and no test of a fake database is written (owner, review of the pull request 178, 2026-12-21). The first lot that ships a `Migration` adds it to the catalog, in test scope only (nothing in the APK), and chooses the module that can run it: `MigrationTestHelper` does not run in a JVM test of `:app` (measured, ADR 0024). A hand-written implementation is not possible, because the helper reads the exported schema files. The owner validated this proposal by merging the specification of lot L3 (`DEPS-5`) |
| `androidx.sqlite:sqlite-bundled` | 2.7.1 | Apache-2.0 (POM) | SQLite driver | Provides four `libsqliteJni.so`; the compiled SQLite source licence was not read |
| PostHog core `com.posthog:posthog` | 7.4.4 | MIT | Opt-in telemetry | Behind a wrapper. In the catalog since lot LT |
| Konsist | 0.18.1 | Apache-2.0 | Architecture tests | Test only |
| Detekt | 1.23.8 | Apache-2.0 | Static analysis | |
| Spotless plugin | 8.12.0 | Apache-2.0 | Formatting | |
| ktlint | 1.8.0 | MIT | Formatting rules | |
| Turbine | 1.2.1 | Apache-2.0 | Flow tests | In the catalog since lot LA pull request 1; first used in `:app` tests by pull request 2 |
| mockk | 1.14.13 | Apache-2.0 | Tests | Prefer fakes. Used where a fake cannot be written (`TEST-12`). In the catalog since lot L4 (step 2) |
| Robolectric | 4.18.1 | MIT | Tests | Only if justified |
| JUnit | 4.13.2 | EPL-1.0 | Tests | Test only, not shipped |
| `androidx.compose.ui:ui-test-junit4` | 1.13.1, from the Compose BOM | Apache-2.0 (POM) | Instrumented tests: the Compose test rule, finders and actions | Test only, not shipped. Validated by the owner with the specification of the step 10 of lot L4 (`DEPS-5`). In the catalog since lot L4 (step 10). Brings `espresso-core` 3.7.0 (Apache-2.0), which is transitive: it is not declared in the catalog and no test uses it directly |
| `androidx.test:runner` | 1.7.0 | Apache-2.0 (POM) | Instrumented tests: `AndroidJUnitRunner` | Test only, not shipped. Validated by the owner with the specification of the step 10 of lot L4 (`DEPS-5`). In the catalog since lot L4 (step 10) |
| `androidx.test.ext:junit` | 1.3.0 | Apache-2.0 (POM) | Instrumented tests: `AndroidJUnit4` | Test only, not shipped. Validated by the owner with the specification of the step 10 of lot L4 (`DEPS-5`). In the catalog since lot L4 (step 10) |
| fdroidserver | 2.4.6 | Not recorded | CI scanner and `fdroid build` | Tool, not shipped |
| apksigcopier | 1.1.1 | GPL-3.0-or-later | `release` workflow, reproducibility job (`REL-6`): copies the release signature onto the F-Droid build | Tool, not shipped; a pip install in a CI virtual environment (its one dependency is `click`); added in lot L0 pull request 4, to be confirmed by the owner |

Native libraries seen in the universal release APK: `libsqliteJni.so` (SQLite driver), `libdatastore_shared_counter.so` (DataStore) and `libandroidx.graphics.path.so` (Compose graphics path), four ABIs each. The F-Droid scanner does not inspect `.so` files.

## Pre-releases deliberately not used
AGP 9.6.0-alpha09, Navigation 3 1.3.0-alpha06, adaptive 1.4.0-alpha03, lifecycle 2.12.0-alpha07, Koin 4.3.0-Beta1, Konsist 1.0.0-beta.1, Detekt 2.0.0-alpha.8, Room 3.1.0-alpha04, material3 1.6.0-alpha02, activity-compose 1.14.0-alpha03, Robolectric 4.19-beta-1.

## Updating a version
Renovate proposes the updates, and an agent verifies each one: [dependency updates](../process/dependency-updates.md) (`UPD-1` to `UPD-10`).

## Adding a library
1. Write a proposal: the need, the candidates, version (stable, resolved from Maven metadata, with the date), licence from the POM, whether it is on Maven Central or Google Maven, what it adds to the APK, and whether a hand-written implementation would be small enough.
2. The project owner validates the proposal.
3. Add the entry to the version catalog and use the alias. Put the URL of the release notes of the version on the line above it (`DEPS-10`).
4. Run the F-Droid scanner in APK mode on a release build (the source scan does not read the catalog).
5. Update the table above.
The Konsist and Detekt configurations are not changed to accommodate a library.

## Open points
- Transitive YAML stack: closed by measurement (2026-12-20, scratch project, indicative). `ktor-serialization-kotlinx-json` brings `kaml` and `snakeyaml-engine-kmp` (both Apache-2.0) into the dependency tree, and R8 leaves 0 class of them in the release dex. The plugin costs about 41 KB of APK. The F-Droid scanner was not run on this build: it runs on the real APK in lot L2 ([ADR 0022](../decisions/0022-vndb-client-in-two-support-modules.md)).
- The F-Droid scanner in APK mode on the libraries that lot L1 added to the catalog (step 4 of "Adding a library"): the source scan does not read the catalog, and the APK has nothing to scan until a module uses them. Not done in the pull request of lot L1 that first uses them (the shell): `fdroidserver` is not installed on the machine used, so the scan is left to the `release-build` job of continuous integration. Still open.
- Licence of fdroidserver.
- Reuse of image ids (decides whether `coil-network-cache-control` is needed).
