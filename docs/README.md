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
| [product/ui-reference/README.md](product/ui-reference/README.md) | The screenshots of the 3.x UI, described screen by screen and by lot, and what 5.0.0 does differently |
| [product/preferences.md](product/preferences.md) | Preferences, remote-config keys, defaults, startup rule |
| [product/vndb-links.md](product/vndb-links.md) | Which addresses of VNDB open in the app, and in which lot |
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

## VNDB API
| Document | Answers |
|---|---|
| [api/overview.md](api/overview.md) | Base URL, authentication, endpoints, query model, response envelope, errors, headers |
| [api/client-rules.md](api/client-rules.md) | Rate limits, request budget, retries, timeouts, cache lifetimes |
| [api/field-sets.md](api/field-sets.md) | Exact field strings per screen, title rule, response sizes |
| [api/filters-and-sorting.md](api/filters-and-sorting.md) | Filter syntax, verified filters and sort keys, local sorts |
| [api/pitfalls.md](api/pitfalls.md) | Every verified trap of the API, with evidence and the required client behaviour |
| [api/dto-nullability.md](api/dto-nullability.md) | For every DTO property, what the official documentation says about null and what the class declares |
| [api/rankings-and-stats.md](api/rankings-and-stats.md) | The four rankings, `/stats` counters, caches |
| [api/sync.md](api/sync.md) | Synchronisation: requests, algorithm, edge cases, costs |
| [api/list-editing.md](api/list-editing.md) | `PATCH` and `DELETE` semantics, panel-to-API mapping, read-only mode, test policy |
| [api/fixtures-and-tests.md](api/fixtures-and-tests.md) | Fixtures, mock engines, contract tests, token handling in tests |

## Decision records
| Document | Answers |
|---|---|
| [decisions/README.md](decisions/README.md) | What a decision record is, how to add one, the index of records 0001 to 0014 |
| [decisions/0000-template.md](decisions/0000-template.md) | The template of a record |

## Roadmap and process
| Document | Answers |
|---|---|
| [roadmap.md](roadmap.md) | The ordered lots L0 to L21, LP, LA, LE and LT, dependencies, critical path, gates and their status |
| [process/workflow.md](process/workflow.md) | Hybrid workflow, discussions per lot, branches, commits, pull requests, review checklist, definition of done |
| [process/lots.md](process/lots.md) | Per lot: scope, modules, questions to specify, acceptance criteria, tests, gates, risks |
| [process/writing-specs.md](process/writing-specs.md) | How a lot specification is written and stored (one folder of seven files per lot), the determinism rules and checks, corrections during a lot, the start-of-lot prompt |
| [specs/_template/](specs/_template/README.md) | The skeleton of a lot specification: seven files, copied for each new lot. The specifications themselves are `specs/<lot-id>/` (folders) and, for L0, L1 and LA, single files |
| [process/testing.md](process/testing.md) | Test pyramid, which tests run when, Koin and Robolectric policies, emulator, journeys, measurement rules |
| [process/dependency-updates.md](process/dependency-updates.md) | How versions are kept up to date, and what is verified before an update is merged: libraries, Gradle, JDK, `compileSdk`, `targetSdk` |
| [process/release.md](process/release.md) | Tag flow, version literals, workflows, reproducibility job, secrets and keystore, changelog texts, roll back |
| [branding/app-icon/README.md](branding/app-icon/README.md) | The reference images of the app icon, their licence, how the app uses the icon, and the store image of lot L16 |
| [process/fdroid.md](process/fdroid.md) | Signing path B, metadata fields, how F-Droid verifies the APK, the `fdroiddata` procedure, known unknowns |
| [process/machine-setup.md](process/machine-setup.md) | Developer machine checklist: JDK 21, Android Studio, emulator, Linux environment for fdroidserver, `VNDB_TOKEN`, shell pitfalls |
| [../.claude/skills/README.md](../.claude/skills/README.md) | The project skills (`new-module`, `new-screen`, `vndb-api`, `add-dependency`, `update-dependencies`, `lot-workflow`, `review-against-rules`, `resolve-review-threads`, `vndba-specs`) and how they are kept in sync |

## Telemetry
The telemetry is one lot, LT.

| Document | Answers |
|---|---|
| [telemetry/README.md](telemetry/README.md) | Index of the telemetry documents, reading order, status |
| [telemetry/00-foundation.md](telemetry/00-foundation.md) | Rules `TEL-1` to `TEL-17`, vocabulary, modules, consent workflow, local storage, invariants, global parameters |
| [telemetry/operations.md](telemetry/operations.md) | How PostHog is operated: projects, flags, build on the test project, reading of a trace, delays, privacy page |
| [specs/LT/README.md](specs/LT/README.md) | The specification of the lot: consent, crash reports, remote configuration, privacy policy |
| [decisions/0014-telemetry.md](decisions/0014-telemetry.md) | Decision record: PostHog Cloud EU, core artifact behind a wrapper, opt-in only |
| [decisions/0015-consent-flow-and-welcome-screen.md](decisions/0015-consent-flow-and-welcome-screen.md) | Decision record: consent repository, use case and welcome screen |
| [decisions/0016-one-okhttpclient-per-library.md](decisions/0016-one-okhttpclient-per-library.md) | Decision record: one `OkHttpClient` per library, built by a factory |
| [decisions/0032-telemetry-in-one-lot.md](decisions/0032-telemetry-in-one-lot.md) | Decision record: one lot, the volume limit, the test build, the consent in the preferences, the settings of the VNDB client |

## Reading order for a new contributor
1. [AGENTS.md](../AGENTS.md) and [product/overview.md](product/overview.md).
2. [architecture/overview.md](architecture/overview.md), [architecture/modules.md](architecture/modules.md) and [architecture/dependency-rules.md](architecture/dependency-rules.md).
3. The document that matches the lot you are working on.
