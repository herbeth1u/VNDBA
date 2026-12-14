# Documentation index

Purpose: list every document of the repository, what question it answers, and when it is written.
Status: draft for 5.0.0, last reviewed 2026-12-14

The documentation is the reference for specifying and implementing VNDBA 5.0.0. It is self-contained: nothing outside this repository is needed to read it. Agent instructions are in [AGENTS.md](../AGENTS.md).

Conventions used in all documents:
- Status words: `Decided` (by the project owner), `Measured` (a figure with its unit; "emulator, indicative" when taken on an emulator, because no physical phone was available), `Recommended` (proposed, not yet validated), `Open` (not decided or not verified).
- Rules carry stable IDs such as `ARCH-DEP-1`, numbered per document. IDs are never renumbered.
- Anything not decided or not specified is written under "Open points" or "To specify in lot Lx".

## Product
| Document | Answers |
|---|---|
| [product/overview.md](product/overview.md) | What the app is, its principles, target users, version target |
| [product/scope.md](product/scope.md) | Features of 5.0.0 with status, rankings and statistics, non-goals |
| [product/navigation-and-screens.md](product/navigation-and-screens.md) | Destinations, screen inventory, product rules per specified screen |
| [product/ui-principles.md](product/ui-principles.md) | UI ideas to keep, flaws to avoid, edge-to-edge, adaptive and fast scroller rules |
| [product/preferences.md](product/preferences.md) | Preferences, remote-config keys, defaults, startup rule |
| [product/glossary.md](product/glossary.md) | VNDB and project vocabulary |

## Architecture
| Document | Answers |
|---|---|
| [architecture/overview.md](architecture/overview.md) | Layers, the derivative of Clean Architecture, data flow |
| [architecture/modules.md](architecture/modules.md) | Roots, naming, module map, `:support` |
| [architecture/dependency-rules.md](architecture/dependency-rules.md) | Allowed edges, Room placement, enforcement, architecture tests of lot L0 |
| [architecture/state-and-viewmodels.md](architecture/state-and-viewmodels.md) | ViewModel pattern, Route and Screen, text fields, Compose stability |
| [architecture/navigation-and-adaptive.md](architecture/navigation-and-adaptive.md) | Navigation 3, list-detail, adaptive layout, measured traps |
| [architecture/data-layer.md](architecture/data-layer.md) | Room 3 split, sync, caches, images |
| [architecture/build-and-toolchain.md](architecture/build-and-toolchain.md) | Versions, single JDK, versioning, R8, reproducibility, release pipeline |
| [architecture/quality-gates.md](architecture/quality-gates.md) | Checks, test stack, where each runs, gates |
| [architecture/dependencies.md](architecture/dependencies.md) | Validated stack, pre-releases not used, adding a library |
| [architecture/security-and-privacy.md](architecture/security-and-privacy.md) | Token, backups, telemetry summary, secrets |

## Written in later steps
These documents do not exist yet. They are listed here so that the reading order is known. Links are added when they are written.

| Step | Documents |
|---|---|
| API and decision records (D2) | `docs/api/overview.md`, `client-rules.md`, `field-sets.md`, `filters-and-sorting.md`, `pitfalls.md`, `rankings-and-stats.md`, `sync.md`, `list-editing.md`, `fixtures-and-tests.md`; `docs/decisions/README.md`, `0000-template.md` and decision records 0001 to 0013 |
| Process, roadmap and skills (D3) | `docs/roadmap.md`; `docs/process/workflow.md`, `lots.md`, `writing-specs.md`, `testing.md`, `release.md`, `fdroid.md`, `machine-setup.md`; drafts of skills under `docs/process/skills/` |
| Telemetry (D4) | `docs/telemetry/README.md`, `00-foundation.md`, `lot-1.md` to `lot-6.md`, `acceptance.md`, `conformance-notes.md`; `docs/decisions/0014-telemetry.md` |

## Reading order for a new contributor
1. [AGENTS.md](../AGENTS.md) and [product/overview.md](product/overview.md).
2. [architecture/overview.md](architecture/overview.md), [architecture/modules.md](architecture/modules.md) and [architecture/dependency-rules.md](architecture/dependency-rules.md).
3. The document that matches the lot you are working on.
