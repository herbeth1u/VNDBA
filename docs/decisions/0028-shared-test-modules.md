# ADR 0028: Shared test code lives in two test modules, and a unit test gets the class under test from Koin

Purpose: record where the test code that several modules need lives, how a unit test gets the class under test, and what enforces both.
Status: Accepted
Date: 2026-12-23

## Context
- `TEST-13` was created during lot L5: a unit test never calls the constructor of a class that a Koin module defines. The tests written before it built their Repositories, DataSources and ViewModels by hand.
- Each module had its own copy of the same doubles, because no module held shared test code. The figures are in the evidence summary.
- `ARCH-DEP-3` keeps `:core` free of anything specific to VNDB. `ARCH-DEP-10` keeps `:app`, `:feature` and `:domain` away from the `:support` modules.
- The tests of the session simulate the death of the process: they close the store of the session, then open another one on the same file. `sessionDataModule` created the scope of that store inside another definition, where no test could reach it.
- The specification is in [lot L5](../specs/L5/README.md).

## Decision
Status: Decided by the project owner on 2026-12-23 (questions Q12 and Q13 of lot L5). The other decisions of this section are the architect decisions of the specification, which the owner validated by merging it.

**The older tests (Q12).** Move the unit tests written before `TEST-13` to Koin in a step of lot L5, before its use case. A module for the shared test code is allowed.

**Two modules (`ARCH-DEP-11`).**
- `:core:testing` holds the generic doubles and helpers: `MainDispatcherRule`, `RecordingErrorReporter`, `TestAppDispatchers`, `FakeAppInfo`, `CountingDispatcher`, `MutableClock`, `jsonResponse`, `bodyJson` and `fixture`.
- `:support:vndbtesting` holds what knows VNDB: `FakeVndbServer`, `liveVndbModule` and `requireToken`. It depends on `:core:testing`.
- They are two because no single place works: in `:core` the module would know VNDB, and in `:support` the modules `:app`, `:feature` and `:domain` could not use it.
- A module reaches them from a test configuration only. `checkModuleGraph` rejects a production edge to either of them, except the one from `:support:vndbtesting` to `:core:testing`.
- A double stays in its module while one module uses it. The pull request in which a second module needs it moves it to one of the two.

**The network of a unit test.** `FakeVndbServer` gives a Koin module, loaded after the real one, that replaces the network by a `MockEngine`. Koin builds the `VndbApi` and every class above it.

**The scope of the session store.** It becomes a definition of `sessionDataModule`, with the qualifier `SESSION_STORE_SCOPE`. A test replaces it and ends it as the death of the process does. The scope of the app is the same as before.

**The enforcement (Q13).** A Konsist architecture test, number 21 of the [dependency rules](../architecture/dependency-rules.md), rejects a constructor call in a unit test or a contract test. It covers every class of a constructor definition (`singleOf`, `factoryOf`, `scopedOf`, `viewModelOf`), every class named as a Repository, a DataSource, a use case or a ViewModel, and `VndbApi`. The contract tests were exempt in the specification. The project owner included them on 2026-12-24, in the review of the pull request 194: Koin builds their classes over `liveVndbModule`, which replaces only what `:app` provides and the `User-Agent`.

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| The test fixtures of Gradle (`java-test-fixtures`) | Each module would publish its own set, and the generic doubles would still need a home that `:feature` and `:app` can reach |
| One test module | In `:core` it would know VNDB, against `ARCH-DEP-3`; in `:support`, `:app`, `:feature` and `:domain` could not use it, against `ARCH-DEP-10` |
| Mocks of the DataSources with `declareMock` | The tests of a Repository would no longer read the real decoding and the real database. `TEST-12` keeps the mocks for the classes of other modules |
| An architecture test with a list of the classes written by hand | A new class would be forgotten |

## Consequences
- A new test reuses the shared doubles. The guide is [Shared test code](../process/testing.md#shared-test-code).
- A unit test runs the real Koin definitions of its module, so a definition that cannot be resolved fails there too.
- A `koinApplication` that a test opens without `KoinTestRule` must be closed before the end of the method (`TEST-10`).
- The architecture test reads names in the source. It does not see a class created through an alias, nor a class that a definition creates in a lambda and whose name has none of the four suffixes. The reviews check the rest.
- Two classes of `:app` are still built by hand in their own test, because their definition calls the constructor itself: `AppErrorReporter` and `AndroidKeystoreAead`.
- Rules changed with this record: `ARCH-DEP-11` is created and `TEST-13` is completed.
- Documents changed with this record: [dependency rules](../architecture/dependency-rules.md), [modules](../architecture/modules.md), [testing](../process/testing.md), [writing specs](../process/writing-specs.md), [fixtures and tests](../api/fixtures-and-tests.md).

## Evidence summary
The prototype was a throwaway worktree on 2026-12-23. Details: [references of lot L5](../specs/L5/references.md#p2-the-shared-test-code-and-the-architecture-test-h7-to-h10).
- Counted before the change: `RecordingErrorReporter` or `FakeErrorReporter` 9 times, `TestAppDispatchers` 7, `jsonResponse` 6, `fixture` 5, `liveApi` 5, `bodyJson` 4, `FakeAppInfo` 3, and a `VndbApi` over a `MockEngine` 6 times.
- Measured: `:support:vndbclient`, `:data:session`, `:data:stats` and `:data:vndetails` kept their number of tests (122, 34, 6 and 98) with no failure once moved.
- Measured: a module can test itself with a module that depends on it (`:support:vndbclient` with `:support:vndbtesting`).
- Measured: on the half-migrated project, the Konsist rule read 111 files, found 22 class names and reported 28 calls, with no false positive.
- Measured: an application left open gives its instances to the next test class. One run failed for this reason.
- Not tested by the prototype: `:data:vncards`, the features, `AppViewModelTest` and the contract tests.
