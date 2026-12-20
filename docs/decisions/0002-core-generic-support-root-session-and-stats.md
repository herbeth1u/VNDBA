# ADR 0002: `:core` is generic only; the `:support` root; `:data:session` and `:data:stats`

Purpose: record where VNDB-specific code lives, what `:core` may contain, and when a `:support` module is created.
Status: Accepted. Amended by 0022 (`ARCH-DEP-10`)
Date: 2026-12-14

## Context
- The first module plan put the VNDB client and a VN model in `:core:network` and `:core:model`. That makes `:core` depend on a specific service and defeats its purpose.
- VNDB-specific code (filters of the kana API, field sets, DTOs, `VnId`, labels, errors, remote-config keys, event names) must live somewhere that is not `:core`. Some of it may be needed by several `:data` modules.
- The project owner wants no catch-all `:data:vndb` module.
- Two API endpoints do not belong to a list or details concern: `/authinfo` (profile, login, permissions) and `/stats` (global counters).

## Decision
Status: Decided.
- `:core` holds generic code only. This rule is immutable (`ARCH-DEP-3`, `ARCH-MOD-3`). Nothing in `:core` is specific to VNDB or VNDBA. That includes `:core:logging`, the telemetry module: the remote-config keys, their defaults and the event names belong in a `:data` module (`:data:config`).
- VNDB-specific logic shared by two or more `:data` modules goes to a new root `:support`, placed between `:data` and `:core`: `:app -> :feature -> :domain -> :data -> :support -> :core` (`ARCH-MOD-6`).
  - A `:support` module is created on demand, only when at least two `:data` modules really need the same logic. Until then, a simple `:data -> :data` dependency is used.
  - One concern per `:support` module. No catch-all.
  - Never a Repository, never Room.
  - A `:support` module depends only on `:core` and other `:support` modules. Only `:data` modules and other `:support` modules depend on it. `:app`, `:feature` and `:domain` never do (`ARCH-DEP-10`).
- `/authinfo` lives in `:data:session` and `/stats` in `:data:stats` (`ARCH-MOD-5`). There is no `:data:vndb`.
- Field sets and filters specific to one query stay in the `:data` module that makes the query.

Status: Recommended.
- A Konsist rule makes `ARCH-DEP-3` checkable by names: no type name and no package segment in `:core` contains `Vn`, `Vndb` or `Vndba`, the root package of the app being ignored. It is a heuristic and reviews still check the rule.

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| The VNDB client and a VN model in `:core:network` and `:core:model` (first plan) | Contrary to "`:core` is generic" |
| A catch-all `:data:vndb` module | Forbidden by the owner: a catch-all module hides concerns |
| Direct `:data -> :data` dependencies for all sharing | Fine for one consumer, but several consumers of the same logic would depend on an unrelated `:data` module. This is why `:support` exists once two or more need it |

## Consequences
- `:core:network` is a generic client (Ktor and OkHttp, token bucket, generic HTTP errors, JSON). The VNDB client configuration (base URL, token header, the `results` and `more` envelope, error mapping) is VNDB-specific: it is either inside the `:data` module that uses it or, when several need it, in a `:support` module.
- Candidates to examine at lot L2: the client configuration, and the VN identifier and shared image and title DTOs.
- The telemetry design follows this rule: anything specific to VNDBA stays out of `:core:*` ([telemetry foundation](../telemetry/00-foundation.md#modules)).
- The name heuristic cannot detect VNDB-specific logic with neutral names.

## Evidence summary
This is a decision of the project owner. The `:support` root was decided after the question of where to put shared VNDB logic was raised; no measurement bears on it. The Room spike showed that a module can own its entities and DAOs without knowing the other modules ([ADR 0003](0003-room-split-across-data-modules.md)), which is what makes small `:data` modules workable.

## Open points
- Which concerns are extracted into `:support` modules: lot L2.
- Where an Explore preview component lives if several features use it: the design system `:domain:designsystem` by default, to confirm at lot L14.
