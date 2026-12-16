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
| ARCH-MOD-6 | A `:support` module is created only when two or more `:data` modules need the same VNDB-specific logic. Until then, a simple `:data -> :data` dependency is used. One concern per `:support` module (no catch-all), never a Repository, never Room. A `:support` module depends only on `:core` and other `:support` modules, and only `:data` modules and other `:support` modules may depend on it (`:app`, `:feature` and `:domain` never do; see `ARCH-DEP-10`). | Decided |
| ARCH-MOD-7 | The design system (theme, components, fast scroller, empty / error / loading states, Explore previews) is `:domain:designsystem`. The BBCode description parser is `:domain:descriptionparser`, pure JVM. | Decided |
| ARCH-MOD-8 | Features never depend on each other. A feature exposes its navigation entries and receives navigation callbacks. `:app` wires them. | Decided |
| ARCH-MOD-9 | Koin: one Koin module per Gradle module, built with `module { includes(...) }` for what it needs, ViewModels with `viewModelOf(::X)`. `:app` includes only the top-level modules. No Koin annotations, no `koin-compose-navigation3`. | Decided |
| ARCH-MOD-10 | Pure JVM modules are preferred. A module is an Android library only when it needs Android APIs. | Decided |
| ARCH-MOD-11 | Architecture tests live in `src/test` of `:app`, not in a module of their own and never in `:core`. | Recommended |

`ARCH-MOD-11` is Recommended: a separate test module was authorised by the project owner, but it would fall outside the roots, so it is not created. To confirm.

## Module map v0 (indicative)
Names are indicative. The constraints of `ARCH-OVR-5` apply.

```
:app                         Activity, root Koin module, @Database + builder + driver, NavigationSuiteScaffold,
                             wiring of navigation entries, architecture tests (src/test)
:feature:vnlist  :feature:vndetails  :feature:search  :feature:explore
:feature:rankings  :feature:statistics  :feature:recommendations
:feature:settings  :feature:preferences  :feature:login  :feature:welcome
:domain:designsystem         theme, components, fast scroller, empty/error/loading states, Explore previews
:domain:descriptionparser    use case parsing the VNDB BBCode (pure JVM)
:domain:telemetry            UpdateTrackingWithConsentUseCase (dispatches the consent to the telemetry SDKs)
:domain:...                  use cases, created when a feature has logic (otherwise :feature -> :data directly)
:data:session  :data:stats   /authinfo and /stats each have their own module
:data:vnlist  :data:vndetails  :data:rankings  :data:preferences  :data:config  :data:consent  :data:telemetry ...
                             each = Repository + DataSource (+ the Room entities and DAOs it owns)
:support:...                 on demand, see ARCH-MOD-6
:core:network                generic HTTP client (Ktor/OkHttp), factory of OkHttpClient, token bucket, generic HTTP errors, JSON
:core:media                  image loading (Coil), with its own OkHttpClient
:core:common                 combineMore, AppDispatchers (injected dispatchers), generic utilities
:core:info                   AppInfo (isDebug), implemented in :app
:core:logging                ErrorReporter and Analytics contracts, onEachReporting, the coroutine exception handler, message masking (generic, no PostHog)
:core:logging-posthog        PostHog adapter with its own OkHttpClient (the only module that depends on PostHog)
```

Note on statistics: the data module for `/stats` is `:data:stats` (decision `ARCH-MOD-5`); the feature module is `:feature:statistics`.

## What each root contains
| Root | Contains | Does not contain |
|---|---|---|
| `:app` | Activity, Koin root, `@Database`, Room builder, SQLite driver, navigation wiring, architecture tests | Business logic, screens |
| `:feature:x` | `XRoute`, `XScreen`, `XViewModel`, `XUiState`, entries extension, the feature's Koin module, previews | A Repository, Room, Android-wide shared components |
| `:domain:x` | Design system, use cases, parsers | Room, network calls |
| `:data:x` | `XRepository`, `XDataSource`, the DTOs and field sets of its queries, its Room entities and DAOs, its DataStore | The `@Database` class, anything of another `:data` module's tables, a UI type |
| `:support:x` | One VNDB-specific concern shared by several `:data` (for example client configuration, shared identifiers) | A Repository, Room, UI |
| `:core:x` | Generic network client, utilities, logging | Any type or package named after VNDB, VNDBA or VN |

## What every `:data` module must have
- A DataSource that talks to one source (network, database or DataStore) and a Repository that exposes it.
- If it persists data in Room: its own entities and DAOs, tested on a small test database of its own (see [data layer](data-layer.md)). It does not know in which database they are assembled.
- Its Koin module, including the modules it depends on.

## When to create a `:support` module
Candidates to examine at lot L2: the VNDB client configuration (base URL, token header, the `results` / `more` envelope, error mapping) and the VN identifier and shared image or title DTOs, if several `:data` modules use them. Field sets and filters specific to one query stay in the `:data` module that makes the query. Alternative root names that were considered: `:datacommon`, `:foundation`.

## Telemetry modules
`:core:logging` holds the generic contracts and the masking bricks, `:core:logging-posthog` the PostHog adapter; both stay generic. Remote-config keys, defaults and event names are VNDBA-specific and belong in a `:data` module: the consent in `:data:consent`, the anonymous identifier in `:data:telemetry`, the remote configuration and its DataStore cache in `:data:config`. The dispatch of the consent is `:domain:telemetry` and the welcome screen is `:feature:welcome`. The details are in the [telemetry foundation](../telemetry/00-foundation.md#modules).

## Open points
- Final names and the exact `:data` split (for example `:data:preferences` and `:data:config`): to refine as lots are specified.
- Where an Explore preview component lives if several features use it: `:domain:designsystem` is the default; to confirm at lot L14.
