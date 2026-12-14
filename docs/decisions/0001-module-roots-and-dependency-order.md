# ADR 0001: Module roots and dependency order

Purpose: record the root order of the Gradle modules and the allowed edges, as a deliberate derivative of Clean Architecture.
Status: Accepted
Date: 2026-12-14

## Context
- VNDBA 5.0.0 is a rewrite whose business logic is mostly "show and edit a mirrored list". A classic layering (presentation, domain, data, with the data layer implementing interfaces owned by the domain) adds layers and mapping classes that this app does not need.
- The project owner wants a strict, checkable module order, with `:data` free of any dependency on the domain layer.
- An earlier experiment wrote a Konsist rule "`:feature` must not depend on `:data`". It contradicted the decision of the project owner and is abandoned.
- A `:support` root was added later between `:data` and `:core`: see [ADR 0002](0002-core-generic-support-root-session-and-stats.md).

## Decision
Status: Decided.
- The roots are `:app`, `:feature`, `:domain`, `:data`, `:support` and `:core`. The order is `:app -> :feature -> :domain (optional) -> :data -> :support -> :core`. The arrow means "may depend on", never "must depend on" (`ARCH-OVR-1`).
- It is a derivative of Clean Architecture on purpose. `:domain` may depend on `:data`. `:data` never depends on `:domain`, `:feature` or `:app`, and implements no domain interface (`ARCH-OVR-2`, `ARCH-DEP-5`).
- `:feature -> :data` is allowed directly. A `:domain` layer is not mandatory: it is created when a feature has logic that deserves it (`ARCH-DEP-4`).
- `:data -> :data` is allowed and must stay acyclic (`ARCH-DEP-2`).
- A feature never depends on another feature. `:app` wires the navigation entries (`ARCH-MOD-8`).
- The edge matrix is in [dependency rules](../architecture/dependency-rules.md) (`ARCH-DEP-1`). Any edge not marked "yes" is forbidden.
- Use cases, when they exist, depend on concrete Repositories.

Status: Recommended (not yet validated by a prototype).
- The edges are checked by a Gradle task that reads the resolved module graph, in addition to Konsist rules on sources (`ARCH-DEP-8`). The task is prototyped in lot L0.
- The architecture tests live in `src/test` of `:app`, not in a module of their own (`ARCH-MOD-11`). The project owner authorised a separate module, but it would fall outside the roots.

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| Classic Clean Architecture: `:data` depends on `:domain` and implements its interfaces | More layers and more mapping classes for an app that mostly mirrors and edits a list. The owner chose the inverted dependency |
| A mandatory `:domain` layer between `:feature` and `:data` | The owner made `:domain` optional and allowed `:feature -> :data` directly |
| The rule "`:feature` must not depend on `:data`" from the first experiment | Contradicts the owner's decision |
| Module rules written as Konsist checks of the text of `build.gradle.kts` | Konsist reads sources, not the dependency graph. A version catalog bundle or an `api` re-export can bypass a text rule |

## Consequences
- Fewer layers and fewer mapping classes. The cost is accepted: use cases are tied to concrete Repositories, and a feature can reach a `:data` module without a domain type in between.
- Because anything can reach `:data`, the rule "no SQL across modules" and the composition of Repositories in memory are essential (`ARCH-DEP-6`).
- Architecture tests must be written at lot L0 and each must fail on a violating sample (gate G5). The list is in [dependency rules](../architecture/dependency-rules.md).
- `:data -> :data` acyclicity must be checked too; the graph task is the place for it.

## Evidence summary
- Konsist 0.18.1 ran on AGP 9.5.3 and Kotlin 2.5.0 in a spike: 13 tests took 3.6 s (no emulator involved). Rules failed on violating samples with the rule's own message.
- A spike of 6 modules (`:app`, `:feature`, `:domain` x2, `:data`, `:core`) and a navigation spike of 8 modules built and ran.
- Konsist reads sources only, so module-edge rules written on `build.gradle.kts` text can be bypassed: this is the reason for the graph task. The graph task itself was not prototyped yet.

## Open points
- The implementation of the graph task and how it reads the project graph: lot L0.
- Final module names and the exact `:data` split: refined as lots are specified (see [modules](../architecture/modules.md)).
