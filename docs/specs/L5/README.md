# Lot L5 - Synchronisation
Purpose: mirror the VNDB list of the connected account into the local database, at the right moments, without ever showing an incomplete or old list as a complete and recent one, so that the list lot only reads the database.
Status: draft, last reviewed 2026-12-23

## Identification
- Needs: L4, merged. Base: `v5`.
- Consumes: the reaction host of LA, the design system of L1, the client and the remote list of L2, the tables and the DAO of L3, the session and the instrumented test base of L4. The table is in [contracts](contracts.md#consumes).
- Exposes: `SyncVnListUseCase`, `VnListRepository.sync`, `syncState` and `observeEntryCount`, `VnListSyncState`, `SessionRepository.refreshAccount` and `withoutOperations`, `IdAfterFilter`, `StatusBanner`, `AppIcon.Info`, `TOKEN_PAGE_URL`, the statuses of My VN list, and the shared test code of `:core:testing` and `:support:vndbtesting`. The signatures are in [contracts](contracts.md#exposes).
- Risk: high, a full read deletes local entries that VNDB does not return. The deletion is limited to the range of ids of a valid page, in one transaction, and the 23 invariants are the answer.

## Scope
In, in order:
1. ADR 0027 and the amended documents (step 1).
2. The filter "id greater than", the refresh of the stored permissions, and the guard that lets no operation run during a logout (steps 2 and 3).
3. The table `list_sync`, the transactions of the synchronisation, the count of the label 0 (step 4).
4. The incremental read, the full read, the resume, the single run, the failures, and the removal of the deletion sweep (step 5).
5. The shared test code, the older unit tests moved to Koin, and the architecture test of `TEST-13` (step 6).
6. The module `:domain:vnlist` and the first startup reaction of the app (step 7).
7. The screen: count and time, banners, failure states, pull-to-refresh (step 8).
8. Four instrumented tests, three journeys, the closing (steps 9 and 10).

Out:
- The list itself, its cards, sorts and filters, and the banner of an expired session above it: lot L7.
- The edits of an entry, and what a run does while an edit is sent: lot L10.
- A synchronisation in the background, a watch of the connectivity, a preference for the frequency: not planned in any lot (`API-SYNC-7`).

## Modules touched
| Module | Change | Edges (all checked against `ARCH-DEP-1`) |
|---|---|---|
| `:support:vndbclient` | `IdAfterFilter` | none |
| `:data:session` | `refreshAccount`, `updateAccount`, `withoutOperations`, the change of `withToken`, the scope of the store as a definition | none |
| `:core:common` | `Clock.epochSecond()` and `Instant.formatTimeOrDateTime()` ([errata](errata.md), E3 and E11) | none |
| `:data:vnlist` | the record, the DAO, the synchronisation, the narrower Repository | none; it does not depend on `:data:session`: the token and the permission are parameters |
| `:domain:session` | `LogOutUseCase` and `LogInUseCase` run inside the guard | none |
| `:domain:vnlist` (new, pure JVM) | `SyncVnListUseCase`, `vnListDomainModule` | `:data:vnlist`, `:data:session`, `:core:logging`; for its tests `:core:network` |
| `:domain:designsystem` | `StatusBanner`, `AppIcon.Info` | none |
| `:domain:web` | `TOKEN_PAGE_URL`, moved from `:feature:login` | none |
| `:feature:login` | reads `TOKEN_PAGE_URL` from `:domain:web` | none |
| `:feature:vnlist` | the state, the ViewModel, the screen | adds `:data:vnlist`, `:domain:vnlist`, `:domain:web` |
| `:app` | the entity in `@Database`, the reaction, `appModule`, the instrumented tests | adds `:data:session`, `:domain:vnlist` |
| `:core:testing` (new, pure JVM) | the generic test doubles | `:core:common`, `:core:info`, `:core:logging` |
| `:core:uitesting` (new, Android) | the generic helpers of the instrumented tests | none |
| `:support:vndbtesting` (new, pure JVM) | `FakeVndbServer`, `liveVndbModule`, `requireToken` | `:core:testing`, `:support:vndbclient` |
| `:core:logging`, `:data:stats`, `:data:vncards`, `:data:vndetails`, `:feature:explore`, `:feature:search`, `:feature:settings` | their unit tests only | none in production |
| `build-logic` | `ModuleGraphRules`, the guard of the three test modules | not a module of the matrix |

The three test modules are reached by test configurations only, which `checkModuleGraph` enforces from step 6, and from step 9 for `:core:uitesting` ([errata](errata.md), E16). No library is added. Any other module or library: stop.

## Rules applied
- Synchronisation and API: `API-SYNC-1`, `API-SYNC-2`, `API-SYNC-3`, `API-SYNC-4`, `API-SYNC-5`, `API-SYNC-6`, `API-SYNC-7`, `API-SYNC-8`, `API-SYNC-9`, `API-CLI-2`, `API-CLI-4`, `API-CLI-13`, `API-PIT-22`, `API-PIT-23`, `API-PIT-25`, `API-PIT-28`. Step 1 amends `API-SYNC-2` to `API-SYNC-5` and `API-SYNC-7`. Owners: [sync](../../api/sync.md), [client rules](../../api/client-rules.md), [pitfalls](../../api/pitfalls.md).
- Data: `ARCH-DATA-1`, `ARCH-DATA-3`, `ARCH-DATA-4`, `ARCH-DATA-10`, `ARCH-DATA-12`, `ARCH-DATA-15`, `ARCH-DATA-16`. Step 1 amends `ARCH-DATA-1`. Owner: [data layer](../../architecture/data-layer.md).
- Modules: `ARCH-DEP-1`, `ARCH-DEP-3`, `ARCH-DEP-6`, `ARCH-DEP-7`, `ARCH-DEP-10`, `ARCH-MOD-4`, `ARCH-MOD-6`, `ARCH-MOD-8`, `ARCH-MOD-9`, `ARCH-MOD-10`, `ARCH-MOD-12`. Step 6 adds ARCH-DEP-11. Owners: [dependency rules](../../architecture/dependency-rules.md), [modules](../../architecture/modules.md).
- State: `ARCH-STATE-5`, `ARCH-STATE-6`, `ARCH-STATE-9`, `ARCH-STATE-10`, `ARCH-STATE-11`, `ARCH-STATE-12`, `ARCH-STATE-16`, `ARCH-STATE-17`, `ARCH-STATE-18`, `ARCH-STATE-19`, `ARCH-STATE-20`, `ARCH-STATE-21`, `ARCH-STATE-22`. Owner: [state and ViewModels](../../architecture/state-and-viewmodels.md).
- Product, UI and security: `PROD-2`, `PROD-3`, `PROD-5`, `PROD-7`, `UI-1`, `UI-6`, `UI-7`, `UI-8`, `UI-9`, `SEC-2`, `SEC-5`, `SEC-6`, `SEC-7`, `SEC-8`. Owners: [overview](../../product/overview.md), [UI principles](../../product/ui-principles.md), [security and privacy](../../architecture/security-and-privacy.md).
- Tests and quality: `TEST-3`, `TEST-7`, `TEST-8`, `TEST-10`, `TEST-11`, `TEST-12`, `TEST-13`, `QUAL-1`, `QUAL-2`, `QUAL-6`, `QUAL-7`, `QUAL-10`, `SPEC-14`. Owners: [testing](../../process/testing.md), [quality gates](../../architecture/quality-gates.md), [writing specs](../../process/writing-specs.md).

## Questions answered
| ID | Question | Answer (final) | Decided by |
|---|---|---|---|
| Q1 | How are the removed entries and the undated label changes found? | By a full read of the list, which replaces the deletion sweep | owner, 2026-12-23 |
| Q2 | When does the full read run? | When the last one is 24 hours old or more, and at every pull-to-refresh. The recent changes are shown first, then the full read goes on | owner, 2026-12-23 |
| Q3 | What happens to an interrupted first synchronisation? | It resumes after the last saved page. The saved entries can be used, and the screen says that the list is incomplete until the end | owner, 2026-12-23 |
| Q4 | What does a token without `listread` do? | The public part of the list is mirrored, and a banner says that the token lacks the permission and that only the public part is synchronised. Each synchronisation first calls `/authinfo` to refresh the stored permissions | owner, 2026-12-23 |
| Q5 | What does My VN list show until lot L7? | The number of entries and the time of the last synchronisation. The banners, the failures and the pull-to-refresh are permanent | owner, 2026-12-23 |
| Q6 | How is a failure shown when a list exists? | By a banner above the content, with the cause, the age of the data and "Retry". It stays until a synchronisation succeeds, for an automatic one as for a manual one | owner, 2026-12-23 |
| Q7 | Where is the use case? | In a new module, `:domain:vnlist` | owner, 2026-12-23 |
| Q8 | Which tests go beyond the JVM? | Instrumented Compose tests in the blocking CI job, and journeys. No Robolectric | owner, 2026-12-23 |
| Q9 | What protects a logout from the other operations? | A guard in `SessionRepository`: it blocks the new operations, cancels the running ones and waits for their end, then the data and the session are erased. A login to another account uses it too | owner, 2026-12-23, review of the pull request 190 |
| Q10 | What does the limited-access banner offer? | An info icon, and an action that opens the page of the tokens of VNDB in a custom tab | owner, 2026-12-23, review of the pull request 190 |
| Q11 | Which parameters go to the remote configuration? | `FRESH_SECONDS` and `FULL_READ_SECONDS`, in telemetry lot T5. They are constants until then | owner, 2026-12-23, review of the pull request 190 |
| Q12 | When do the unit tests written before `TEST-13` get their classes from Koin? | In a step of this lot, before the use case. A module for the shared test code is allowed | owner, 2026-12-23, review of the pull request 193 |
| Q13 | What enforces `TEST-13`? | A Konsist architecture test | owner, 2026-12-23, review of the pull request 193 |

### Architect decisions
The owner validates these by merging the pull request that holds this specification. Each is written as final in the other files.
| Decision | Value | Where |
|---|---|---|
| Order of a run | permissions, labels, recent changes, full read when it is due | [behaviour](behaviour.md#the-run) |
| Pages of the full read | by id after the last one, not by page number | [behaviour](behaviour.md#the-full-read) |
| Save of the incremental read | once, after its last page | `L5-I3` |
| Bookkeeping | one row in a new table `list_sync`; the schema version stays 1 | [contracts](contracts.md#3-the-synchronisation-record-and-the-dao-of-datavnlist) |
| Freshness | 5 minutes since the last success; any failure, unfinished read or changed permission makes the list due | [behaviour](behaviour.md#freshness) |
| One run | a call joins the run in progress; another account or `clearList()` cancels it | [behaviour](behaviour.md#one-run-at-a-time) |
| End of the guard | an operation asked during the guard waits, then reads the stored session: a login is followed by its synchronisation, a logout gives `NotConnected` | [behaviour](behaviour.md#the-guard-of-the-logout) |
| Failure | in memory, four values; a rejected token belongs to the session | [behaviour](behaviour.md#data-and-api) |
| Public surface of `VnListRepository` | six members; the fetch and save primitives are not public any more | [contracts](contracts.md#4-the-repository-of-datavnlist) |
| Host of the automatic triggers | one reaction of `AppViewModel` on the session, whose effect only launches the run | [contracts](contracts.md#7-the-startup-reaction-in-app) |
| Pull indicator | for the refresh of the user only, at least 500 ms | [behaviour](behaviour.md#the-refresh-of-the-user) |
| Count of the label 0 | the entries whose only label, if any, is 7, as VNDB counts | `L5-I16` |
| Shared test code | two modules, `:core:testing` (generic) and `:support:vndbtesting` (VNDB) | [contracts](contracts.md#10-the-shared-test-code-step-6) |
| Classes that the architecture test covers | every class of a constructor definition, every class named as a Repository, DataSource, use case or ViewModel, and `VndbApi` | [contracts](contracts.md#10-the-shared-test-code-step-6) |
| Scope of the session store | a definition with a qualifier, which a test replaces | [contracts](contracts.md#10-the-shared-test-code-step-6) |

## Reading order
| Order | File | Read when |
|---|---|---|
| 1 | [README.md](README.md) | always |
| 2 | [contracts.md](contracts.md) | always |
| 3 | [behaviour.md](behaviour.md) | always |
| 4 | [steps.md](steps.md) | always |
| 5 | [tests.md](tests.md) | always |
| 6 | [references.md](references.md) | only when a step or a criterion cites it |
| 7 | [errata.md](errata.md) | before correcting a document, and at the end of the lot |

## Known risks
- A full read weighs 339 KB for 527 entries, 17 times a sweep, at each pull. The owner accepts it (Q1, Q2): 95 KB travel with gzip, and the list becomes exact.
- A list of 5,000 entries needs 53 requests: 10 at once, then one per 1.6 s, 69 s in all. The recent entries are shown after the first page, and the rest arrives in the background of the screen.
- The start of the app now waits for the first value of the session, read from an encrypted file. M1 measures it. The network is never part of the wait.
- The guard of the logout covers the operations that go through `SessionRepository.withToken`, and no other. An operation of a later lot that writes data of the account runs inside `withToken`.
- The table is added without a new schema version: an earlier development build crashes at its first read until its data is cleared. Pull request 3 says it.
- The pull gesture of an instrumented test depends on the density and the size of the emulator. If it fails on one API level only, the distance is changed in the test, not the screen.
- The architecture test of `TEST-13` reads names in the source. It does not see a class that is created through an alias, nor a class that a definition creates in a lambda and whose name has none of the four suffixes. The reviews check the rest.

## Stop conditions
Stop and ask the owner if: a step needs a library or a module that this document does not list; the contract test shows that the filter `>` or the order by id changed; a test shows a local entry deleted that VNDB still returns; the token appears in a log, a report or a screenshot; a write request is sent; a rule of `AGENTS.md` blocks a step; a measurement exceeds its alert level; the only attached device is a physical phone.

## Open points
- Confirm at implementation: the emulator command `adb -s emulator-5554 emu network speed gsm` slows the first synchronisation enough to stop the app during it, for the state of the journey `sync_first`. Rule: use it, then set the speed back to `full`. Fallback: a temporary `delay(5_000)` before each page of the full read, on a local build that is not committed.
- Deferred to T5: the flags of `FRESH_SECONDS` and `FULL_READ_SECONDS`, see [telemetry lot 5](../../telemetry/lot-5.md#open-points). Until then: the two constants apply.
- Deferred to L7: the list, and the banner of an expired session above it. Until then: a connected user sees the number of entries and the time, and an expired session shows `TokenRejected` without the list.
- Deferred to L10: a run that reads an entry while an edit of it is being sent, and an edit that a logout cancels after it was sent, which VNDB can still apply. Until then: the app sends no edit.
- Deferred to L16: the accessibility review of the banners and of the pull gesture, and the announcement of a new failure. Until then: the title and the message of a banner are plain texts, and "Retry" is a button.
