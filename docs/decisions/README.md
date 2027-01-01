# Architecture decision records

Purpose: explain what an architecture decision record (ADR) is, how to write one, and list the records of the repository.
Status: draft for 5.0.0, last reviewed 2026-12-14

## What an ADR is
An ADR records one decision that shapes the architecture, the build, the distribution or the way the code is tested: the context, the choice, the alternatives that were considered, the consequences and the evidence. It answers "why is it like this?" months later. `ARCH-OVR-4` requires an ADR for every architecture decision and for every change of one.

An ADR is not a specification of a feature. The rules that code, tests and reviews check live in the documents of `docs/architecture` and `docs/api`, with stable IDs. An ADR explains why those rules exist and cites them.

## Status values
The status of an ADR is its own vocabulary, not the status words of the other documents.

| Status | Meaning |
|---|---|
| Proposed | Written, not yet accepted by the project owner |
| Accepted | Decided by the project owner. Parts that are not decided or not measured are listed under "Open points" inside the ADR, never written as decisions |
| Superseded by NNNN | Replaced by a later ADR. The old text stays, with the status changed and a link |
| Deprecated | No longer applies and has no replacement |

Inside an ADR, the evidence uses the project vocabulary: `Decided`, `Measured` (with the unit, and "emulator, indicative" when taken on an emulator, because no physical phone was available), `Recommended`, `Open`.

## How to add an ADR
1. Copy [0000-template.md](0000-template.md) to `NNNN-short-title.md`, with the next free number. Numbers are never reused and never renumbered.
2. Fill in every section. State the alternatives that were really considered, and the evidence in plain words: what was measured, with which figure and which unit. Write what was not verified.
3. Put anything that is not decided under "Open points", as a question. Do not fill a gap with a plausible choice.
4. Cite the rule IDs that the decision created or changed (for example `ARCH-DEP-1`).
5. Add the record to the index below, and add or update the rules in the documents that state them.
6. To change a decision, write a new ADR that supersedes the old one. Do not rewrite an accepted ADR, except for its status and for corrections of fact.
7. Write in English, with no secret and no personal data. Do not link to anything outside this repository.

The date of an ADR is the day it was recorded in the repository.

## Index
| Number | Title | Status | Date |
|---|---|---|---|
| [0001](0001-module-roots-and-dependency-order.md) | Module roots and dependency order | Accepted | 2026-12-14 |
| [0002](0002-core-generic-support-root-session-and-stats.md) | `:core` is generic only; the `:support` root; `:data:session` and `:data:stats` | Accepted. Amended by 0022 (`ARCH-DEP-10`) | 2026-12-14 |
| [0003](0003-room-split-across-data-modules.md) | Room split: entities and DAOs in `:data`, `@Database` in `:app`, no `:core:database` | Accepted | 2026-12-14 |
| [0004](0004-room-3-with-the-bundled-sqlite-driver.md) | Room 3 with the bundled SQLite driver instead of the framework SQLite | Accepted. Amended by 0024 | 2026-12-14 |
| [0005](0005-one-jdk-21-one-source-of-truth.md) | One JDK (21), one source of truth, no Foojay | Accepted | 2026-12-14 |
| [0006](0006-state-management.md) | State management: single source of truth, unidirectional flow, text field variant V2 | Accepted. Amended by 0026 (`ARCH-STATE-3`, `ARCH-STATE-4`) and by 0031 (`ARCH-STATE-8`) | 2026-12-14 |
| [0007](0007-viewmodel-creation-with-koin-and-parametersof.md) | ViewModel creation with `koinViewModel` and `parametersOf` | Accepted | 2026-12-14 |
| [0008](0008-one-http-stack.md) | One HTTP stack: Ktor with the OkHttp engine, one shared OkHttp | Superseded by 0016 | 2026-12-14 |
| [0009](0009-build-signature-and-release-by-github-actions.md) | Build, signature and release by GitHub Actions | Accepted | 2026-12-14 |
| [0010](0010-fdroid-distribution.md) | F-Droid distribution | Accepted | 2026-12-14 |
| [0011](0011-offline-first-one-way-sync.md) | Offline-first one-way sync, no local-only data, hard delete, online-only edits, no priority notion | Accepted. Amended by 0027 | 2026-12-14 |
| [0012](0012-navigation-3-and-list-detail.md) | Navigation 3, four destinations, Material list-detail, 600 dp rule | Accepted | 2026-12-14 |
| [0013](0013-quality-gates.md) | Quality gates: Konsist, Detekt, Spotless and ktlint, strict Compose stability, Koin verification | Accepted | 2026-12-14 |
| [0014](0014-telemetry.md) | Telemetry: PostHog Cloud EU through the core artifact behind a wrapper, opt-in only | Accepted. Amended by 0032 | 2026-12-14 |
| [0015](0015-consent-flow-and-welcome-screen.md) | Consent flow: a repository, a use case and a welcome screen | Accepted. Amended by 0032 | 2026-12-14 |
| [0016](0016-one-okhttpclient-per-library.md) | One HTTP stack on OkHttp, one OkHttpClient per library built by a factory of `:core:network` | Accepted. Amended by 0022 | 2026-12-14 |
| [0017](0017-gradle-plugin-portal-allowed-for-build-logic.md) | The Gradle Plugin Portal is allowed for plugin resolution, restricted to `org.gradle` | Superseded by 0018 | 2026-12-15 |
| [0018](0018-build-logic-without-kotlin-dsl-and-the-plugin-portal.md) | `build-logic` does not apply `kotlin-dsl`, so no build resolves anything from the Gradle Plugin Portal | Accepted | 2026-12-15 |
| [0019](0019-one-shot-message-text-and-the-message-helper.md) | A one-shot message carries a `UiText`, and one helper shows it | Accepted | 2026-12-15 |
| [0020](0020-startup-reactions-in-the-app-view-model.md) | Startup reactions are repository flows combined into the `uiState` of `AppViewModel` | Accepted. Amended by 0032. Amended by 0042 | 2026-12-16 |
| [0021](0021-flows-run-on-io-and-uncaught-exceptions-are-reported.md) | Flows and coroutines run on the IO dispatcher by default, and an uncaught exception is reported | Accepted. Amended by 0042 | 2026-12-16 |
| [0022](0022-vndb-client-in-two-support-modules.md) | The VNDB client is split into a generic `:core:network`, two `:support` modules and one `:data` module per consumer | Accepted. Amended by 0032 | 2026-12-20 |
| [0023](0023-expected-failures-are-never-reported-unexpected-ones-once.md) | Expected failures are never reported, and an unexpected failure is reported once, through the `ExpectedFailure` marker | Accepted. Amended 2026-12-25 (the callers do not test the marker) | 2026-12-20 |
| [0024](0024-local-sorting-and-filtering-and-the-details-cache.md) | The list is sorted and filtered in memory, and the details are cached as gzip blobs of database records | Accepted. Amends 0004. Amended by 0033. Amended by 0036 | 2026-12-21 |
| [0025](0025-session-token-storage-and-logout.md) | The session is one DataStore file encrypted by Tink, the token is read through `withToken`, and logout erases the list, the details cache and the token | Accepted. Amended by 0027 | 2026-12-22 |
| [0026](0026-text-field-state-in-the-view-model.md) | The state of a text field is a `TextFieldState`, owned by the ViewModel in its own `StateFlow` | Accepted. Amends 0006 | 2026-12-22 |
| [0027](0027-list-synchronisation-by-a-full-read.md) | The list is synchronised by an incremental read and a full read by id, which replaces the deletion sweep | Accepted. Amends 0011 and 0025. Amended by 0032. Amended by 0033 | 2026-12-23 |
| [0028](0028-shared-test-modules.md) | Shared test code lives in two test modules, and a unit test gets the class under test from Koin | Accepted | 2026-12-23 |
| [0029](0029-display-values-in-intermediate-flows.md) | Display values are prepared in intermediate flows, and a UI state is built once | Accepted. Completes 0006. Amended 2026-12-29 (data logic). Completed by 0038 | 2026-12-24 |
| [0030](0030-shared-instrumented-test-helpers.md) | The generic helpers of the instrumented tests live in `:core:uitesting` | Accepted. Completes 0028 | 2026-12-24 |
| [0031](0031-preferences-image-levels-and-theme-at-startup.md) | Two image levels, the preferences read behind the splash, and the theme given to the system | Accepted. Amends 0006. Amended by 0032 | 2026-12-25 |
| [0032](0032-telemetry-in-one-lot.md) | Telemetry in one lot: one volume limit, one test build, and a VNDB client that connects at its first use | Accepted. Amends 0014, 0015, 0020, 0022, 0027 and 0031 | 2026-12-26 |
| [0033](0033-my-vn-list-selection-panel-and-covers.md) | The selection of My VN list lives in its own file, and the list is drawn behind its field | Accepted. Amends 0024 and 0027. Amended 2026-12-29 (the colours of the header of the panel). Amended by 0035. Amended by 0036. Amended by 0037 | 2026-12-28 |
| [0034](0034-colour-primitives-and-tokens.md) | Every colour goes from a primitive to a token, and the code uses tokens only | Accepted. Amended 2026-12-30 (the extended colours are public) | 2026-12-29 |
| [0035](0035-generic-compose-code-in-core-ui.md) | The generic Compose code lives in `:core:ui` | Accepted. Amends 0033 | 2026-12-29 |
| [0036](0036-details-page-gallery-and-shared-components.md) | The details page folds under its tabs, and its parts are shared | Accepted. Amends 0024 and 0033. Amended by 0039. Amended by 0041 | 2026-12-29 |
| [0037](0037-shared-glass-for-floating-elements.md) | Floating elements over content share one glass, drawn by a shader from API 33 | Accepted. Amends 0033. Amended 2026-12-30 (the shader) | 2026-12-29 |
| [0038](0038-typed-vndb-values-and-one-formatting-module.md) | The values of VNDB are typed in the data layer, and one module turns them into texts | Accepted. Completes 0029 | 2026-12-30 |
| [0039](0039-formatted-descriptions-and-vndb-links.md) | A description is formatted as on VNDB, and a link to a page of VNDB opens in the app | Accepted. Amends 0036. Amended by 0041 | 2026-12-31 |
| [0040](0040-automated-dependency-updates.md) | Renovate proposes the updates, and an agent verifies each one before the merge | Accepted | 2026-12-31 |
| [0041](0041-tabs-entity-pages-and-the-sheet-of-a-pane.md) | The tabs load by part, a character and a release have their page, and a pane has its sheet | Accepted. Amends 0036 and 0039 | 2027-01-01 |
| [0042](0042-a-failed-source-is-a-visible-state.md) | A source that fails is a visible state, and a content stays on the screen | Accepted. Amends 0020 and 0021 | 2027-01-01 |
