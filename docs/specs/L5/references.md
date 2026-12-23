# Lot L5 - References
Purpose: keep the evidence behind the lot (hypotheses, prototypes, measurements, rejected options, sources), read only on demand.
Status: draft, last reviewed 2026-12-23

## Hypotheses
| ID | Hypothesis (a sentence that can be false) | Confirmed if | Result |
|---|---|---|---|
| H1 | The incremental read can stop at the first `lastmod` strictly lower than the known maximum and loses no change | For k simulated changes, the saved entries hold all k | Measured (live list, 2026-12-23): k = 0, 1, 50, 99, 100, 101, 250 gave 1, 1, 1, 2, 2, 2, 3 pages, all complete. The 527 `lastmod` were distinct, so equal values are proved by a JVM test only. Decided |
| H2 | Pages that follow the last id (`["id",">","v<n>"]`) return the same entries as pages by number | The two id sets are equal and the ids strictly increase | Measured (live, 2026-12-23): 527 ids in both, strictly increasing. `v0` gives a 400. Decided |
| H3 | Every change of an entry moves its `lastmod` | No code of VNDB changes an entry without it | Read in the source code of VNDB (2026-12-23): false. An edit by the API or in the list page sets it; adding a label from the page of a VN, and deleting a label, do not. This is why a full read is needed |
| H4 | The label 0 counts something other than the entries without a label | One rule explains 22 against 9 | Measured and read in the source (2026-12-23): it counts the entries with no label or with 7 only, 9 + 13 = 22. Decided |
| H5 | A token without `listread` gets an error on `/ulist` | The source or a call shows an error | Read in the source (2026-12-23): false. The answer is 200 with the public entries, without the private labels and the label 0. Not run live: the test account has both permissions. Decided |
| H6 | The permissions of a token never change | VNDB has no way to edit them | Read in the source (2026-12-23): false, a page of the profile edits an existing token. This is why each run calls `/authinfo`. Decided |
| H7 | A module can test itself with a module that depends on it | `:support:vndbclient` compiles and passes with a `testImplementation` of `:support:vndbtesting` | Confirmed (P2). Decided |
| H8 | Koin can build the classes of `:data:session` and simulate the death of the process | The tests that write a file in one life and read it in the next pass | Confirmed (P2), once the scope of the store is a definition. Decided |
| H9 | One Konsist rule finds the classes built by hand and nothing else | On a half-migrated project, it lists the classes not yet moved, without a false positive | Confirmed (P2). Decided |
| H10 | A `koinApplication` can stay open at the end of a test | The next test class gets its own instances | False (P2): the instances of the first one are given to the next class. Decided: every application is closed |

## Prototypes and measurements
### P1 The reads of the list on the real API (H1, H2, H4)
- Method: a throwaway Python script under `%TEMP%`, outside the repository, deleted at the end of the work. Read-only, one run on 2026-12-23, PC to API, no warm-up, a list of 527 entries, the token from `VNDB_TOKEN`, only counts, sizes and times printed. Sizes are uncompressed.

| Read | Requests | Size | Time |
|---|---|---|---|
| Full read by id, `LIST_CARD` | 6 | 338.8 KB | 1,331 ms |
| Sweep by page number, `id,lastmod` | 6 | 19.3 KB | 861 ms |
| Incremental, one page, `LIST_CARD` | 1 | 65.8 KB | 244 ms |

- Labels, count of the API against local rows: 56 equal, 3 off by 1, 1 off by 2 (Voted, 364 against 362), and the label 0 as H4 says.
- `added` and `voted` were never after `lastmod`.
- Not tested: a list that changes during a read, a token without `listread`, a list above 527 entries.

### P2 The shared test code and the architecture test (H7 to H10)
- Method: a throwaway worktree of the commit eaa8ffe8 outside the repository, 2026-12-23, deleted at the end of the work. The two modules, `:support:vndbclient`, `:data:session`, `:data:stats` and `:data:vndetails` were moved; the other modules were left as they were, as violating samples.
- Duplicates found in the project before the step: `RecordingErrorReporter` or `FakeErrorReporter` 9 times, `TestAppDispatchers` 7, `jsonResponse` 6, `fixture` 5, `liveApi` 5, `bodyJson` 4, `FakeAppInfo` 3, and a `VndbApi` over a `MockEngine` 6 times.

| Module | Tests before | Tests after | Failures |
|---|---|---|---|
| `:support:vndbclient` | 122 | 122 | 0 |
| `:data:session` | 34 | 34 | 0 |
| `:data:stats` | 6 | 6 | 0 |
| `:data:vndetails` | 98 | 98 | 0 |
| `:app`, `AppModuleTest` and `Module.verify()` included | 115 | 115, and the prototype of test 21 | 0 |
| `build-logic` | 91 | 91, and the prototype of the guard | 0 |

- The Konsist rule, run before `:data:vndetails` was moved, found 22 class names and read 111 files. It reported 28 calls, each one a real constructor call to remove, and no false positive.
- One run failed in 1 test of `:data:stats`, and the next one in no test of `:data:stats` and 3 of `:data:session`: applications that the prototype left open gave their instances to the next class (H10). Once they were closed, every test passed.
- Not tested: `:data:vncards`, the features and `AppViewModelTest`, which use the pattern of `:data:stats` or of `LoginViewModelTest`; the contract tests.

## Rejected options
- A deletion sweep of `id,lastmod` (the earlier plan): rejected by the owner (Q1). It takes 0.5 s less and 320 KB less, but it cannot see a label change without a new `lastmod` (H3).
- A sweep, plus a weekly full read: rejected, two algorithms and two bounds for the same result.
- Pages by number for the full read: rejected, an entry removed during the read moves the next ones and one is lost, then deleted locally.
- Saving each page of the incremental read as it arrives: rejected, the pages go from new to old, and an interruption hides the older changes for ever.
- The highest `lastmod` of the table as the watermark: rejected, a partial first synchronisation or an edit of lot L10 would move it over changes that were not read.
- The record in DataStore: rejected, it could not be written in the transaction of the rows.
- WorkManager or a synchronisation at each return of the connection: rejected by `API-SYNC-7`.
- A snackbar for a failure: rejected by the owner (Q6), it goes away while the data stays old.
- The use case in `:domain:session` or in `:app`: rejected by the owner (Q7).
- Robolectric: rejected by the owner (Q8), the instrumented tests run in CI.
- The test fixtures of Gradle (`java-test-fixtures`) in place of the two test modules: rejected, each module would publish its own set, and the generic doubles would still need a home that `:feature` and `:app` can reach.
- One test module: rejected. In `:core` it would know VNDB, against `ARCH-DEP-3`; in `:support`, `:app`, `:feature` and `:domain` could not use it, against `ARCH-DEP-10`.
- Mocks of the DataSources with `declareMock`: rejected, the tests of a Repository would no longer read the real decoding and the real database. `TEST-12` keeps the mocks for the classes of other modules.
- An architecture test with a list of the classes written by hand: rejected, a new class would be forgotten.

## Sources
- VNDB API documentation: https://api.vndb.org/kana
- VNDB source code (`lib/VNWeb/ULists/JS.pm`, `lib/VNWeb/ULists/Lib.pm`, `lib/VNWeb/User/Edit.pm`, commit 6b6893dd, read on 2026-12-23): https://code.blicky.net/yorhel/vndb
