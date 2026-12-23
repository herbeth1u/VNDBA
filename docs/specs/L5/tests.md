# Lot L5 - Tests and acceptance
Purpose: list the tests, the edge cases, the acceptance criteria, the measurements and the gates of lot L5.
Status: draft, last reviewed 2026-12-23

## Tests
### Test levels
| Level | Decision | Tests and step, or reason |
|---|---|---|
| Architecture tests | Planned | The existing rules run on the new module and the new entity without a change: `ArchitectureTest` (step 4 for the entity, step 6 for `:domain:vnlist`) |
| Guards | Planned | `checkModuleGraph` accepts the new edges (step 6), `checkComposeStability` the new composables (step 7), the schema file is written again (step 4) |
| JVM unit tests | Planned | The algorithm against a fake VNDB and a real database in memory (step 5), the filter (step 2), the session, its guard and the two use cases of `:domain:session` (step 3), the use case and `AppViewModel` (step 6), `VnListViewModel` and the time format (step 7) |
| DAO tests on the JVM | Planned | The record, the page of a full read, the count of the label 0 (step 4) |
| Koin tests | Planned | `AppModuleTest` resolves `SyncVnListUseCase`, `AppViewModel` and `VnListViewModel`; one negative control for `:domain:vnlist` (step 6, step 7) |
| Contract tests | Planned | The read by id with the filter `>` on the real API (step 5) |
| Robolectric tests | Not planned | The instrumented Compose tests of this lot run the same screens on a real Android runtime, in a blocking CI job, and cover what Robolectric simulates |
| Instrumented Compose tests | Planned | The four tests of `SyncFlowTest` (step 8), with the fake server extended in step 6 |
| Journeys | Planned | `sync_first`, `sync_offline`, `sync_foreground`, and the changed first action of `login_session` (step 7 and step 8) |

### Test list
The conventions are those of [testing](../../process/testing.md): JUnit 4, `runTest(UnconfinedTestDispatcher())`, `Dispatchers.setMain(UnconfinedTestDispatcher())` for a ViewModel (`TEST-3`), a collection in `backgroundScope`, `declareMock` for the Repositories and use cases of other modules (`TEST-12`), fakes for the rest, the class under test from Koin (`TEST-13`). No test asserts on elapsed time (`TEST-11`). An exception that crosses `coroutineScope` is compared by its class, because the test runtime can copy it.

Helpers added to `data/vnlist/src/test/kotlin/org/vndba/data/vnlist/TestSupport.kt`:
- `class MutableClock(var instant: Instant) : Clock()`, the same as the one of `:data:vndetails`. The tests start at `Instant.ofEpochSecond(1_800_000_000)`.
- `data class FakeListEntry(val id: Int, val lastmod: Long, val isPrivate: Boolean = false, val labels: List<Int> = emptyList())`.
- `class FakeVndbList(var entries: List<FakeListEntry>)`: `var canReadPrivate = true`; `val handler: MockRequestHandler`, which answers `GET /ulist_labels` with the labels 0, 1 and 7 and `POST /ulist` as VNDB does: it hides the private entries when `canReadPrivate` is false, applies the filter `["id",">","v<n>"]` when there is one, sorts by `id` ascending or by `lastmod` descending, cuts the page `page` of `results` entries, and sets `more`. Any other request fails the test. `var beforeAnswer: suspend (index: Int) -> Unit = {}` runs before the answer to the request number `index`, from 0, and can throw, suspend or change `entries`.
- `fun fakeVndbModule(handler: MockRequestHandler): Module`: defines a `MockEngine`, the client over it and the `VndbApi` that Koin builds from them; it replaces `testApi` and `TestApi`.
- `internal class SyncHarness(entries: List<FakeListEntry>, dispatcher: CoroutineDispatcher, clockOf: (MutableClock) -> Clock = { it }) : AutoCloseable`: opens a `koinApplication` with the real `vnListDataModule` and fakes of its edges only (`fakeVndbModule` over `FakeVndbList`, the DAO of a `ListTestDatabase` in memory, `AppDispatchers`, `Clock`), gives `repository` and `local` from it, and closes it (`TEST-10`, `TEST-13`).
In these tests `refreshCanReadPrivate` returns `list.canReadPrivate`, and the synthetic list of n entries has the ids 1 to n and the `lastmod` 1,700,000,000 + id.

| Test | File | Verifies | Cites |
|---|---|---|---|
| `VndbFilterJsonTest.idAfterFilter` | `support/vndbclient/src/test/kotlin/org/vndba/support/vndbclient/VndbFilterJsonTest.kt` | `IdAfterFilter(VnId(123))` gives `["id",">","v123"]` | `API-FLT-1` |
| `VndbFilterRulesTest.idAfterFilterIsForTheListOnly` | `support/vndbclient/src/test/kotlin/org/vndba/support/vndbclient/VndbFilterRulesTest.kt` | Its endpoints are `Ulist` only and it counts one predicate | `API-FLT-2` |
| `SessionRepositoryTest.refreshAccountUpdatesTheStoredAccount` | `data/session/src/test/kotlin/org/vndba/data/session/SessionRepositoryTest.kt` | After a session with both permissions, an answer with `listwrite` and `admin` and another username gives `Permissions(false, true)` and the new username, in the result and in `session`; the token, the user id and the list owner are unchanged; the same answer again emits nothing | `L5-I17` |
| `SessionRepositoryTest.refreshAccountOfAReplacedTokenWritesNothing` | the same | The stored token is replaced before the answer: the file keeps the values of the new session. An expired session stays expired. A 401, or no connection, stores nothing and is rethrown | `L5-I17` |
| `SessionRepositoryTest.theGuardStopsTheRunningOperations` | the same | With two blocks of `withToken` suspended in parallel, `withoutOperations` runs its block only after both ended, their `finally` included; both callers get `SessionException.NotConnected`; a caller that is cancelled itself gets a `CancellationException`; two guards run one after the other | `L5-I23` |
| `SessionRepositoryTest.anOperationWaitsForTheEndOfTheGuard` | the same | A `withToken` called during a guard does not call its block before the end of the guard; then: after `clearSession`, `NotConnected` and no call; after `saveSession` with another token, one call with the new token; after a guard whose block throws, one call with the old token, and the guard rethrows the failure | `L5-I23` |
| `LogOutUseCaseTest.theStepsRunInsideTheGuard` | `domain/session/src/test/kotlin/org/vndba/domain/session/LogOutUseCaseTest.kt` | With a `withoutOperations` that does not call its block, no step is called; with one that does, the three steps run in their order. The existing tests keep their assertions, and `confirmNothingElseWasCalled` also expects the call of `withoutOperations` | `L5-I23`, `SEC-6` |
| `LogInUseCaseTest.anotherAccountIsStoredInsideTheGuard` | `domain/session/src/test/kotlin/org/vndba/domain/session/LogInUseCaseTest.kt` | Another owner, or none: the two clears and `saveSession` run inside the guard, once. The same owner: `saveSession` runs without the guard | `L5-I23` |
| `VnListDaoTest.aFullReadPageRemovesOnlyInsideItsRange` | `data/vnlist/src/test/kotlin/org/vndba/data/vnlist/VnListDaoTest.kt` | With the local ids 1 to 10, a page that holds 4 and 6 for the range (3, 7] leaves 1, 2, 3, 4, 6, 8, 9, 10, without an orphan in `vn` and `ulist_label`; the bounds 3 and 7 are tested as outside and inside; `Int.MAX_VALUE` removes up to the end; an empty page removes the whole range | `L5-I5` |
| `VnListDaoTest.theRecordIsWrittenWithTheRows` | the same | `saveRecentEntries` and `saveFullReadPage` write the rows and the record; a second record replaces the first: one row; `observeSyncRecord` emits null, then each record | `L5-I3` |
| `VnListDaoTest.labelZeroCountsTheEntriesWithoutALabelOtherThanVoted` | the same | Entries with the labels none, [7], [1], [1, 7] and [12]: the label 0 counts 2, the label 7 counts 2, the label 1 counts 2 | `L5-I16`, `API-PIT-23` |
| `VnListDaoTest.clearListEmptiesTheFiveTables` | the same | Every table has 0 rows, `list_sync` included | `L5-I11` |
| `VnListDatabaseDataSourceTest` (created) | `data/vnlist/src/test/kotlin/org/vndba/data/vnlist/VnListDatabaseDataSourceTest.kt` | The tests of `VnListRepositoryLocalTest` on the entries and the labels, moved and run on the DataSource, without `highestLastmod`; a record makes a round trip with every member null and with every member set. `VnListRepositoryLocalTest` is deleted | `ARCH-DATA-16` |
| `VnListSyncPlanTest.theBoundsOfFreshness` | `data/vnlist/src/test/kotlin/org/vndba/data/vnlist/VnListSyncPlanTest.kt` | Ages -1, 0, 299 and 300 s give due, fresh, fresh, due; each other condition of `isFresh`, broken alone, gives due | `L5-I8` |
| `VnListSyncPlanTest.everyCaseOfTheFullReadPlan` | the same | The combinations of `manual`, the permission equal or not, `syncedAt` null or not, `fullReadAt` null or of age -1, 0, 86,399, 86,400, `fullReadStartedAt` null or of the same ages, against the table of [behaviour](behaviour.md#the-full-read-plan) written by hand in the test | `L5-I7` |
| `VnListSyncTest.aFirstSyncMirrorsTheWholeList` | `data/vnlist/src/test/kotlin/org/vndba/data/vnlist/VnListSyncTest.kt` | For 0, 1, 100, 101 and 250 entries: the local ids are the ids of the fake; `syncState` ends with `lastSyncedAt` equal to the clock and no failure; the requests are `GET /ulist_labels`, one page by `lastmod`, then 1, 1, 1, 2 and 3 pages by id, and nothing else; the first page by id has no filter, the next ones have the last id | `L5-I1`, `L5-I15` |
| `VnListSyncTest.aFirstSyncThatFailsLeavesAnIncompleteList` | the same | No connection at the second page by id of 250 entries: 200 entries are there (the 100 newest and the 100 first), `lastSyncedAt` is null, `failure` is `Offline`. After a success, a failed run keeps `lastSyncedAt` | `L5-I2` |
| `VnListSyncTest.anInterruptedFirstSyncResumesAfterTheLastSavedPage` | the same | After that failure, a second run, automatic then manual in two cases, asks for the ids after 100, not for the first page, and ends complete. The same 30 days later | `L5-I6` |
| `VnListSyncTest.anAutomaticSyncOfAFreshListSendsNoRequest` | the same | After a success, a run at 299 s sends nothing, does not call `refreshCanReadPrivate` and never sets `isSyncing`; a run at 300 s sends two requests, without a read by id; a manual run at 1 s reads the whole list | `L5-I8` |
| `VnListSyncTest.theIncrementalReadStopsAtAStrictlyLowerLastmod` | the same | With 300 known entries, k new ones for k = 0, 1, 98, 99, 100, 101 and 250: the pages asked are 1, 1, 1, 2, 2, 2, 3, and all the new entries are saved. Three entries that share the watermark are all saved again | `L5-I4` |
| `VnListSyncTest.anInterruptedIncrementalReadSavesNothing` | the same | With 150 changes, no connection at the second page: no entry and no watermark changed; the next run saves the 150 | `L5-I3` |
| `VnListSyncTest.aManualSyncRemovesWhatVndbNoLongerReturns` | the same | The first, a middle, the last entry, a whole page, then every entry are removed from the fake: a manual run removes them; an automatic one does it only from 86,400 s after the start of the last full read. A label removed without a new `lastmod` is corrected by the same full read | `L5-I1` |
| `VnListSyncTest.aListThatChangesDuringTheReadLosesNothing` | the same | Between two pages by id, an entry already read is removed, one not yet read is removed, and one is added with a small id: no unchanged entry is lost, and after one more incremental run and one more full read the ids are equal | `L5-I1` |
| `VnListSyncTest.aFullReadThatWasInterruptedIsResumedOrRestarted` | the same | On a complete list, an interrupted read is resumed by an automatic run at 86,399 s, restarted at 86,400 s, and restarted by a manual run | `L5-I7` |
| `VnListSyncTest.theMirrorFollowsThePermission` | the same | With 5 private entries of 20: `listread` lost gives 15 entries, given back gives 20, each time by a read from the start, also when a read was in progress | `L5-I14` |
| `VnListSyncTest.everyFailureMapsToOneState` | the same | The rows of the failure table of [behaviour](behaviour.md#data-and-api), thrown by `refreshCanReadPrivate` or by the fake; `isSyncing` ends false; the failure is thrown to the caller; a success clears it | `L5-I12` |
| `VnListSyncTest.anInvalidPageRemovesNothing` | the same | An empty page with `more` true, a page with a repeated id, and a page that starts at or before the cursor: `Unexpected`, and the local rows and the record of the last valid page are unchanged | `L5-I13` |
| `VnListSyncConcurrencyTest.twoCallsShareOneRun` | `data/vnlist/src/test/kotlin/org/vndba/data/vnlist/VnListSyncConcurrencyTest.kt` | A second call during the labels sends nothing and returns when the run ends; if it is manual, the run does a full read that was not due; when the run fails, the first call throws and the second returns | `L5-I9` |
| `VnListSyncConcurrencyTest.aPullThatArrivesAfterTheDecisionGetsItsOwnRun` | the same | On a list whose full read is not due, a manual call that joins an automatic run after its decision (the test holds the last write with a dispatcher that it controls) is followed by a second run with a full read; the two runs are not at the same time | `L5-I9` |
| `VnListSyncConcurrencyTest.anotherOwnerCancelsTheRunAndClearsTheList` | the same | A call for `u2` during a run of `u1`: the first call returns, no entry of `u1` stays, the list is the one of `u2` | `L5-I10` |
| `VnListSyncConcurrencyTest.clearListStopsTheRun` | the same | `clearList()` during a page by id: it returns, the five tables are empty and stay empty, `syncState` is idle, incomplete and without a failure | `L5-I11` |
| `VnListSyncConcurrencyTest.aCancelledRunIsNotAFailure` | the same | The caller is cancelled during a page: `isSyncing` is false, `failure` keeps its value, the saved pages stay, the caller that joined returns, and the next call starts a new run | `L5-I12` |
| `VnListRepositoryTest.everyFunctionRunsOnTheIoDispatcher` | `data/vnlist/src/test/kotlin/org/vndba/data/vnlist/VnListRepositoryTest.kt` | The test of the dispatcher, moved from `VnListRepositoryLocalTest`, on the functions and the flows that remain. The tests of the deleted functions are deleted | `ARCH-STATE-18` |
| `VnListRemoteDataSourceTest.entriesAfterAsksForTheIdsThatFollow` | `data/vnlist/src/test/kotlin/org/vndba/data/vnlist/remote/VnListRemoteDataSourceTest.kt` | The exact body with and without `after`, the header, a blank token refused before a request. The tests that used `entryPages` or `sweepPages` for a general check use `recentEntryPages` | `API-CLI-8` |
| `VnListContractTest.theReadByIdStillWorks` | `data/vnlist/src/test/kotlin/org/vndba/data/vnlist/remote/VnListContractTest.kt` | On the real API: `entriesAfter` until `more` is false, strictly increasing ids over all the pages, so each page starts after the last id of the one before; the test prints the number of entries and nothing else; it replaces the use of `entryPages` in `firstPageOfEntriesStillDecodes`. Read-only | `API-TEST-3`, `SEC-7` |
| `AppDatabaseSchemaTest.theExportedSchemaIsVersionOneWithTheSevenTables` | `app/src/test/kotlin/org/vndba/app/AppDatabaseSchemaTest.kt` | The existing test, renamed, with `list_sync` | `ARCH-DATA-10` |
| `SyncVnListUseCaseTest.nothingRunsWithoutAConnectedSession` | `domain/vnlist/src/test/kotlin/org/vndba/domain/vnlist/SyncVnListUseCaseTest.kt` | `withToken` that throws `SessionException.NotConnected` or `SessionException.Expired`, and a session that is not `Connected` inside the block: `sync` is not called and nothing is thrown | `L5-I18` |
| `SyncVnListUseCaseTest.theRunGetsTheAccountAndRefreshesIt` | the same | `sync` receives the token, the user id, the stored `listRead` and the trigger; the lambda calls `refreshAccount` with the same token and returns the new `listRead` | `L5-I14` |
| `SyncVnListUseCaseTest.onlyUnexpectedFailuresAreThrown` | the same | `Offline`, `Unauthorized` and `SessionException.NotConnected` are swallowed; `IllegalStateException`, `NetworkException.Malformed` and `CancellationException` are thrown | `ARCH-STATE-20` |
| `VnListDomainKoinControlTest.negativeControlAModuleWithoutItsIncludesFailsToResolve` | `domain/vnlist/src/test/kotlin/org/vndba/domain/vnlist/VnListDomainKoinControlTest.kt` | `SyncVnListUseCase` cannot be created without the includes | `QUAL-2` |
| `AppViewModelTest.aConnectedSessionStartsAnAutomaticSync` | `app/src/test/kotlin/org/vndba/app/AppViewModelTest.kt` | One call with `Automatic` for `Connected`, none for `NotConnected` and `Expired`; one more after `Expired` then `Connected`; one more when the collection starts again after 5 seconds of virtual time, none before | `ARCH-STATE-17` |
| `AppViewModelTest.theGateDoesNotWaitForTheSync` | the same | With a use case that never returns, the state is `Main`; with one that throws, the state is `Main` and the failure is reported once; before the first session value, the state is `Loading` | `L5-I19` |
| `AppModuleTest` | `app/src/test/kotlin/org/vndba/app/AppModuleTest.kt` | The fake DAO has the new members; `AppViewModel`, `VnListViewModel` and `SyncVnListUseCase` resolve | `QUAL-2` |
| `SyncTimeFormatTest.theDateIsShownOnlyForAnotherDay` | `feature/vnlist/src/test/kotlin/org/vndba/feature/vnlist/SyncTimeFormatTest.kt` | The same day, 00:00 and 23:59, the day before, the day after, another year, and two instants that are the same day in UTC and not in `Asia/Tokyo`; the result is in English under `Locale.FRANCE` as default locale | `UI-8` |
| `VnListViewModelTest.everyStatusOfAConnectedSession` | `feature/vnlist/src/test/kotlin/org/vndba/feature/vnlist/VnListViewModelTest.kt` | The nine rows of the table of [behaviour](behaviour.md#the-state-of-the-screen), with `count` for 1, 2 and 1,250 | `L5-I20` |
| `VnListViewModelTest.theBannersFollowTheFailureAndThePermission` | the same | Each failure gives its title; the message with and without a last success; the failure stays while `isSyncing` is true and goes with the success; `showLimitedAccess` follows `listRead` and is false outside `Connected` | `L5-I22` |
| `VnListViewModelTest.oneRefreshRunsAtATime` | the same | Two calls of `onRefresh` make one call with `Manual`; `isRefreshing` stays true until 500 ms of virtual time when the use case returns at once, and until its end when it is longer; it becomes false after an exception, which is reported once | `L5-I21` |
| `SyncFlowTest.theListIsDownloadedAfterALogin` | `app/src/androidTest/kotlin/org/vndba/app/SyncFlowTest.kt` | With 250 entries on the fake: log in as `LoginFlowTest` does, go back to My VN list, "250 visual novels" is shown | `L5-I1` |
| `SyncFlowTest.aPullRemovesADeletedEntry` | the same | From "250 visual novels", one entry is removed from the fake, a pull is made: "249 visual novels" | `L5-I1` |
| `SyncFlowTest.aFailureIsShownUntilARetrySucceeds` | the same | From "250 visual novels", the fake goes offline, a pull is made: "No connection" and "250 visual novels" are shown; the fake comes back, "Retry" is tapped: "No connection" disappears | `L5-I22` |
| `SyncFlowTest.aTokenWithoutReadAccessShowsThePublicPart` | the same | With 50 private entries of 250 and no permission `listread`: "200 visual novels", "Limited access" and the button "Manage tokens on VNDB" are shown. The button is not tapped: the browser is outside the app | `L5-I14`, `L5-I22` |

The instrumented tests use the real graph, database, Keystore and client, with these additions:
- `FakeVndb` answers `/ulist_labels` and `/ulist` for `TEST_TOKEN` and 401 for another token. Its members: `data class Entry(val id: Int, val lastmod: Long, val isPrivate: Boolean = false)`, `@Volatile var entries: List<Entry> = emptyList()`, `@Volatile var permissions: List<String> = listOf("listread", "listwrite")`, `@Volatile var isOffline: Boolean = false`. When `isOffline`, `intercept` throws `IOException("offline")`. It applies the filter, the sort, the page and `more` as `FakeVndbList` does, reads the body with `org.json` of Android, and hides the private entries without `listread`. `reset()` sets the four members back. No library is added.
- `SessionTestRule` replaces each `clearSession()`, in `before` and in `after`, by `repository.withoutOperations { vnListRepository.clearList(); repository.clearSession() }`, and gains no other public member.
- A test that needs a session calls `saveSession(TEST_TOKEN, Account("u1", "alice", Permissions(listRead, listWrite)))`, as `LoginFlowTest` does, with the same permissions as `FakeVndb.permissions`. The fake is filled before.
- The pull is a gesture on the text of the count: `performTouchInput { swipe(center, center + Offset(0f, 240.dp.toPx()), 500) }`. The threshold of Material 3 is 80 dp, and the finger moves twice the distance of the indicator, so 160 dp is the minimum.
- A pull, and a change of the fake after the first synchronisation, are made only once a text that starts with "Last synchronised" is shown: the first run has then ended.
- The client keeps its real rate limit of 10 requests, then one per 1.6 s, for the whole process. The waits of 30 s of `LoginFlowTest` cover it.
- The rules, their order and the effect dispatcher are those of `LoginFlowTest`.

Not covered by an instrumented test: the return to the foreground after 5 minutes, the airplane mode of the system and the death of the process. The journeys cover them.

## Edge cases
| Case | Expected behaviour | Test |
|---|---|---|
| Empty VNDB list | complete, `Empty`; the watermark is 0, so the first entries added later are all read | `VnListSyncTest.aFirstSyncMirrorsTheWholeList` |
| Exactly 100 entries | one page by id, `more` is false | `VnListSyncTest.aFirstSyncMirrorsTheWholeList` |
| 99 changes | the first page ends with the entry that is equal to the watermark, so the second page is read, and stops at its first entry | `VnListSyncTest.theIncrementalReadStopsAtAStrictlyLowerLastmod` |
| Entries with the same `lastmod` | the ones equal to the watermark are saved again, which changes nothing | `VnListSyncTest.theIncrementalReadStopsAtAStrictlyLowerLastmod` |
| An entry is removed on VNDB while the incremental pages are read | an entry can move over the bound between two pages and be missed; the next full read brings it | `VnListSyncTest.aListThatChangesDuringTheReadLosesNothing` |
| The user removes every entry on VNDB | the next full read empties the local list; no safeguard asks the user | `VnListSyncTest.aManualSyncRemovesWhatVndbNoLongerReturns` |
| The clock of the device is set back | the ages are negative: the list is due, and so is the full read | `VnListSyncPlanTest.theBoundsOfFreshness`, `VnListSyncPlanTest.everyCaseOfTheFullReadPlan` |
| The process dies after the last page and before the end of the run | the list is shown as incomplete; the next run skips the full read and marks it complete | `VnListSyncPlanTest.everyCaseOfTheFullReadPlan` |
| The process dies after a failure, less than 5 minutes after a success | no banner at the next start, and no request: the failure is in memory only | none: accepted, the data is less than 5 minutes old |
| The permission is removed from the token after `/authinfo` and before the pages | the private entries are removed, and the next run sees the changed permission and reads again | `VnListSyncTest.theMirrorFollowsThePermission` |
| The token is replaced for the same account while a run uses the old one, and VNDB refuses the old one | the new session stays connected; no run starts by itself until the next trigger | `SessionRepositoryTest.aStale401DoesNotExpireANewerSession` for the session; the rest is accepted |
| A synchronisation is asked for during a logout | it waits for the end of the logout, then does nothing: the list stays empty | `SessionRepositoryTest.anOperationWaitsForTheEndOfTheGuard` |
| A logout during a synchronisation | the run is cancelled, then the data is erased; no failure is shown or reported | `SessionRepositoryTest.theGuardStopsTheRunningOperations`, `SyncVnListUseCaseTest.onlyUnexpectedFailuresAreThrown` |
| A logout that fails after the list was erased | the user is still logged in, `FirstSync` is shown, and the next trigger or a pull downloads the list again | `SessionRepositoryTest.anOperationWaitsForTheEndOfTheGuard` for the guard, `VnListViewModelTest.everyStatusOfAConnectedSession` for the screen |
| The token is refused, then the user logs in again to the same account less than 5 minutes after the last success, with no full read in progress | the list is fresh: no request, and the time of the last success is shown | `VnListSyncTest.anAutomaticSyncOfAFreshListSendsNoRequest` |
| No browser on the device, "Manage tokens on VNDB" is tapped | nothing happens and nothing is reported, as on the login screen | none: accepted, `openCustomTab` of lot L4 is unchanged |
| 0 entries and 1 entry | "Your list is empty"; "1 visual novel" | `VnListViewModelTest.everyStatusOfAConnectedSession` |
| A label that no entry has, a label absent from the table | unchanged from lot L3 | `VnListDatabaseDataSourceTest` |

## Acceptance criteria
Criteria 1 to 6 are commands. The others are replayed on `emulator-5554`, with every `adb` command pinned to it. The token comes from `VNDB_TOKEN` only and is never printed (`SEC-2`, `SEC-8`).
1. `./gradlew spotlessCheck detekt checkModuleGraph` passes, then `./gradlew clean`, then `./gradlew --no-build-cache checkComposeStability --strict test assembleDebug`, as separate invocations ([testing](../../process/testing.md#commands)).
2. `./gradlew contractTest` with `VNDB_TOKEN` set passes, `VnListContractTest` included, with no write request.
3. In one PowerShell command, `$env:ANDROID_SERIAL = "emulator-5554"; ./gradlew :app:connectedDebugAndroidTest` passes the 10 instrumented tests, three runs in a row, on API 26 and on API 36.
4. The CI job `instrumented-tests` passes on the last pull request with 10 tests run and none skipped, and its duration is reported against the median of 3.0 min in [testing](../../process/testing.md).
5. `git grep -n -i "sweep" -- "*.kt"` finds nothing.
6. `python3 -I config/specs/lint_specs.py . docs/specs/L5` gives no finding after the lot.
7. First synchronisation with the test account, after `pm clear` and a login: the count on the screen equals the number that `VnListContractTest.theReadByIdStillWorks` prints on the same day, and "Last synchronised" shows the time of the device.
8. The three journeys and `login_session` pass on API 26 and on API 36 with the debug APK. The reports are not committed; the pull request gives each result.

    | Journey | State prepared before it, outside the journey | What it checks |
    |---|---|---|
    | `sync_first.journey.xml` | data cleared, login made, then the app force-stopped while "Downloading the rest of your list." is shown, then airplane mode on and the app launched | the entries already saved are shown with "This list is incomplete. Pull down to download the rest." and the banner "No connection"; the journey turns the airplane mode off in the system settings, pulls, and sees "Last synchronised" |
    | `sync_offline.journey.xml` | a complete list, then airplane mode on | a pull shows "No connection" and keeps the count; the banner is still there after a change of tab; airplane mode off, then "Retry": the banner goes and the time changes |
    | `sync_foreground.journey.xml` | a complete list; then the Home key, and a wait of 5 min 30 s outside the journey | the app is opened from the recent apps: the list is still shown, no pull indicator appears, and "Last synchronised" shows a newer time without a gesture |

9. The previews of `VnListScreen.kt` and `StatusBanner.kt` listed in [behaviour](behaviour.md#the-strings) render in light and dark, and `VnListScreenContentWithBanners` shows the two banners in their order without a text cut.
10. After a logout, `adb -s emulator-5554 shell run-as org.vndba.app` gives a copy of `databases/vndba.db` whose five list tables are empty, or the pull request says which tool could not read it.
11. `logcat` of the whole replay does not contain the token.
12. `git grep -n "TOKEN_PAGE_URL" -- "*.kt"` finds the definition in `VndbLinks.kt` and its use in `LoginRoute.kt` and `VnListRoute.kt`, and nothing else in code; on the emulator, "Create a token on VNDB" of the login screen still opens the page in a custom tab.
13. The measurements M1 to M3 are in the pull request, with the unit and "emulator, indicative".

## Measurements
| Measurement | Method | Threshold | Replayed in step |
|---|---|---|---|
| M1: time from the creation of `AppViewModel` to the state `Main`, cold process, connected session | A temporary `Log.d` with `SystemClock.elapsedRealtime()`, not committed; `am force-stop`, then start; one warm-up run, then 5 runs, median and maximum in ms (`TEST-8`) | Alert level: a median above 250 ms, the one of M1 of lot L4 for the same read; the replay reports it to the owner and fails nothing | 9 |
| M2: first synchronisation of the test account, from the login to `lastSyncedAt` | The same log in the Repository; 3 runs after `pm clear`, median in ms, with the number of entries | Alert level: a median above 10 s for 527 entries, 7.5 times the 1,331 ms of the prototype [P1](references.md#prototypes-and-measurements) on a PC; reported, fails nothing | 9 |
| M3: automatic synchronisation without a full read, from its start to its end | The same log; 5 runs spaced by 5 minutes or with a temporary `FRESH_SECONDS` of 0, median in ms | None: the first figure on a device, kept as the reference | 9 |

## Gates
| Gate | Check | Fallback |
|---|---|---|
| `QUAL-2` Koin | `AppModuleTest` and the negative controls | A failure is fixed in the module that lacks an `includes`, never in the test |
| `QUAL-6` Compose stability | `./gradlew checkComposeStability --strict` after `clean` | A parameter that is not stable gets a stable type; the baseline is not edited |
| `QUAL-10` instrumented tests in CI | The job `instrumented-tests` | A failure of the emulator itself is read in the log and rerun with `gh run rerun`; no test is skipped |
| `SPEC-14` specification check | The job `specs` of CI | A finding is fixed in the specification through an erratum |
