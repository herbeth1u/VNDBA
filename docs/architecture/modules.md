# Modules

Purpose: define the roots, the naming rules, the indicative module map and what each root may contain.
Status: draft for 5.0.0, last reviewed 2026-12-14

## Rules
| ID | Rule | Status |
|---|---|---|
| ARCH-MOD-1 | Modules live only under the roots `:app`, `:feature`, `:domain`, `:data`, `:support`, `:core`. There is no `:ui` root: the design system is a `:domain` module. | Decided |
| ARCH-MOD-2 | Code names derive from `vnlist`, not `myvnlist`: module `:feature:vnlist`, classes `VnListRoute`, `VnListScreen`, `VnListViewModel`, `VnListUiState`. The screen label shown to the user stays "My VN list". | Decided |
| ARCH-MOD-3 | `:core` holds generic code only. See [dependency rules](dependency-rules.md), `ARCH-DEP-3`. | Decided |
| ARCH-MOD-4 | Every `:data` module contains a Repository and a DataSource. | Decided |
| ARCH-MOD-5 | `/authinfo` (profile, login, permissions) lives in `:data:session`. `/stats` lives in `:data:stats`. There is no catch-all `:data:vndb` module. | Decided |
| ARCH-MOD-6 | A `:support` module is created only when two or more `:data` modules need the same VNDB-specific logic. Until then, a simple `:data -> :data` dependency is used. One concern per `:support` module (no catch-all), never a Repository, never Room. A `:support` module depends only on `:core` and other `:support` modules, and only `:data` modules and other `:support` modules may depend on it (`:app`, `:feature` and `:domain` never declare a dependency on one; see `ARCH-DEP-10`). The one exception: a `:data` module exposes `:support:vndbmodel` with `api`, so the modules above it see that vocabulary module transitively and only it ([ADR 0022](../decisions/0022-vndb-client-in-two-support-modules.md)). | Decided |
| ARCH-MOD-7 | The design system (theme, icons, cards, components of VNDBA, empty / error / loading states, Explore previews) is `:domain:designsystem`. It holds UI types and composables only, and knows no id and no code of VNDB. The component that draws a formatted text is there too. A Compose component that another app could use is in `:core:ui` ([ADR 0035](../decisions/0035-generic-compose-code-in-core-ui.md)), with the functions that open the system page about the links of an app ([ADR 0039](../decisions/0039-formatted-descriptions-and-vndb-links.md)). The functions that turn a value of VNDB into a text or a UI type, with their strings, are in `:domain:vnformatting`, without a composable ([ADR 0038](../decisions/0038-typed-vndb-values-and-one-formatting-module.md)). The BBCode description parser is `:domain:descriptionparser`, pure JVM. | Decided |
| ARCH-MOD-8 | Features never depend on each other. A feature exposes its navigation entries and receives navigation callbacks. `:app` wires them. | Decided |
| ARCH-MOD-9 | Koin: one Koin module per Gradle module, built with `module { includes(...) }` for what it needs, ViewModels with `viewModelOf(::X)`. `:app` includes only the top-level modules. No Koin annotations, no `koin-compose-navigation3`. | Decided |
| ARCH-MOD-10 | Pure JVM modules are preferred. A module is an Android library only when it needs Android APIs. | Decided |
| ARCH-MOD-11 | Architecture tests live in `src/test` of `:app`, not in a module of their own and never in `:core`. | Recommended |
| ARCH-MOD-12 | A DataSource is `internal` and is named `<Module><Source>DataSource`, where `<Source>` is `Remote`, `Database` or `DataStore`: `VnListRemoteDataSource`, `VnListDatabaseDataSource`. Its Koin control resolves it with `get()`, because `Module.verify()` ignores a class whose constructor is `internal`. | Decided |

`ARCH-MOD-11` is Recommended: a separate test module was authorised by the project owner, but it would fall outside the roots, so it is not created. To confirm.

## Module map v0 (indicative)
Names are indicative. The constraints of `ARCH-OVR-5` apply.

```
:app                         Activity, root Koin module, @Database + builder + driver, NavigationSuiteScaffold,
                             wiring of navigation entries, architecture tests (src/test)
:feature:vnlist  :feature:vndetails  :feature:character  :feature:release
:feature:search  :feature:explore
:feature:rankings  :feature:statistics  :feature:recommendations
:feature:settings  :feature:preferences  :feature:login  :feature:welcome
:domain:designsystem         theme, icons, cards, components of VNDBA, FormattedText, GlassStyle, the image gallery, the options and the parts of a page, empty/error/loading states, Explore previews
:domain:descriptionparser    use case parsing the VNDB BBCode (pure JVM)
:domain:telemetry            UpdateTrackingWithConsentUseCase (dispatches the consent to the telemetry SDKs), AppTelemetrySettings
:domain:session              LogInUseCase and LogOutUseCase (pure JVM)
:domain:web                  openCustomTab (Android, without Compose)
:domain:vnlist               SyncVnListUseCase (pure JVM)
:domain:vndetails            RefreshVnDetailsUseCase, by part of the page (pure JVM)
:domain:character            the page of a character: its model, ObserveCharacterPageUseCase, RefreshCharacterPageUseCase (pure JVM)
:domain:release              the page of a release: its model, ObserveReleasePageUseCase, RefreshReleasePageUseCase (pure JVM)
:domain:vnformatting         labels, lengths, votes, release dates, platforms and languages of VNDB as UI types, the shared card of a VN, the texts of a page that two features show, for ViewModels only
:domain:...                  use cases, created when a feature has logic (otherwise :feature -> :data directly)
:data:session  :data:stats   /authinfo and /stats each have their own module
:data:vncards                Search and the four rankings (one card set, one DTO)
:data:vnlist  :data:vndetails  :data:character  :data:release
:data:preferences  :data:config  :data:telemetry ...
                             each = Repository + DataSource (+ the Room entities and DAOs it owns)
:support:vndbmodel           VNDB vocabulary: VnId, Released, DisplayTitles, ReleasedFilterValue, Page, image and title DTOs and models, LabelId, LengthBand, Platform, Language, Spoiler, ExtLink
:support:vndbclient          VNDB protocol: VndbApi, settings, queries, typed filters, pagination, authentication, reporting, Koin module
:support:vndbtesting         FakeVndbServer, liveVndbModule, requireToken (test code only)
:support:...                 other modules on demand, see ARCH-MOD-6
:core:network                generic HTTP client (Ktor/OkHttp), factory of OkHttpClient, token bucket, retry policy, generic HTTP errors, JSON
:core:media                  image loading (Coil), with its own OkHttpClient, DownloadImageUseCase and ShareImageUseCase
:core:common                 combineMore, AppDispatchers (injected dispatchers), gzip of a text, hash of the layout of a serializable class, current second of a Clock, text of an Instant, JSON of an untyped value, generic utilities
:core:info                   AppInfo (isDebug, versions, device, private directories), implemented in :app
:core:logging                ErrorReporter, ExpectedFailure and Analytics contracts, onEachReporting, the coroutine exception handler, message masking (generic, no PostHog)
:core:logging-posthog        PostHog adapter with its own OkHttpClient (the only module that depends on PostHog)
:core:ui                     generic Compose code: FloatingPanel, PaneSheet, LevelSlider, FastScroller, LoadingBar, CardShell, withoutAutoFocus, CollapsingHeaderState, ZoomState, GlassBackdrop, glass, system page about the links of an app (Android)
:core:testing                fakes and helpers of the unit tests, generic (test code only)
:core:uitesting              helpers of the instrumented Compose tests and the annotation MinSdkTest, generic (Android, test code only)
```

Note on statistics: the data module for `/stats` is `:data:stats` (decision `ARCH-MOD-5`); the feature module is `:feature:statistics`.

Note on the VNDB client (lot L2, [ADR 0022](../decisions/0022-vndb-client-in-two-support-modules.md)): `:data:session` also holds the remote `/authinfo` call, and `:data:vnlist` gains the remote part of `/ulist` and `/ulist_labels`. Each data module keeps its field sets and DTOs `internal` in its `remote` package, its models in `model`, and returns models only. `:data:vncards` replaces the indicative `:data:rankings`. `:data:vnlist` depends on `:data:preferences`, `:core:info` and `:core:logging` since lot L7, for its file of the sort and the filters.

## What each root contains
| Root | Contains | Does not contain |
|---|---|---|
| `:app` | Activity, Koin root, `@Database`, Room builder, SQLite driver, navigation wiring, architecture tests | Business logic, screens |
| `:feature:x` | `XRoute`, `XScreen`, `XViewModel`, `XUiState`, entries extension, the feature's Koin module, previews | A Repository, Room, Android-wide shared components |
| `:domain:x` | Design system, shared formatting, use cases, parsers | Room, network calls |
| `:data:x` | `XRepository`, `XDataSource`, the DTOs and field sets of its queries, its Room entities and DAOs, its DataStore | The `@Database` class, anything of another `:data` module's tables, a UI type |
| `:support:x` | One VNDB-specific concern shared by several `:data` (for example the protocol, the shared identifiers) | A Repository, Room, UI |
| `:core:x` | Generic network client, utilities, logging, generic Compose components, use cases that another app could use | Any type or package named after VNDB, VNDBA or VN |

## What every `:data` module must have
- A DataSource that talks to one source (network, database or DataStore) and a Repository that exposes it.
- If it persists data in Room: its own entities and DAOs, tested on a small test database of its own (see [data layer](data-layer.md)). It does not know in which database they are assembled.
- If it persists data in a DataStore file: the factory, the DataSource and the Koin definitions of [A DataStore file](data-layer.md#a-datastore-file), without a deviation (`ARCH-DATA-17`).
- Its Koin module, including the modules it depends on.

## When to create a `:support` module
Lot L2 created two: `:support:vndbclient` (the protocol: client configuration, token header, the `results` / `more` envelope, typed filters, error reporting) and `:support:vndbmodel` (the vocabulary: `VnId`, `Released`, `DisplayTitles`, `Page` and the shared image and title DTOs), because five `:data` modules use them. Field sets stay in the `:data` module that makes the query. Alternative root names that were considered: `:datacommon`, `:foundation`.

## Telemetry modules
`:core:logging` holds the generic contracts and the masking bricks, `:core:logging-posthog` the PostHog adapter; both stay generic. Remote-config keys, defaults and event names are VNDBA-specific and belong in a `:data` module: the consent in `:data:preferences`, the anonymous identifier in `:data:telemetry`, the remote configuration and its DataStore cache in `:data:config`. The dispatch of the consent is `:domain:telemetry` and the welcome screen is `:feature:welcome`. The details are in the [telemetry foundation](../telemetry/00-foundation.md#modules).

## Open points
- Final names and the exact `:data` split: to refine as lots are specified.
- Where an Explore preview component lives if several features use it: `:domain:designsystem` is the default; to confirm at lot L14.
