# Architecture overview

Purpose: describe the layers, the deliberate derivative of Clean Architecture, and the data flow.
Status: draft for 5.0.0, last reviewed 2026-12-14

Status vocabulary used in every architecture document: `Decided` (by the project owner), `Measured` (a figure, with its unit; "emulator, indicative" when taken on an emulator, because no physical phone was available), `Recommended` (proposed, not yet validated), `Open` (not decided or not verified).

## Layers
The code lives in Gradle modules grouped under six roots. The arrow means "may depend on", never "must depend on".

```
:app -> :feature -> :domain (optional) -> :data -> :support (on demand) -> :core
```

| Root | Role |
|---|---|
| `:app` | The Activity, the root Koin module, the Room `@Database`, its builder and its driver, the `NavigationSuiteScaffold`, the wiring of navigation entries, the architecture tests. |
| `:feature` | One module per screen group (`:feature:vnlist`, `:feature:vndetails`, ...). Route, Screen, ViewModel, UiState. Features never know each other. |
| `:domain` | The design system (`:domain:designsystem`), use cases when a feature has real logic, the description parser (`:domain:descriptionparser`). Optional layer. |
| `:data` | One module per data concern. Each has a Repository and a DataSource and owns its Room entities and DAOs. |
| `:support` | VNDB-specific logic shared by two or more `:data` modules. Created on demand. Used only by `:data` and other `:support` modules. |
| `:core` | Generic code only: network client, common utilities, logging. Nothing specific to VNDB or VNDBA. |

## Rules
| ID | Rule | Status |
|---|---|---|
| ARCH-OVR-1 | The root order is `:app -> :feature -> :domain -> :data -> :support -> :core`. Edges are defined in [dependency rules](dependency-rules.md). | Decided |
| ARCH-OVR-2 | `:data` never depends on `:domain`. | Decided |
| ARCH-OVR-3 | Data flows one way, from VNDB to the local database. The UI reads the local database through Repository flows. Edits go to VNDB first, then to the local database. | Decided |
| ARCH-OVR-4 | Every architecture decision, and every change of one, is recorded as an architecture decision record in [docs/decisions](../decisions/README.md). | Decided |
| ARCH-OVR-5 | The module map in [modules](modules.md) is indicative. What constrains is: a `:data` module is Repository plus DataSource, the edges of the dependency matrix, and nothing specific to VNDBA in `:core`. | Decided |

## A deliberate derivative of Clean Architecture
This is not classic Clean Architecture. In the classic version, `:data` implements interfaces owned by the domain layer and depends on it. Here the dependency is inverted on purpose: `:domain` may depend on `:data` (a `:domain` module that needs no data simply does not), and `:data` never depends on `:domain` and implements no domain interface. `:feature` may depend on `:data` directly, and a `:domain` layer is created only when a feature has logic that deserves it.

Why: fewer layers and fewer mapping classes for an app whose business logic is mostly "show and edit a mirrored list". The cost is accepted: use cases, when they exist, depend on concrete Repositories. Status: Decided. The decision is recorded in [ADR 0001](../decisions/0001-module-roots-and-dependency-order.md) and enforced by tests (see [dependency rules](dependency-rules.md)).

## Data flow
1. A sync or a screen refresh asks a `:data` module's DataSource to call the VNDB API through the generic network client in `:core`.
2. The Repository writes the result to the local database (Room 3 with the bundled SQLite driver) or to DataStore.
3. The Repository exposes `Flow`s read from the local store. For the user's list, the UI only reads the local database.
4. Screens that are not backed by the user's list (details, tabs, rankings, statistics) read cached payloads with a time to live, and refresh on demand. See [data layer](data-layer.md).
5. An edit goes to VNDB with a direct request and, on success, updates the local copy. Offline, edits are disabled.
6. A Repository that needs data owned by another `:data` module composes it in memory with that module's Repository, never with SQL across modules.

## Where to read next
- Modules and naming: [modules](modules.md). Allowed edges and enforcement: [dependency rules](dependency-rules.md).
- State, ViewModels and Compose rules: [state and ViewModels](state-and-viewmodels.md).
- Navigation and adaptive layout: [navigation and adaptive](navigation-and-adaptive.md).
- Storage and sync: [data layer](data-layer.md).
- Build, checks, dependencies, security: [build and toolchain](build-and-toolchain.md), [quality gates](quality-gates.md), [dependencies](dependencies.md), [security and privacy](security-and-privacy.md).

## Open points
- None specific to this document. Open points live in the document that owns the subject.
