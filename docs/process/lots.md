# Lots

Purpose: give, for each lot of the roadmap, its scope, modules touched, needs, the questions to specify before starting, the acceptance criteria, the tests required, the gates and the known risks.
Status: draft for 5.0.0, last reviewed 2026-12-15

How to read this document:
- The order and numbering are those of the [roadmap](../roadmap.md). The sections below are not full lot specifications: a lot is specified, in its own discussion, from its section here and the documents it names ([writing specs](writing-specs.md)).
- Each lot gets a link to its specification, the folder `docs/specs/<lot-id>/`, in its section when it is specified and the specification is merged.
- "Modules touched" is indicative. It comes from the module map of [modules](../architecture/modules.md) (`ARCH-OVR-5`: the map is indicative, the constraints are the rules).
- "To specify before starting" lists the questions that must be answered in the specification. A question is never answered by a plausible guess (`PROC-6`).
- "Tests required" is a minimum, not the test plan. The specification decides on every test level, Robolectric, instrumented tests and journeys included (`SPEC-15`).
- Status words are those of the [documentation index](../README.md): Decided, Measured, Recommended, Open.
- Known risks are the risks recorded in the documents. None is added here.
- Gates are defined in [quality gates](../architecture/quality-gates.md) and repeated in the roadmap.

## L0 - Skeleton and guards
**Specification.** [docs/specs/L0.md](../specs/L0.md).
**Scope.** Gradle wrapper, `settings`, `build-logic` (conventions for application, library, JVM, Compose, quality and Compose stability), version catalog, one module per root, the single JDK ([build and toolchain](../architecture/build-and-toolchain.md), `BUILD-3` to `BUILD-5`), `.editorconfig`, `.gitattributes`, hardened manifest, R8 configuration, the architecture tests (Konsist, in `src/test` of `:app`), the module graph task, a Koin test, the GitHub Actions workflows, and the fastlane skeleton.
The workflows are `checks`, `release-build` (unsigned build and scanner in APK mode) and `release` (tag, `assembleRelease`, Gradle signing with secrets, GitHub release, reproducibility job on a tag). See [release](release.md).
The analysis spikes are not part of the repository: L0 is written from the documents. The facts and pitfalls that the spikes produced are recorded in [quality gates](../architecture/quality-gates.md) and [build and toolchain](../architecture/build-and-toolchain.md).

**Modules touched.** `build-logic`, `:app`, and one empty module per root.
**Needs.** Documentation steps D1 to D4.

**To specify before starting.**
- Implementation of the module graph task and how it reads the resolved project graph (`ARCH-DEP-8`).
- A clean per-source-set `max-line-length` rule for ktlint (open point of [quality gates](../architecture/quality-gates.md)).
- Detekt 1.23.8 on Kotlin 2.4 and 2.5 syntax, and whether the type-resolution tasks are used.
- Visibility of `internal` entities and DAOs from the code generated in `:app` (the check of `ARCH-DEP-7` forbids them until it is tested).
- Data extraction rules for backup and device transfer, written with the hardened manifest (`SEC-4`).
- Whether instrumented tests on an emulator run in a first non-blocking job (answered on 2026-12-23: no, the job blocks from the start, `QUAL-10`; it is `instrumented-tests`, written by lot L4: median 3.0 min, maximum 6.2 min (5 runs on GitHub, 2026-12-23: 374 s without the Gradle cache, then 178, 173, 159 and 207 s with it)), and whether GitHub Actions are pinned by commit hash.
- The names of the GitHub secrets the `release` workflow refers to ([release](release.md), open points).
- Whether a protected GitHub `environment` is available for the release secrets.

**Acceptance criteria.**
- The tests of the list "Architecture tests to write at lot L0" in [dependency rules](../architecture/dependency-rules.md) exist and pass on the project.
- Every guard fails on a faulty sample (gate G5, `QUAL-7`): the module graph task, the Konsist rules, the Compose stability task, the scanner step, the tag check.
- A check compares the tag `vX.Y.Z` with `versionName`, and a test asserts the formula of `versionCode` (`BUILD-7`, `BUILD-8`).
- `./gradlew` runs with a JDK 21 found by Gradle, and fails without one (`BUILD-3`).
- A local `fdroid build` of the skeleton works and the JDK it uses and what it downloads are recorded (gate G2, with platform 37.2).
- Two builds of the skeleton are identical (gate G3, skeleton part), with `--no-build-cache`.
- Detekt runs on the skeleton with Kotlin 2.5.

**Tests required.** Architecture tests 1 to 14 of [dependency rules](../architecture/dependency-rules.md); a Koin "resolve everything" test and `Module.verify()` (`QUAL-2`); the `versionCode` formula test; negative samples for each guard.
**Gates.** G2, G3 (skeleton), G5.
**Known risks.** Platform 37.2 may not download on the F-Droid build server. Detekt 1.23.8 bundles an older Kotlin compiler. Reproducibility was proven on a small app only. The scanner does not read the version catalog in source mode and does not inspect `.so` files.
**Pull requests.** build-logic and catalog; quality and Konsist; CI; release pipeline.

## L1 - Design system and shell
**Specification.** [docs/specs/L1.md](../specs/L1.md).
**Scope.** Material 3 theme (accent `#2979FF`, dark), edge-to-edge, `NavigationSuiteScaffold` with four destinations (My VN list, Search, Explore, Settings, with empty contents), `AppNavigator`, the list-detail scene ([navigation and adaptive](../architecture/navigation-and-adaptive.md), `ARCH-NAV-6`), the adaptive rules (`ARCH-NAV-8`), the message and snackbar pattern, empty, error, offline and loading states, base components, a restricted icon set, and the fast scroller. A search field that follows `ARCH-STATE-4` (variant V2) and the automated typing regression test.
**Modules touched.** `:app`, `:domain:designsystem`, the empty `:feature` modules of the four destinations.
**Needs.** L0.

**To specify before starting.**
- Dynamic colours and light theme ([UI principles](../product/ui-principles.md)).
- The app icon (also lot L16).
- The shape of the Explore previews (also lot L14).
- Hypothesis to prototype for the fast scroller: the mapping between scroller position and list index with variable item heights, the index bubble according to the sort, TalkBack behaviour, and a measurement on 3,000 items. Built and measured in pull request 5: H1, H3 hold; H4 holds on the JVM (TalkBack itself is lot L16); H2 does not hold on the emulator and is an open point for the owner ([specification of L1](../specs/L1.md#fast-scroller-results)).
- Version and licence of `core-splashscreen` ([dependencies](../architecture/dependencies.md)).
- `ARCH-STATE-15`: whether the `NavigationState` of the navigation spike (`mutableStateOf` plus `rememberSaveable`) respects `ARCH-STATE-2`. Answered in the specification: it is 100 % UI state and respects the rule.
- Real back gesture and predictive back animation, foldable postures, API 26 with the Material scene, and `enableOnBackInvokedCallback="false"` with the back handler (not tested before).
- Pane widths of the list-detail layout at 600 dp (520 dp shared between the rail and two panes): to measure before fixing the card design.
- How a text value drives filtered or searched data (also lot L7). Answered in the specification: the text stays read directly by the Route for the field and may also be an input of the `combine` of `uiState`, for derived data only; the pattern itself is specified in L7.

**Acceptance criteria.**
- The typing regression test passes: fast typing through `adb`, at least 200 trials at rest and 200 under CPU load, on the direct field and on the variant whose text also feeds the `combine` of `uiState` (`ARCH-STATE-4`, [ADR 0006](../decisions/0006-state-management.md)). Text fields are not used in other lots before it passes. If it fails, a new decision record supersedes ADR 0006.
- `@Preview` renders in Android Studio (gate G6).
- Content descriptions exist on the navigation items (`UI-10`).
- Every screen is edge-to-edge and handles its insets (`ARCH-NAV-10`, `UI-1`).
- The fast scroller is measured on 3,000 items, and its result is reported as "emulator, indicative".

**Tests required.** The typing regression test; ViewModel tests of the shell; the adaptive rule at widths below and from 600 dp; previews.
**Gates.** G6.
**Known risks.** Fast scroller on variable heights is a hypothesis. Predictive back and foldables were not verified. The amended `ARCH-STATE-4` reintroduces an asynchronous hop for derived data; the second variant of the typing test is the proof.
**End of L1.** The owner creates the keystore and the GitHub secrets, then the release workflow is rehearsed with `workflow_dispatch`: the APK is an artifact, with no public release ([release](release.md)).

## LA - App state and startup reactions
**Specification.** [docs/specs/LA.md](../specs/LA.md).
**Scope.** The `AppViewModel` of `:app`, which owns the state of the whole app and the reactions that must run at every app start. It delivers:
- the root state (`AppUiState`, a single `uiState` built with `combine` and `stateIn`, `ARCH-STATE-5`, `ARCH-STATE-6`): a loading state while the startup snapshot is read, then the ready state that the shell shows;
- the loading gate: the splash screen (`core-splashscreen`) stays until the first emission of every flow the root state needs, so no screen flashes (`PREF-2`, `PROD-7`); with nothing to wait for yet, the gate is empty;
- the mechanism of reactions: a flow of a `:data` module, combined into `uiState`, its effect calling a use case through `onEachReporting` (an `onEach` that reports a failure): the effect always completes before the value goes downstream, so it holds the gate and must terminate. A reaction runs at every collection, because the flow emits its current value at start, and again at every change; it stops 5 seconds after the UI stops collecting, so every effect is idempotent ([ADR 0020](../decisions/0020-startup-reactions-in-the-app-view-model.md));
- the rules for adding a reaction (`ARCH-STATE-17`: one small flow per reaction, never a UI side effect, failures reported through `ErrorReporter` and never crashing the app, no blocking work on the main thread).

The first reactions come from other lots: the telemetry consent (LT, `PreferencesRepository -> AppViewModel -> UpdateTrackingWithConsentUseCase`, [ADR 0015](../decisions/0015-consent-flow-and-welcome-screen.md)), then the session and the token (L4), the synchronisation triggers (L5) and the preferences (L6). Each of those lots registers its reaction; LA defines none of their behaviour.
**Modules touched.** `:app`, and the new generic module `:core:logging` (`ErrorReporter`), added by the owner on 2026-12-16 ([LA](../specs/LA.md)).
**Needs.** L1.

**To specify before starting.** All four are answered in [LA](../specs/LA.md) ("Questions answered") and [ADR 0020](../decisions/0020-startup-reactions-in-the-app-view-model.md).
- Whether reactions are constructor parameters of `AppViewModel` or a set of `AppReaction` objects collected by Koin (`ARCH-MOD-9`).
- How the root state tells the shell to show a full-screen state outside the four back stacks (the welcome screen of LT), compatibly with `ARCH-NAV-1`.
- Whether `AppViewModel` is shared with `MainActivity` through the activity scope or created in the root composable, and how the splash condition reads it.
- What a failing reaction does besides logging (retry at the next start, a visible message, nothing).

**Acceptance criteria.**
- The splash screen stays until the gate is open, and the app never shows a screen that the first emission would replace.
- Startup is never blocked by a reaction (`PROD-7`): a reaction that never emits leaves the gate closed only for the flows declared in the gate.
- The effect of a reaction completes before its value goes downstream, so it holds the gate and terminates; `onEachReporting` is tested for that.
- A reaction that throws does not crash the app.
**Tests required.** ViewModel tests with fake flows (`kotlinx-coroutines-test`, Turbine only where the order matters): the gate, the order, the failure.
**Gates.** None.
**Known risks.** The class can become a catch-all. Each reaction stays one small function that calls a use case, and the logic stays in the use case.

## L2 - VNDB API client
**Specification.** [docs/specs/L2/](../specs/L2/README.md).
**Scope.** `:core:network` (generic) and the VNDB module or modules chosen under `ARCH-MOD-6`: typed requests, one DTO per field set, filters, the error types `Offline`, `Unauthorized`, `RateLimited`, `Server`, `Malformed` and `Unknown`, the multi-state `released` field, and the title rule (romanized is `title`, original is `alttitle ?: title`, 0 violation on 47 VN). See [API overview](../api/overview.md), [client rules](../api/client-rules.md), [field sets](../api/field-sets.md), [filters and sorting](../api/filters-and-sorting.md), [pitfalls](../api/pitfalls.md).
**Modules touched.** `:core:network` (new), `:core:info`, `:support:vndbmodel` (new), `:support:vndbclient` (new), `:data:session`, `:data:stats`, `:data:vncards` and `:data:vndetails` (new), `:data:vnlist` (the remote part), `:app` (wiring and guards) and `build-logic` (the `contractTest` task and the exposure exception of the module graph rules). See [ADR 0022](../decisions/0022-vndb-client-in-two-support-modules.md).
**Needs.** L0, LA.

**To specify before starting.** Answered in the specification of the lot ([questions Q1 to Q6](../specs/L2/README.md#questions-answered) and the architect decisions below them): the module map, the token bucket and how the screens share it, the backoff and the timeouts, the layer that decompresses gzip, the parameters of the `OkHttpClient` factory, the `User-Agent` string, the `:support` modules, where field-set constants live, which fake HTTP layer each kind of test uses, where fixtures live and how contract tests are selected. Two points are confirmed at implementation, with a fallback each: the gzip check on the wire and whether `POST /ulist` accepts an empty `filters`.

**Acceptance criteria.**
- `:core:network` exposes the factory of `OkHttpClient` of [ADR 0016](../decisions/0016-one-okhttpclient-per-library.md); the Ktor client is built with it and Coil and PostHog will build theirs the same way (`DEPS-7`).
- The Ktor client installs `ContentNegotiation` with `json(NetworkJson)`, `ContentEncoding` (gzip) and `HttpTimeout`, and `Logging` in debug builds only, at `HEADERS` at most with `Authorization` sanitized. A body that cannot be decoded is a `Malformed` error.
- A simulated heavy session stays under 200 requests per 5 minutes.
- Every field set has a decoding test on a public fixture, and every pitfall of [pitfalls](../api/pitfalls.md) has a test (`API-TEST-6`).

**Tests required.** `MockEngine` tests above the wire and `mockwebserver3` tests of the OkHttp stack (`API-TEST-1`); decoding tests on public fixtures only; filter builder tests that compare JSON (`API-TEST-7`); contract tests against the real API with `VNDB_TOKEN`, run by `./gradlew contractTest`, outside CI and read-only (`API-TEST-3`, `API-TEST-4`).
**Gates.** None.
**Known risks.** The token bucket is proved on a virtual clock, not live. A remote capacity above 13 can exceed 200 requests in 300 seconds (no upper bound, lot LT). The rate limits are 200 requests per 5 minutes and 1 second of execution time per minute.

## L3 - Local database
**Specification.** [docs/specs/L3/](../specs/L3/README.md).
**Scope.** The list tables of `:data:vnlist` (entities, DAO, one fixed read query), the models, and the pure functions that sort and filter the list in memory. The cache of the VN details in `:data:vndetails`, as gzip blobs of database records. The `@Database` in `:app`, at schema version 1. `withoutRowId` on junction tables. Reactivity. The golden order of 72 states. The audit of the nullability of every DTO. See [data layer](../architecture/data-layer.md) and [ADR 0024](../decisions/0024-local-sorting-and-filtering-and-the-details-cache.md).
**Modules touched.** `:app`, `:data:vnlist` and `:data:vndetails`. Smaller changes: `:support:vndbmodel`, `:support:vndbclient`, `:data:session`, `:data:stats` and `:data:vncards` (the nullability of their DTOs).
**Needs.** L0, L2.

**To specify before starting.** Answered by the specification ([questions](../specs/L3/README.md#questions-answered)): blobs against tables, the ceiling and the eviction of the details cache, where the text filter and the sort run, the order of the release dates and of the lengths, the combination of the filters, the schema version until 5.0.0, the names and the visibility of the DataSources. What remains open for lot L7 and for later lots is in the [open points](../specs/L3/README.md#open-points) of the specification.

**Acceptance criteria.**
- Each `:data` module that owns entities tests its DAOs on a small database of its own (`ARCH-DATA-5`).
- Every pure junction table is `withoutRowId = true`, with a test on `sqlite_master` (`ARCH-DATA-6`).
- The list read is reactive: a write to each table that the query reads gives a new emission (`ARCH-DATA-8`).
- The 72 states (nine sorts, two directions, four filter combinations) give the golden order.
- No test database and no test of the migration mechanism: the first test of a migration is written on the real database, with the first migration after 5.0.0 (owner, review of the pull request 178).
- No read query uses `SELECT *`, and the three new architecture tests pass (`ARCH-DATA-15`, `ARCH-DATA-16`, `ARCH-MOD-12`).
- Every DTO property matches the official nullability, with a row in `docs/api/dto-nullability.md`.
- The measurements M1 to M5 of the specification are replayed on the emulator by lots L7 and L8; no test asserts on elapsed time (`TEST-11`).

**Tests required.** DAO tests per module on the JVM driver; `WITHOUT ROWID` tests; the reactivity tests; the test of the 72 states; the tests of the cache of the details; the nullability tests.
**Gates.** None.
**Known risks.** A SQL or entity error only surfaces at the compilation of `:app`. An `@Entity` forgotten in the `@Database` fails only in the annotation processing of `:app` (test 4 of the architecture tests). The sort rules and the layout of the cache are read by L5, L7, L8 and L9.

## L4 - Login and session
**Specification.** [docs/specs/L4/](../specs/L4/README.md).
**Scope.** Token entry in Settings, then Login. Validation through `/authinfo`. Permissions. Read-only mode. Keystore storage (`SEC-1`). Logout, which erases the token, the list database and the details cache, and keeps the preferences (`SEC-6`). A `401` during a session.
**Modules touched.** `:feature:login`, `:domain:session`, `:domain:web`, `:data:session`, `:feature:settings`, `:feature:vnlist`, `:domain:designsystem`, `:core:info`, `:app`.
**Needs.** L1, L2, L3.

**To specify before starting.** Specified in [docs/specs/L4](../specs/L4/README.md).

**Acceptance criteria.** To specify in the lot specification from the scope above; at least `SEC-1` to `SEC-3`, `SEC-5` and `SEC-6` are verified, and the token is never logged (`SEC-2`).
**Tests required.** To specify in the lot specification. The test token is read from `VNDB_TOKEN` only and the tests are read-only.
**Gates.** None.
**Known risks.** Not recorded beyond the open points above.

## L5 - Synchronisation
**Specification.** [docs/specs/L5/](../specs/L5/README.md).
**Scope.** The rules `API-SYNC-1` to `API-SYNC-9` ([sync](../api/sync.md)): first synchronisation, incremental synchronisation, full read, triggers, `VnListSyncState`, distinct errors, the stale-data message.
**Modules touched.** `:core:common`, `:support:vndbclient`, `:data:session`, `:data:vnlist`, `:domain:session`, `:domain:vnlist` (new), `:domain:designsystem`, `:domain:web`, `:feature:login`, `:feature:vnlist`, `:app`, `:core:testing` (new, test code), `:core:uitesting` (new, test code), `:support:vndbtesting` (new, test code), and the unit tests of the other modules that [step 6](../specs/L5/steps.md#steps) names.
**Needs.** L4.

**To specify before starting.** Specified in [docs/specs/L5](../specs/L5/README.md).

**Acceptance criteria.** The prototypes are run and their results written; the first synchronisation never blocks startup (`API-SYNC-9`); no local column that VNDB does not hold (`API-SYNC-8`).
**Tests required.** Synchronisation algorithms against a fake API; interruption and resume; full read; offline behaviour.
**Gates.** None.
**Known risks.** The algorithms were not run against live writes. Cost of the first synchronisation: 9 requests, 408 KB ([sync](../api/sync.md#costs)).

## LE - CI emulators
**Specification.** [docs/specs/LE/](../specs/LE/README.md).
**Scope.** The instrumented tests in CI on two emulators, in two blocking jobs: all of them on the latest stable Android version (API 37.2), and those that have `@MinSdkTest` on the `minSdk` (API 26). The guards that fail when no test runs and when the filter names no annotation (`QUAL-10`).
**Modules touched.** `:core:uitesting` (test code), `:app` (tests only), `build-logic`, and the workflow `instrumented-tests`.
**Needs.** L5. It is merged before L6.

**To specify before starting.** Specified in [docs/specs/LE](../specs/LE/README.md).

**Acceptance criteria.** The two checks are green on the pull request with 11 and 5 tests, and the owner has made `instrumented-tests-min-sdk` a required check of `v5`.
**Tests required.** The two guards with their faulty samples; no new instrumented test.
**Gates.** None.
**Known risks.** Android 37.2 crashes on an AVD that old SDK command-line tools created ([references](../specs/LE/references.md#p3-the-command-line-tools-h4-h5)). A run without the Gradle cache depends on Maven Central in both jobs.

## L6 - Settings and Preferences
**Specification.** [docs/specs/L6/](../specs/L6/README.md).
**Scope.** The row "Preferences" of the Settings hub, and the eight preferences: theme, dynamic colours, language of titles, default spoiler level, "Spoil me if finished", sexual content, violent content, "Reset filters at startup". The preferences read at startup (`PROD-7`). Default values everywhere ([preferences](../product/preferences.md)).
**Modules touched.** `:data:preferences` (new), `:feature:preferences` (new), `:feature:settings`, `:domain:designsystem`, `:app`.
**Needs.** L1, LE.

**To specify before starting.** Specified in [docs/specs/L6](../specs/L6/README.md).

**Acceptance criteria.** Every preference has a local default (`PREF-1`). Startup is never blocked (`PROD-7`). The preferences are read asynchronously, behind the splash screen.
**Tests required.** Defaults for every key; startup without a preferences file; ViewModel tests.
**Gates.** None.
**Known risks.** Measured DataStore cold reads: 104 ms (value stored) and 36 ms (no file) on API 36, 22 to 53 ms on API 26 (emulators, indicative).

## LT - Telemetry
**Specification.** [docs/specs/LT/](../specs/LT/README.md).
**Scope.** The Welcome screen and the consent, the switch in Preferences, the crash and error reports through PostHog, the withdrawal of the consent, the remote configuration and the code that reads it, the privacy policy page, the recipe on the real service. The lot replaces LL, T1 to T6 and the acceptance recipe.
**Modules touched.** `:core:logging-posthog`, `:data:telemetry`, `:data:config`, `:domain:telemetry`, `:feature:welcome` (new), and those that the specification lists.
**Needs.** LA, L1, L2, L5, L6.

**To specify before starting.** Specified in [docs/specs/LT](../specs/LT/README.md).

**Acceptance criteria.** Nothing is sent without a consent, and no report is taken or kept after a refusal (`TEL-I1`, `TEL-I2`). Every message is masked (`TEL-I3`). Every remote key has a local default (`PREF-1`). The published page says what the app does.
**Tests required.** The masking on a corpus; the PostHog backend against a local server; the four instrumented tests; the recipe on the test project.
**Gates.** G4.
**Known risks.** A mistake sends data that the user refused. The page is a promise: it changes before the data that is sent, and its address never changes once released.

## L7 - My VN list
**Specification.** [docs/specs/L7/](../specs/L7/README.md).
**Scope.** Cards (cover, title, "year . length", status and label chips, vote badge), the local filter "Filter your VN list...", the floating "Advanced filters" panel (header with the count), 9 sort orders ascending and descending (id, title in two forms, release date, length, popularity as `votecount`, rating, status, vote), filters of status, wishlist, blacklist and vote, custom labels as plain chips, correct plurals, fast scroller, states, pull-to-refresh, one column (`ARCH-NAV-8`, `ARCH-NAV-9`). The filter field must not take focus automatically: it opened the keyboard at launch on API 26.
**UI reference.** Images 01 to 03 of the [UI reference](../product/ui-reference/README.md#by-lot): open them before designing a screen.
**Modules touched.** `:core:media` (new), `:core:ui` (new), `:data:vnlist`, `:domain:designsystem`, `:feature:vnlist`, `:app`, and the imports of `:feature:login` and `:feature:preferences`.
**Needs.** L5.

**To specify before starting.** Specified in [docs/specs/L7](../specs/L7/README.md).

**Acceptance criteria.** Sorting and filtering are 100 % local. No focus on launch. Plurals are correct ("1 visual novel"). Previews and the adaptive rule hold. Pull-to-refresh forces the refresh of the list data (`UI-6`).
**Tests required.** ViewModel tests of filters and sorts; list query reactivity; previews. The typing regression test is not rerun (owner decision, 2026-12-16, see [ADR 0006](../decisions/0006-state-management.md#typing-regression-test-lot-l1)).
**Gates.** None.
**Known risks.** The Filter field takes focus at launch on API 26 (cause not investigated).

## L8 - VN details: core
**Specification.** [docs/specs/L8/](../specs/L8/README.md).
**Scope.** Carousel (cover, then screenshots), full-screen gallery (zoom, pan, back, download through `CreateDocument`, share through `FileProvider`), Summary (titles, information tiles, description, platforms, languages, External links), the TTL cache and pull-to-refresh, offline behaviour, and the "Edit your lists" panel in read mode. The sample detail of the debug build and its button "Open sample detail" are deleted, because the real details replace them: both `DebugShell.kt` files of `:app` (`app/src/debug` and `app/src/release`) and their two calls in `AppShell.kt`.
**UI reference.** Images 04, 05, 10 and 11 of the [UI reference](../product/ui-reference/README.md#by-lot): open them before designing a screen.
**Modules touched.** `:feature:vndetails` (new), `:data:config`, `:data:vnlist`, `:domain:vndetails` (new), `:domain:descriptionparser` (new), `:data:vndetails`, `:support:vndbmodel`, `:domain:designsystem`, `:domain:web`, `:core:common`, `:core:ui`, `:core:media`, `:feature:vnlist`, `:app`.
**Needs.** L7.

**To specify before starting.** Specified in [docs/specs/L8](../specs/L8/README.md).

**Acceptance criteria.** One request for the details of a VN (`API-CLI-8`). Details are cached for 24 hours and revalidated when the page opens ([client rules](../api/client-rules.md)). Pull-to-refresh. Offline shows the cached copy (`API-CLI-11`). No storage permission (`SEC-11`).
**Tests required.** ViewModel tests with a key; cache TTL; previews; offline.
**Gates.** None.
**Known risks.** A details response is 31 to 50 KB. External links: AniDB appears only if VNDB provides it.

## LP - Description parser
**Scope.** The parser of the texts of VNDB, a pure JVM use case: `[b] [i] [u] [s] [url=] [spoiler] [quote] [raw] [code]`, bare ids and bare addresses. The module and its `ParseDescriptionUseCase` exist since lot L8, where they remove the tags and hide the spoilers: this lot extends them (`DescriptionPart`). The formatted description in Summary, with a button to show and to hide each spoiler. The links to visual novels that open in the app, from inside and, from Android 12, from another app. The row of Preferences that lets the user allow these links ([ADR 0039](../decisions/0039-formatted-descriptions-and-vndb-links.md)).
**Modules touched.** `:domain:descriptionparser`, `:domain:designsystem`, `:core:ui`, `:feature:vndetails`, `:feature:preferences`, `:app`.
**Needs.** L8.

**To specify before starting.** Specified in [docs/specs/LP](../specs/LP/README.md).

**Acceptance criteria.** Listed in the [tests of the specification](../specs/LP/tests.md#acceptance-criteria).
**Tests required.** Listed in the [tests of the specification](../specs/LP/tests.md#test-list).
**Gates.** None.
**Known risks.** Listed in the [specification](../specs/LP/README.md#known-risks).

## LL - Privacy policy
Merged into [LT](#lt---telemetry) (owner, 2026-12-26). The heading stays because merged specifications link to it.


## L9 - VN details: tabs
**Specification.** [docs/specs/L9/](../specs/L9/README.md).
**Scope.** Tags (Genres, Popular, Content, Technical, Sexual, with colour by accuracy and spoiler level), Relations (VN only), Characters, Releases, Covers, Staff, and the page of a character and of a release. The links to the tabs and to the two pages open in the app, from inside and from outside ([the addresses](../specs/L9/behaviour.md#the-addresses), `ARCH-NAV-15`).
**UI reference.** Images 06 to 08 of the [UI reference](../product/ui-reference/README.md#by-lot): open them before designing a screen.
**Modules touched.** New: `:data:character`, `:data:release`, `:domain:character`, `:domain:release`, `:feature:character`, `:feature:release`. Changed: `:support:vndbmodel`, `:support:vndbclient`, `:data:vndetails`, `:data:config`, `:data:preferences`, `:data:vnlist`, `:domain:vndetails`, `:domain:session`, `:domain:vnformatting`, `:domain:designsystem`, `:core:ui`, `:feature:vndetails`, `:feature:vnlist`, `:feature:preferences`, `:app`.
**Needs.** L8, LP.

**To specify before starting.** Specified in [docs/specs/L9](../specs/L9/README.md).

**Acceptance criteria.** The Genres rule (tags sorted by rating, kept when in the `genres` list compared without case) and the Popular rule (the 10 best rated of the others) from [navigation and screens](../product/navigation-and-screens.md). Tabs load lazily (`API-CLI-5`).
**Tests required.** Genres and Popular computations; lazy loading of the tabs; previews.
**Gates.** None.
**Known risks.** The `genres` list comes from remote config, with a local default (`PREF-1`).

## L10 - List editing
**Scope.** The "Edit your lists" panel with notes, status, wishlist, vote (integer or decimal) and labels. `PATCH` and `DELETE`, online only. Virtual labels 0 and 7 cannot be edited. See [list editing](../api/list-editing.md). The controls exist since lot L8, inactive, and the rules of "Exact vote" are decided in the [L8 specification](../specs/L8/behaviour.md#the-panel-edit-your-lists).
**UI reference.** Images 05 of the [UI reference](../product/ui-reference/README.md#by-lot): open them before designing a screen.
**Modules touched.** `:feature:vndetails`, `:data:vnlist`.
**Needs.** L9.

**To specify before starting.**
- The bounds of `vote` (an integer from 10 to 100 is likely) and of `notes`.
- Whether the panel offers removal of the VN (`DELETE`).
- Whether the local update uses the request values or a re-read of the entry.
- Whether the app enforces the exclusivity of Playing, Finished, Stalled and Dropped as the website does (the API does not).
- The behaviour listed under "To verify in lot L10" in [list editing](../api/list-editing.md), run on the test account.
- How a vote is removed: "Exact vote" has no cross.
- What the minus and plus buttons do without a vote and at the bounds of the vote.

**Acceptance criteria.** Editing is disabled offline and in read-only mode (`API-EDIT-2`). Each integration test restores the original state, deletes only what it created and never empties the account (`SEC-7`, `API-EDIT-4`).
**Tests required.** Integration tests with `VNDB_TOKEN` on the test account, outside CI; ViewModel tests for disabled states.
**Gates.** None.
**Known risks.** No write call was made during the analysis: none of the `PATCH` and `DELETE` behaviour was run live.

## L11 - Search
**Scope.** `["search","=",q]` sorted by `searchrank`, and filters. The vote and the labels of a result are composed in memory with `:data:vnlist` (`ARCH-DEP-6`). The card of a visual novel without a label, or outside the list, is shown as usual: no chip and no text says so.
**UI reference.** Images 09 of the [UI reference](../product/ui-reference/README.md#by-lot): open them before designing a screen.
**Modules touched.** `:feature:search`, a search `:data` module, `:data:vnlist` (read).
**Needs.** L1, L2.

**To specify before starting.**
- The search filters beyond `search` and their request members ([filters and sorting](../api/filters-and-sorting.md)).
- Does the address of a search on VNDB, `/v?q=<text>&f=<filters>`, open Search ([the addresses of VNDB](../product/vndb-links.md#lot-l11))?

**Acceptance criteria.** To specify. The server sorts only for Search and rankings (`API-FLT-3`).
**Tests required.** ViewModel tests; filter builder JSON tests. The typing regression test is not rerun (owner decision, 2026-12-16, see [ADR 0006](../decisions/0006-state-management.md#typing-regression-test-lot-l1)).
**Gates.** None.
**Known risks.** `sort=searchrank` works only with a top-level `search` filter (`API-PIT-17`).

## L12 - Rankings
**Scope.** The four rankings of [rankings and stats](../api/rankings-and-stats.md): Top, Most voted, Newly added, Newly released (with `released <= today`), paging with `page` and `more`, TTL 72 hours, pull-to-refresh, last page cached offline.
**Modules touched.** `:feature:rankings`, `:data:rankings`.
**Needs.** L1, L2.

**To specify before starting.** The screen (product rules are in [scope](../product/scope.md)).
**Acceptance criteria.** The four queries match `API-RNK-1` to `API-RNK-6`.
**Tests required.** ViewModel tests; decoding tests on fixtures; cache lifetime.
**Gates.** None.
**Known risks.** Without the `released` filter, 25 of 25 results are "TBA".

## L13 - Statistics
**Scope.** The seven counters of `GET /stats` (`vn`, `chars`, `producers`, `releases`, `staff`, `tags`, `traits`), TTL 72 hours, pull-to-refresh.
**Modules touched.** `:feature:statistics`, `:data:stats`.
**Needs.** L1, L2.

**To specify before starting.** The screen.
**Acceptance criteria.** The counters are global and nothing is computed from the user's list (`API-RNK-7`).
**Tests required.** ViewModel tests; cache lifetime.
**Gates.** None.
**Known risks.** None recorded.

## L14 - Explore (hub)
**Scope.** Previews as carousels with "see all" leading to Rankings, Statistics and Recommendations. Navigation uses callbacks wired in `:app`. Sections are added as the lots land. A targeted pull-to-refresh.
**Modules touched.** `:feature:explore`, `:domain:designsystem`, `:app`.
**Needs.** L11, L12, L13 as drawn in the roadmap graph.

**To specify before starting.**
- The exact shape of the hub and its previews.
- Where an Explore preview component lives if several features use it (`:domain:designsystem` by default).

**Acceptance criteria.** To specify.
**Tests required.** ViewModel tests; previews.
**Gates.** None.
**Known risks.** None recorded.

## L15 - Recommendations (candidate for a cut)
**Scope.** Two ideas: votes combined with tags, and "also liked", the visual novels that the users who liked this one also liked (owner, 2026-12-31). Method: hypotheses, prototype, measurement, then an opinion, before any specification.
**Modules touched.** `:feature:recommendations`, a data module if kept.
**Needs.** L14.

**To specify before starting.**
- Whether the lot is cut: decided after the prototype. Data seen for votes combined with tags: 6 requests, about 1.5 MB for 527 VN.
- "Also liked": the kana API gives no vote of the other users. The [votes dump of VNDB](https://vndb.org/d14) does, every day: 2,089,125 public votes of 98,325 users on 39,058 visual novels, 14.4 MB compressed and 54 MB unpacked (measured, 2026-12-31). To analyse: where the result is computed (on the device, or before, in a small file published for the app), its size, its age, its quality on a visual novel with few votes, and the licence of the data (ODbL).
- "Also liked" needs two non-goals of the [scope](../product/scope.md#non-goals-of-500) to be reopened, "Database dumps" and "Collaborative recommender": a decision of the owner, shared with [L21](#l21---analysis-of-the-missing-features).
**Acceptance criteria.** To specify after the prototype.
**Tests required.** To specify after the prototype.
**Gates.** None.
**Known risks.** The algorithm is not defined.

## L17 - Quotes
**Scope.** The quotes of a visual novel (`/v<id>/quotes`) and the quotes of all of them (`/v/quotes`), read with `POST /quote`. Both addresses open in the app (`ARCH-NAV-15`).
**Modules touched.** To specify.
**Needs.** L9.

**To specify before starting.**
- Where the quotes of a visual novel are shown: a tab, a section of a tab, or a screen of their own.
- Whether the app shows the quotes of all the visual novels, and from where the user reaches them.
- The fields, the sort, the paging and the cache lifetime.
- What the spoiler level of the preferences does on a quote.

**Acceptance criteria.** To specify.
**Tests required.** ViewModel tests; decoding tests on fixtures; cache lifetime; the tests of the addresses (`ARCH-NAV-15`); previews.
**Gates.** None.
**Known risks.** None recorded.

## L18 - Producer and staff pages
**Scope.** The page of a producer, with its visual novels, its releases and its relations, read with `POST /producer`, and the page of a staff member, with the visual novels they worked on by role and the characters they voiced, read with `POST /staff` and `POST /vn` (owner, 2027-01-01). `/p<id>`, `/p<id>/vn`, `/p<id>/rel`, `/p<id>/rg` and `/s<id>` open in the app (`ARCH-NAV-15`). The names that lot L9 shows as plain text become links to these pages: the staff and the voice actors of the tab Staff, "Voiced by" on the page of a character, and the developers and publishers on the page of a release.
**Modules touched.** To specify.
**Needs.** L9.

**To specify before starting.**
- The two screens, their fields, the layout that they share, and whether the visual novels, the releases and the relations are tabs.
- From where else the user reaches the pages: the developers of Summary, a link of a description.
- In the tab Staff, a tap on the card of a voice actor opens the page of the character since lot L9: how the same card also gives access to the page of the voice actor.
- Whether the API gives the relations between producers.
- The sort, the paging and the cache lifetime.

**Acceptance criteria.** To specify.
**Tests required.** ViewModel tests; decoding tests on fixtures; cache lifetime; the tests of the addresses (`ARCH-NAV-15`); previews.
**Gates.** None.
**Known risks.** None recorded.

## L19 - Tag and trait pages
**Scope.** The page of a tag with its visual novels (`/g<id>`, `POST /tag`) and the page of a trait with its characters (`/i<id>`, `POST /trait`), which share one layout. The link to the list of the user, `/u<id>/ulist`, with `/u<id>/votes`, `/u<id>/list` and `/u<id>/wish`, opens My VN list when it is the user of the app. These addresses open in the app (`ARCH-NAV-15`).
**Modules touched.** To specify.
**Needs.** L9.

**To specify before starting.**
- The shared layout and the fields of each page.
- From where the user reaches the pages: the tab Tags, the traits of a character, a link of a description.
- What the spoiler level does on the visual novels of a tag and on the characters of a trait.
- What happens for the list of another user, and when nobody is logged in. An intent filter cannot know the user of the app.
- Whether `/u<id>/votes` and `/u<id>/wish` also set the filters of My VN list.
- The sort, the paging and the cache lifetime.

**Acceptance criteria.** To specify. No table of tags or traits is stored ([scope](../product/scope.md#non-goals-of-500)).
**Tests required.** ViewModel tests; decoding tests on fixtures; cache lifetime; the tests of the addresses (`ARCH-NAV-15`); previews.
**Gates.** None.
**Known risks.** None recorded.

## L21 - Analysis of the missing features
**Scope.** A deep analysis of what 5.0.0 does not do and could do, before L20 and L16. It delivers a document and decisions, no code. Its sources are:
- the kana API: every endpoint, field and filter that the app does not use;
- the source code of VNDB: what the website does and the app does not;
- other API sources, if any is useful;
- features computed on the device, such as recommendations.

Each finding gets a verdict of the owner: a lot of 5.0.0, later, or rejected with its reason.
**Modules touched.** None: documents only.
**Needs.** LP. It is finished before L20 starts.

**To specify before starting.**
- The scope above is a first version: does the owner confirm it?
- Which criteria decide between 5.0.0, later and rejected (value, cost, number of requests, size of the data)?
- What may a "local-only" feature store? `PROD-2` forbids data that the VNDB account does not hold. A result computed from the list respects it; a private note or a private collection does not, and would need a decision of the owner.
- Which non-goals of the [scope](../product/scope.md#non-goals-of-500) may be reopened (database dumps, collaborative recommender, background synchronisation)?
- Is a second API source acceptable, given its licence, its terms, what it learns about the user, the privacy policy and the anti-features of [F-Droid](fdroid.md)?
- How does it share the work on recommendations with L15, which prototypes votes combined with tags?

**Acceptance criteria.** Every endpoint of the kana API is listed as used, planned in a lot, or with a verdict. Every finding names its source and its verdict. The features kept for 5.0.0 have their lot in the [roadmap](../roadmap.md), and the others are recorded in the [scope](../product/scope.md).
**Tests required.** None: no code. A request to the API made for the analysis is read-only.
**Gates.** None.
**Known risks.** Each feature kept for 5.0.0 delays the delivery.

## L20 - UI and UX optimisations
**Scope.** A first version, which the specification analyses and the owner confirms:
- shared transitions when the page of a visual novel opens;
- space gained on a narrow screen or with a large font scale. Ideas to study: hide the labels of the bottom bar, and shorten the titles of the panels ("Edit your lists" becomes "Edit", "Advanced filters" becomes "Filters");
- a deep analysis of the UI and of the workflows of the whole app, to find what can be better.

**Modules touched.** To specify. At least `:app` (`AppShell`), `:core:ui` (`FloatingPanel`), `:feature:vnlist` and `:feature:vndetails`.
**Needs.** L10, L11, L12, L13, L14, L17, L18, L19, L21.

**To specify before starting.**
- Shared transitions: which elements are shared (the cover, the title), and from which screens (My VN list, Search, Explore, the relations)? What happens from 600 dp, where the list stays beside the page, on the page of a link from outside, which has no card (`ARCH-NAV-15`), and when the system animations are off?
- Do the shared transitions work with `ListDetailSceneStrategy` and with the predictive back, which is not verified yet ([navigation and adaptive](../architecture/navigation-and-adaptive.md#open-points))? To prototype, and to measure on a release build (`TEST-8`).
- Bottom bar: are the labels hidden always, or only below a width or above a font scale, and does the selected destination keep its own? The bar is 136 dp high at a font scale of 2 on 320 x 640 dp, and 80 dp at a font scale of 1 ([L6](../specs/L6/references.md)). The content descriptions stay (`UI-10`).
- Titles of the panels: short everywhere, or only when the space is missing? The summary goes under the title below 380 dp multiplied by the font scale, so also on a phone of 360 dp at a font scale of 1. Can a shorter title lower this threshold?
- Do the short titles stay true? The panel of the list also sorts, and "Edit" is also the title when the panel is read-only (offline, or without the permission to write).
- Analysis: which screens, sizes, font scales and workflows does it cover, and how is a finding ranked? Which findings are done in this lot, and which go later?
- Where is the limit with the accessibility of L16, which also owns the font scale (`UI-10`)?

**Acceptance criteria.** To specify. Every finding of the analysis has a verdict of the owner. The two adaptive cases stay (`UI-2`).
**Tests required.** To specify, with a decision for every test level (`SPEC-15`). Previews on a narrow screen and at a font scale of 2.
**Gates.** None.
**Known risks.** The behaviour of shared transitions with the list-detail scene is not known.

## L16 - Delivery of 5.0.0
**Scope.** Accessibility, performance, the F-Droid listing (texts, screenshots, a 512 by 512 icon), the final version, the release by CI, reproducibility on the real app, the `fdroiddata` submission, the category, the creation of `main`, and the tag. See [release](release.md) and [fdroid](fdroid.md).
**Modules touched.** `:app`, fastlane metadata, and any module that accessibility touches.
**Needs.** L10, L11, L12, L13, L14, L17, L18, L19, L20, L21, LT.

**To specify before starting.**
- Accessibility (TalkBack, content descriptions, font scale, contrast), `UI-10`.
- How does a hardware keyboard reach a detail that opens beside the list, and move between the list and the panel of the filters? The list-detail scaffold does not move the focus (`ARCH-NAV-14`), so it stays in the list when a detail opens. The answer must not open the on-screen keyboard by itself, after a rotation included.
- The app icon and the screenshots. The 512 by 512 store image, the reference images of the icon and its licence (open) are in [docs/branding/app-icon](../branding/app-icon/README.md).
- Reviewer decisions on anti-features (see [fdroid](fdroid.md)), the opt-in telemetry included, and whether the listing links to the privacy policy.
- What the app does below `min_supported_app_version`, which LT stores.
- The check of the telemetry on the published release: one crash received in the production project, its trace read with the `mapping.txt` of the release, and the same `mapping.txt` in the F-Droid build (gate G3).
- What PostHog does at the limit of its free quota.

**Acceptance criteria.** The build of the real app is reproducible (gate G3, real app), and the scanner finds nothing on the real APK. The `fdroiddata` recipe builds on the F-Droid server, or each difference is an open point accepted by the owner.
**Tests required.** All tests and guards; the reproducibility job; the scanner in APK mode.
**Gates.** G3 (real app).
**Known risks.** The JDK and platform of the F-Droid build server are unknown. Reviewers may require `NonFreeNet` or `TetheredNet`.

## T1 to T6 and the acceptance recipe - Telemetry lots
Merged into [LT](#lt---telemetry) (owner, 2026-12-26). The first design is in the [telemetry documents](../telemetry/README.md).
