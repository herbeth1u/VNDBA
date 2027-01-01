# Dependency rules

Purpose: define the allowed dependencies between modules, the rules about Room placement, how they are enforced, and the architecture tests to write at lot L0.
Status: draft for 5.0.0, last reviewed 2026-12-14

## Rules
| ID | Rule | Status |
|---|---|---|
| ARCH-DEP-1 | Module edges follow the matrix below. Any edge not marked "yes" is forbidden. | Decided |
| ARCH-DEP-2 | `:data -> :data` is allowed and must stay acyclic. | Decided |
| ARCH-DEP-3 | `:core` is generic only, an immutable rule. Anything specific to VNDB (kana filters, field sets, DTOs, `VnId`, labels, VNDB-specific errors, remote-config keys, event names) lives in a `:data` module (or a `:support` module when shared). | Decided |
| ARCH-DEP-4 | `:feature -> :data` is allowed directly. A `:domain` layer is not mandatory. | Decided |
| ARCH-DEP-5 | `:data` never depends on `:domain`, `:feature` or `:app`. | Decided |
| ARCH-DEP-6 | No SQL across modules. A DAO references only tables of its own module. Tables joined by one query belong to the same module (for example `vn`, `ulist`, `label`, `ulist_label` in `:data:vnlist`). When a feature needs data of another module (for example Search asking "is it in my list?"), the Repository composes in memory with the neighbouring Repository. | Recommended |
| ARCH-DEP-7 | `@Entity` and `@Dao` appear only in `:data` modules. `@Database` appears only in `:app`. Every `@Entity` is listed in the `entities` of the `@Database`. No `@Entity` or `@Dao` is `internal`. | Decided (placement), Recommended (the two checks) |
| ARCH-DEP-8 | Architecture rules are enforced by tests: Konsist rules for source rules, and a Gradle task that reads the real module graph for module edges. | Decided (tools), Recommended (the graph task, to prototype in L0) |
| ARCH-DEP-9 | Reusable generic building blocks of these checks (for example the graph task) go to `build-logic`. The rules specific to VNDBA stay in the tests of `:app`. | Recommended |
| ARCH-DEP-10 | `:support` modules are used only by `:data` modules and by other `:support` modules. `:app`, `:feature` and `:domain` never declare a dependency on a `:support` module. The one exception: a `:data` module exposes `:support:vndbmodel` with `api`, and the modules above it then see it transitively. `:support:vndbclient` stays reachable only from `:data` and `:support` modules, and a `:data` module declares it with `implementation` ([ADR 0022](../decisions/0022-vndb-client-in-two-support-modules.md)). | Decided |
| ARCH-DEP-11 | `:core:testing`, `:core:uitesting` and `:support:vndbtesting` hold test code only. A module reaches them from a test configuration, never from a production one; the one exception is `:support:vndbtesting`, which depends on `:core:testing`. The matrix holds for them too: the tests of `:app`, `:feature` and `:domain` use `:core:testing` and `:core:uitesting` only. | Decided ([ADR 0028](../decisions/0028-shared-test-modules.md), [ADR 0030](../decisions/0030-shared-instrumented-test-helpers.md)) |

## Edge matrix
Rows are the module that depends, columns the module depended on. "yes" means allowed.

| From \ To | `:app` | `:feature` | `:domain` | `:data` | `:support` | `:core` |
|---|---|---|---|---|---|---|
| `:app` | - | yes | yes | yes | no | yes |
| `:feature` | no | no (never another feature) | yes | yes | no | yes |
| `:domain` | no | no | yes (other `:domain` modules) | yes | no | yes |
| `:data` | no | no | no | yes (other `:data`, acyclic) | yes | yes |
| `:support` | no | no | no | no | yes (other `:support`) | yes |
| `:core` | no | no | no | no | no | yes (other `:core`) |

The previous rule "`:feature` must not depend on `:data`" is abandoned: it contradicts the matrix above. `:support` is reachable only from `:data` and from other `:support` modules. `:app`, `:feature` and `:domain` never declare a dependency on it (`ARCH-DEP-10`). The one exception is the vocabulary module `:support:vndbmodel`: a `:data` module exposes it with `api`, so that a feature can name `VnId`, `Page` or `ReleasedFilterValue` without a declared edge. The column "`:support`" of the matrix therefore stays "no" for these three rows; only an exposed edge to `:support:vndbmodel` is accepted.

## Room placement
Why: measured on a spike of two pure-JVM `:data` modules and one `:app`. See [data layer](data-layer.md) for the Gradle shape.
- Entities and DAOs live in the `:data` module that owns them. The `@Database` class, the builder and the driver live in `:app`, which regroups all DAOs. Koin provides the DAOs to the DataSources. There is no shared database module.
- Limits that justify the checks of `ARCH-DEP-7`: an SQL or entity error only surfaces when `:app` is compiled; an `@Entity` forgotten in the `entities` list of the `@Database` compiles in `:data` and only fails in the annotation processing of `:app`; `internal` entities and DAOs were not tested for visibility from the generated code in `:app`.

## The `:core` heuristic
A Konsist rule makes `ARCH-DEP-3` checkable by names only: no type name or package segment in the sources of `:core` contains `Vn`, `Vndb` or `Vndba`. The root package of the app (`org.vndba.app`) is ignored: what counts is that the module itself is generic. It is a heuristic: it cannot detect VNDB-specific logic with neutral names, so reviews still check the rule.

## Enforcement
- Konsist 0.18.1 rules run as JUnit tests in `src/test` of `:app`. In continuous integration they run alone through a test filter, so that an architecture failure is visible without the rest of the tests.
- Konsist reads sources, not the Gradle dependency graph. Module-edge rules based on the text of `build.gradle.kts` can be bypassed by a version catalog bundle or an `api` re-export. Therefore the module edges are checked by a Gradle task that reads the resolved project dependencies. It is Recommended and to prototype in lot L0 (gate G5 requires that each guard fails on a faulty sample).
- The exception of `ARCH-DEP-10` is enforced by the same task: an edge is accepted, whatever the matrix says, when it is an exposed edge (an `api` re-export seen from the module above) to `:support:vndbmodel` from `:app`, `:feature` or `:domain`. A declared edge to that module from these roots, and an exposed edge to any other `:support` module, are still rejected. The code change is lot L2, step 2.
- Konsist paths: file scopes resolve from the Gradle project root; use the external-directory scope to test violating samples.

## Architecture tests to write at lot L0
Each rule must be proven to fail on a violating sample (gate G5) and to pass on the project.

| # | Test | Source |
|---|---|---|
| 1 | Module edges follow the matrix (graph task) | `ARCH-DEP-1`, `ARCH-DEP-2`, `ARCH-DEP-5`, `ARCH-DEP-11` |
| 2 | `:core` contains no type or package named after VN, Vndb or Vndba | `ARCH-DEP-3` |
| 3 | `@Entity` and `@Dao` only in `:data`; `@Database` only in `:app` | `ARCH-DEP-7` |
| 4 | Every `@Entity` appears in the `entities` list of the `@Database` | `ARCH-DEP-7` |
| 5 | No `@Entity` or `@Dao` is `internal` (not tested before: visibility from generated code) | `ARCH-DEP-7` |
| 6 | Every text field is called with `state =` (a `TextFieldState`); no `rememberTextFieldState` and no `TextFieldValue` | `ARCH-STATE-3` |
| 7 | No `@Composable` has a parameter whose type name ends with `ViewModel` | `ARCH-STATE-10` |
| 8 | `koinViewModel(` appears only inside a function whose name ends with `Route` (arguments such as `parametersOf` are allowed) | `ARCH-STATE-10` |
| 9 | `*UiState` is a data class or an enum, its constructor parameters are `val`, it declares no `var` | `ARCH-STATE-7` |
| 10 | The `uiState` property of a ViewModel is a `StateFlow<...UiState>` | `ARCH-STATE-6` |
| 11 | No `.update { it.copy(...) }` in a ViewModel (the regex also covers a named lambda parameter) | `ARCH-STATE-5` |
| 12 | Every `:data` module has a Repository and a DataSource | `ARCH-MOD-4` |
| 13 | Koin: every module resolves (manual test) and `Module.verify()` | [quality gates](quality-gates.md) |
| 14 | Every ViewModel that uses `viewModelScope` has a coroutine exception handler | `ARCH-STATE-19` |
| 15 | The `Authorization` header is written only by the VNDB client (`:support:vndbclient`) | `L2-I5` |
| 16 | No HTTP body logging: no `HttpLogLevel` that logs bodies | `API-CLI-12` |
| 17 | A class named `*Dto` is in the `remote` package of its module; `kotlinx.serialization` stays in `remote`, except the `@Serializable` records of a `database` package of a `:data` module and a `NavKey` | `L2-I16` |
| 18 | No `@Query` of a `:data` module reads with `SELECT *` | `ARCH-DATA-15` |
| 19 | Every DataSource is `internal` and named `<Module><Source>DataSource` | `ARCH-MOD-12` |
| 20 | A `*DatabaseDataSource` imports no DTO and a `*RemoteDataSource` imports no entity, row or record | `ARCH-DATA-16` |
| 21 | A unit test or a contract test does not call the constructor of a class that Koin creates | `TEST-13` |
| 22 | The production code uses no `Channel` and no `LiveData`, and a `SharedFlow` only in a file that the owner has validated | `ARCH-STATE-8` |
| 23 | `com.posthog` is imported only by `:core:logging-posthog` | `TEL-2` |
| 24 | A colour literal is only in `ColorPrimitives.kt`, and a primitive is used only by the tokens (`ColorSchemes.kt`, `ExtendedColors.kt`) | `UI-12` |
| 25 | A file with a composable, a `*UiState` or a `*Ui` class, and every file of `:domain:designsystem`, use no type of `:data` or `:support` | `ARCH-STATE-24` |
| 26 | The same files do not use `:domain:vnformatting` | `ARCH-STATE-11`, `ARCH-STATE-13` |
| 27 | A ViewModel with a `stateIn` uses `readReporting` or `orDefaultReporting` (by name: it does not check every source) | `ARCH-STATE-25` |

`WITHOUT ROWID` on pure junction tables is not an architecture test: each `:data` module that owns such a table asserts it in a DAO test on its own test database (`ARCH-DATA-6`, `ARCH-DATA-5`).

Tests 9 to 12 were prototyped in a spike and passed on the sample and failed on violating samples; they are ported at lot L0. Test 8 replaces the earlier spike rule "`koinViewModel()` takes no argument", which is abandoned because `parametersOf` is allowed.

## Open points
- The graph task: implementation and the exact way it reads the project graph (lot L0).
- Whether a check can confirm that a `*Route` receiving a navigation key actually passes it to its ViewModel (not written; not needed with `parametersOf`).
