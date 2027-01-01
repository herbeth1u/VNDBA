# AGENTS.md

Instructions for AI agents and developers working on VNDBA. Read this file first, then the document that answers your question.
Status: draft for 5.0.0, last reviewed 2026-12-14

## The project
- VNDBA is a native Android client for VNDB.org (kana v2 API), written in Kotlin and Jetpack Compose.
- Version 5.0.0 is a full rewrite from scratch, in progress on the branch `v5`. Nothing of earlier versions is reused.
- Offline-first with one-way sync (VNDB to local), free and open source (GPL-3.0-only), distributed through F-Droid only.
- Application id `org.vndba.app`, minSdk 26, English-only UI.
- The repository is the shared memory: decisions, specifications and rules are in `docs/`. Do not rely on anything else.

## Reading map
| You need to know | Read |
|---|---|
| What the app is, its principles | [docs/product/overview.md](docs/product/overview.md) |
| Which features exist and their status, non-goals | [docs/product/scope.md](docs/product/scope.md) |
| Screens, navigation destinations, product rules per screen | [docs/product/navigation-and-screens.md](docs/product/navigation-and-screens.md) |
| UI ideas, flaws to avoid, adaptive and edge-to-edge rules | [docs/product/ui-principles.md](docs/product/ui-principles.md) |
| What the previous UI looked like (screenshots per screen and per lot) | [docs/product/ui-reference/README.md](docs/product/ui-reference/README.md) |
| Preferences, remote config, defaults, startup rule | [docs/product/preferences.md](docs/product/preferences.md) |
| Which addresses of VNDB open in the app, and in which lot | [docs/product/vndb-links.md](docs/product/vndb-links.md) |
| VNDB and project vocabulary | [docs/product/glossary.md](docs/product/glossary.md) |
| Layers and data flow | [docs/architecture/overview.md](docs/architecture/overview.md) |
| Modules, naming, what goes where | [docs/architecture/modules.md](docs/architecture/modules.md) |
| Allowed dependencies, architecture tests | [docs/architecture/dependency-rules.md](docs/architecture/dependency-rules.md) |
| ViewModels, state, Route and Screen, text fields, Compose stability | [docs/architecture/state-and-viewmodels.md](docs/architecture/state-and-viewmodels.md) |
| Navigation 3, list-detail, adaptive layout | [docs/architecture/navigation-and-adaptive.md](docs/architecture/navigation-and-adaptive.md) |
| Room, sync, caches, images | [docs/architecture/data-layer.md](docs/architecture/data-layer.md) |
| JDK, Gradle, versions, release pipeline | [docs/architecture/build-and-toolchain.md](docs/architecture/build-and-toolchain.md) |
| Checks, test stack, gates | [docs/architecture/quality-gates.md](docs/architecture/quality-gates.md) |
| Which libraries are allowed, how to add one | [docs/architecture/dependencies.md](docs/architecture/dependencies.md) |
| How to update a version (library, Gradle, JDK, `compileSdk`, `targetSdk`) and verify it | [docs/process/dependency-updates.md](docs/process/dependency-updates.md) |
| Token, backups, telemetry, secrets | [docs/architecture/security-and-privacy.md](docs/architecture/security-and-privacy.md) |
| The VNDB API: endpoints, limits, field sets, filters, pitfalls | [docs/api/overview.md](docs/api/overview.md), [client rules](docs/api/client-rules.md), [pitfalls](docs/api/pitfalls.md) |
| Sync, list editing, rankings and statistics, API tests | [sync](docs/api/sync.md), [list editing](docs/api/list-editing.md), [rankings and stats](docs/api/rankings-and-stats.md), [fixtures and tests](docs/api/fixtures-and-tests.md) |
| Why a decision was made | [docs/decisions/README.md](docs/decisions/README.md) |
| The ordered lots, dependencies, gates | [docs/roadmap.md](docs/roadmap.md) |
| Scope, questions and acceptance criteria of one lot | [docs/process/lots.md](docs/process/lots.md) |
| How work is done: workflow, specs, tests, release, F-Droid, machine setup | [workflow](docs/process/workflow.md), [writing specs](docs/process/writing-specs.md), [testing](docs/process/testing.md), [release](docs/process/release.md), [F-Droid](docs/process/fdroid.md), [machine setup](docs/process/machine-setup.md) |
| Project skills and how they are kept in sync | [.claude/skills/README.md](.claude/skills/README.md) |
| The full index of documents | [docs/README.md](docs/README.md) |

The telemetry documents (crash reports, consent, remote configuration) are in [docs/telemetry/README.md](docs/telemetry/README.md).

## Hard rules
Each rule has an ID. The linked document explains it and gives the evidence. Do not break a rule silently: if it blocks you, stop and ask.

| Rule | ID | Document |
|---|---|---|
| Module order `:app -> :feature -> :domain -> :data -> :support -> :core`, strict "may depend on". `:data` never depends on `:domain`. | `ARCH-OVR-1`, `ARCH-DEP-1`, `ARCH-DEP-5` | [dependency rules](docs/architecture/dependency-rules.md) |
| `:core` holds generic code only. Nothing specific to VNDB or VNDBA. | `ARCH-DEP-3` | [dependency rules](docs/architecture/dependency-rules.md) |
| Every `:data` module has a Repository and a DataSource. No SQL across modules. | `ARCH-MOD-4`, `ARCH-DEP-6` | [modules](docs/architecture/modules.md) |
| Room split: entities and DAOs in `:data`, `@Database`, builder, driver and KSP in `:app`. No shared database module. | `ARCH-DEP-7`, `ARCH-DATA-3`, `ARCH-DATA-4` | [data layer](docs/architecture/data-layer.md) |
| A DataStore file has one shape: factory, DataSource, named scope, Repository without a scope or a copy in memory. | `ARCH-DATA-17` | [data layer](docs/architecture/data-layer.md#a-datastore-file) |
| Junction tables are `withoutRowId = true`, with a test. | `ARCH-DATA-6` | [data layer](docs/architecture/data-layer.md) |
| One JDK, 21, from `gradle/gradle-daemon-jvm.properties`. | `BUILD-3` to `BUILD-5` | [build and toolchain](docs/architecture/build-and-toolchain.md) |
| One source of truth, unidirectional data flow. `mutableStateOf` for pure UI state only. | `ARCH-STATE-1`, `ARCH-STATE-2` | [state and ViewModels](docs/architecture/state-and-viewmodels.md) |
| Text field: a `TextFieldState` owned by the ViewModel, in its own `StateFlow` read by the Route. Nothing else holds the state of a field. | `ARCH-STATE-3`, `ARCH-STATE-4` | [state and ViewModels](docs/architecture/state-and-viewmodels.md) |
| ViewModel: one private `MutableStateFlow` per datum, `update { value }`, one `uiState` through `combine` and `stateIn`. Complex formatting goes in an intermediate flow, and a UI state is never completed with `copy`. | `ARCH-STATE-5`, `ARCH-STATE-6`, `ARCH-STATE-21`, `ARCH-STATE-22` | [state and ViewModels](docs/architecture/state-and-viewmodels.md) |
| Route and Screen split. No ViewModel parameter in a composable. `koinViewModel` only in a `*Route`. | `ARCH-STATE-9`, `ARCH-STATE-10` | [state and ViewModels](docs/architecture/state-and-viewmodels.md) |
| No formatting and no data logic (filter, sort, map) in a composable: the ViewModel prepares every variant. Shared formatting is in `:domain:vnformatting`, called by ViewModels only, never by a composable or a preview. | `ARCH-STATE-11`, `ARCH-STATE-13`, `UI-8` | [state and ViewModels](docs/architecture/state-and-viewmodels.md) |
| The UI layer has its own types: no type of `:data` or `:support` in a composable, a `*UiState`, a `*Ui` class or `:domain:designsystem`. The ViewModel converts. | `ARCH-STATE-24` | [state and ViewModels](docs/architecture/state-and-viewmodels.md) |
| A `:data` module returns typed values, never a raw id or code of VNDB. The type keeps an unknown value. | `ARCH-DATA-18` | [data layer](docs/architecture/data-layer.md) |
| The cleanup of a cache never evicts the row that was just written, whatever the clock says, and a test proves it. | `ARCH-DATA-19` | [data layer](docs/architecture/data-layer.md#the-cleanup-of-a-cache) |
| Every text of the app is in a `strings.xml`. No text of the UI in Kotlin. | `UI-14` | [UI principles](docs/product/ui-principles.md) |
| Compose stability: every composable parameter is `stable`; `ImmutableList`, not `List`. `@Immutable` only on an immutable class that is not `stable` because it is in another module, or on a sealed interface whose nested classes are all `stable` without it. | `ARCH-STATE-12` | [state and ViewModels](docs/architecture/state-and-viewmodels.md) |
| Every lazy list considers `key` (a stable one for data) and `contentType` (one per layout when the list mixes several). | `ARCH-STATE-23` | [state and ViewModels](docs/architecture/state-and-viewmodels.md) |
| Flows and coroutines run on the injected IO dispatcher (`AppDispatchers`, never `Dispatchers.IO`), and every scope has the exception handler that reports to `ErrorReporter`. | `ARCH-STATE-18`, `ARCH-STATE-19` | [state and ViewModels](docs/architecture/state-and-viewmodels.md) |
| A source that fails is always visible: `Loading` never outlives a failure. With a content on the screen, the content stays under an error banner; an error screen is only for a screen that had no content. Both have "Retry". In a ViewModel, `readReporting` or `orDefaultReporting` guards every source. | `ARCH-STATE-25` | [state and ViewModels](docs/architecture/state-and-viewmodels.md#failures-of-a-source) |
| Navigation: per-stack back stacks, Material list-detail with `PopLatest` and the base `BackHandler`, 600 dp rule. A link to a page of VNDB that the app has opens it in the app, through `deepLinkKey` only. | `ARCH-NAV-1`, `ARCH-NAV-6`, `ARCH-NAV-8`, `ARCH-NAV-15` | [navigation and adaptive](docs/architecture/navigation-and-adaptive.md) |
| Every screen is edge-to-edge and handles its insets. | `ARCH-NAV-10`, `UI-1` | [navigation and adaptive](docs/architecture/navigation-and-adaptive.md) |
| No direct colour: a literal is an internal primitive of `:domain:designsystem`, a token uses the primitive, and the code uses the token. | `UI-12` | [UI principles](docs/product/ui-principles.md) |
| An element that floats over moving content uses the shared glass (`glassSurface`), never its own blur. No glass on the status bar and the panels. | `UI-13` | [UI principles](docs/product/ui-principles.md) |
| Dependencies and versions only in the version catalog. | `BUILD-6`, `DEPS-3` | [dependencies](docs/architecture/dependencies.md) |
| Stable library versions only. Experimental APIs are allowed. | `DEPS-1` | [dependencies](docs/architecture/dependencies.md) |
| An update of a version is alone in its pull request, compared with the release build of its base, and ready only when every check of its risk level is verified. No guard is weakened for it. | `UPD-4`, `UPD-6` to `UPD-9` | [dependency updates](docs/process/dependency-updates.md) |
| F-Droid constraints: free software only, no Google proprietary library, literal `versionCode` and `versionName`, reproducible release build. | `DEPS-2`, `DEPS-8`, `BUILD-7`, `BUILD-9` | [build and toolchain](docs/architecture/build-and-toolchain.md) |
| Edits to the VNDB list are online only. No local-only data. | `PROD-2`, `PROD-3`, `ARCH-DATA-1` | [overview](docs/product/overview.md) |
| Startup is never blocked by preferences or remote config. Every preference has a default, and `UserPreferences.Default` of `:data:preferences` is the only place that defines it. | `PROD-7`, `PREF-1`, `PREF-6` | [preferences](docs/product/preferences.md) |
| No secret in the repository, a log, a document or a pull request. | `SEC-2`, `SEC-9` | [security and privacy](docs/architecture/security-and-privacy.md) |
| English only: code, comments, documents, commits, pull requests and UI strings. | `PROD-5` | [overview](docs/product/overview.md) |

## Working method
- One lot at a time. Do not start a lot that is not specified. A lot is one or more discussions and one or more pull requests.
- While working, run the tests that concern your change. Before opening a pull request, run all tests and all guards.
- Commit messages follow Conventional Commits in English, for example `feat(vnlist): add advanced filters panel`.
- Open pull requests against `v5`. Never push to `v5` directly. Never merge unless the owner tells you to: the project owner merges, always by rebase.
- Anything not decided or not specified is an open point. Write it as a question; do not fill the gap with a plausible choice.
- Measurements are always taken on a release build (`TEST-8`), and reported with the unit and "emulator, indicative" when taken on an emulator. The owner's physical phone may be attached to the machine: pin every `adb` command to the emulator with `ANDROID_SERIAL` and never change a setting on the phone ([machine setup](docs/process/machine-setup.md)).
- Gates: never run `clean` in the same Gradle invocation as `spotlessCheck` (it breaks ktlint in a way that persists). Run `spotlessCheck detekt checkModuleGraph`, then `clean`, then the rest, as separate invocations ([testing](docs/process/testing.md)). If ktlint fails with `InvocationTargetException` or `NoClassDefFoundError` on a file you did not touch, follow that page; do not debug it.
- Every new decision about architecture is recorded as a decision record.
- Agents edit the project skills in `.claude/skills` themselves, in the pull request that makes the change necessary ([skills](.claude/skills/README.md)). The owner reviews them there.
- When Windows PowerShell refuses to run a script, an agent runs `Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass` in its own session, without asking. No other scope is ever changed ([machine setup](docs/process/machine-setup.md)).
- Build and test commands: see [testing](docs/process/testing.md); if none is documented yet, there are none.

## What NOT to do
- Do not put `org.gradle.java.home` in a committed file. Do not add the Foojay resolver. Do not add any repository other than Google Maven and Maven Central, through `google()` and `mavenCentral()`. In particular, no `gradlePluginPortal()` anywhere, `build-logic` included (`BUILD-4`, ADR 0018), and no origin host or mirror in place of `mavenCentral()`.
- Do not use any JDK other than 21 and do not set a vendor.
- Do not use a text field with `value` and `onValueChange`, `TextFieldValue` or `rememberTextFieldState`: the only state of a text field is a `TextFieldState` of the ViewModel (`ARCH-STATE-3`).
- Do not assume that ViewModels take no parameters: `koinViewModel { parametersOf(key) }` is allowed and is the way to pass a navigation key.
- Do not add a library without a validated proposal (see [dependencies](docs/architecture/dependencies.md)).
- Do not call, in a unit test, the constructor of a class that a Koin module defines: get it from Koin, over fakes of its edges (`TEST-13`, [testing](docs/process/testing.md#koin-tests)). Reuse the shared fakes of `:core:testing` and `:support:vndbtesting` ([Shared test code](docs/process/testing.md#shared-test-code)); do not copy them.
- Do not use `com.posthog:posthog-android`; use the core artifact behind the wrapper.
- Do not put anything specific to VNDB in `:core`, and do not create a catch-all module.
- Do not copy the 3.x UI strictly: keep its ideas and avoid its flaws (see [UI principles](docs/product/ui-principles.md)).
- Do not write to the VNDB API in tests, except the integration tests of the list-editing lot, and never empty the test account.
- Do not rely on nested `CLAUDE.md` files: module rules stay in this file or in `docs/`.
- Do not commit keystores, tokens or `local.properties`.

## Where specifications live
- Product rules: `docs/product`. Technical rules: `docs/architecture`. Rule IDs such as `ARCH-DEP-1` are stable: cite them in reviews, tests and commits, and never renumber them.
- The documents for the API, decision records, process, roadmap and skills are listed in [docs/README.md](docs/README.md). The telemetry documents are listed there too.
- A lot specification states its scope, the modules touched, the questions to answer first, the acceptance criteria and the tests required, with a decision for every test level (`SPEC-15`, [writing specs](docs/process/writing-specs.md)).
