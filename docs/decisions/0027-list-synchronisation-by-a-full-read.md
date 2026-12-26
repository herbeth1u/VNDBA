# ADR 0027: The list is synchronised by an incremental read and a full read by id, which replaces the deletion sweep

Purpose: record how the VNDB list is mirrored into the local database, when, what the user sees of it, and how a logout stops the operations in progress.
Status: Accepted. Amends [0011](0011-offline-first-one-way-sync.md) and [0025](0025-session-token-storage-and-logout.md). Amended by [0032](0032-telemetry-in-one-lot.md)
Date: 2026-12-23

## Context
- [ADR 0011](0011-offline-first-one-way-sync.md) decided a one-way synchronisation and left its algorithms as recommendations, to prototype at lot L5: a first synchronisation (F1), an incremental read by `lastmod` (F2) and a deletion sweep of `id,lastmod` (F3).
- `lastmod` does not follow every change. The source code of VNDB shows that adding a label from the page of a VN, and deleting a label, leave it unchanged (`API-PIT-38`). Neither the incremental read nor the sweep can see such a change.
- The permissions of a token can be edited on VNDB, so the ones stored at login can become wrong. [ADR 0025](0025-session-token-storage-and-logout.md) left open what the synchronisation does for a token without `listread`, and whether it calls `/authinfo` again.
- A full read deletes the local entries that VNDB does not return. A partial or invalid answer must never delete more than it proves.
- The first download can be interrupted. A partial list must never look complete.
- A logout erases the list. An operation still in progress could write the data of the account again after that.
- [ADR 0020](0020-startup-reactions-in-the-app-view-model.md) hosts the startup reactions in `AppViewModel`, and none existed yet. `PROD-7` and `API-SYNC-9` forbid waiting for the network at startup.
- The specification is in [lot L5](../specs/L5/README.md).

## Decision
Status: Decided by the project owner on 2026-12-23 (questions Q1 to Q11 of lot L5). The other decisions of this section are the architect decisions of the specification, which the owner validated by merging it.

**The reads (Q1, Q2).**
- A full read of the list replaces the deletion sweep. It finds the removed entries and the changes that VNDB does not date (`API-SYNC-4`).
- It runs at every pull-to-refresh, and otherwise when the last one started 24 hours ago or more (`API-SYNC-5`).
- A run does, in this order: the permissions, the labels, the recent changes, then the full read when it is due. The recent changes are shown before the full read ends.
- The incremental read is saved once, after its last page, with the new highest `lastmod` (`API-SYNC-3`).
- The full read goes by ascending `id`, and each page starts after the last id of the one before, not at a page number. A page deletes local entries only inside its own range of ids, in one transaction. A page that is empty while more follow, or whose ids do not increase, is refused and changes nothing.

**The first synchronisation (Q3).** It resumes after the last saved page (`API-SYNC-2`). The saved entries can be used, and the screen says that the list is incomplete until the end.

**The permissions (Q4).** Each synchronisation first calls `/authinfo` and stores the permissions again. Without `listread`, the public part of the list is mirrored, and a banner says so. A change of `listread` causes a full read from the start.

**The bookkeeping.** One row in a new table, `list_sync`, holds the account, the highest `lastmod`, the progress of the full read and the time of the last success. It is written in the transaction of the rows it describes. It is not data of the account (`ARCH-DATA-1`). The version of the schema stays 1 (`ARCH-DATA-10`).

**The triggers (`API-SYNC-7`).**
- A start of the app, a login and a return to the foreground synchronise the list when it is not fresh. Fresh means a success less than 5 minutes old, with no failure since, no full read in progress and the same permission. A pull always synchronises.
- One reaction of `AppViewModel` on the session hosts the automatic triggers. It is the first startup reaction. Its effect only launches the run, so the start never waits for the network.
- One run exists at a time. A call joins the run in progress; a call for another account, or the erasure of the list, cancels it.
- `FRESH_SECONDS` (300) and `FULL_READ_SECONDS` (86,400) go to the remote configuration in telemetry lot T5 (Q11). They are constants until then.

**The code (Q7).** `SyncVnListUseCase` is in a new pure JVM module, `:domain:vnlist`. `VnListRepository` exposes six members; its fetch and save primitives are no longer public.

**The screen (Q5, Q6, Q10).**
- Until lot L7, My VN list shows the number of entries and the time of the last synchronisation. The banners, the failure states and the pull-to-refresh are permanent.
- A failure is a banner above the content, with its cause, the age of the data and "Retry". It stays until a synchronisation succeeds, whether the run was automatic or manual. It is held in memory. A rejected token belongs to the session and is not a failure of the synchronisation.
- The limited-access banner has an info icon, and an action that opens the page of the tokens of VNDB in a custom tab (`SEC-12`).
- The pull indicator is shown for a refresh of the user only, for at least 500 ms.
- The local count of the label 0 is the number of entries whose only label, if any, is 7, as VNDB counts it (`API-PIT-23`).

**The guard of the logout (Q9).** `SessionRepository.withoutOperations` blocks the new operations, cancels the running ones and waits for their end. The steps of a logout run inside it, and so do those of a login to another account. An operation is a block of `withToken`. One that is asked for during the guard waits, then reads the stored session: a login is followed by its synchronisation, a logout gives `NotConnected`.

**The tests (Q8).** Beyond the JVM: instrumented Compose tests in the blocking CI job (`QUAL-10`), and journeys. No Robolectric (`TEST-6`).

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| A deletion sweep of `id,lastmod` (F3 of ADR 0011) | Rejected by the owner (Q1): 0.5 s and 320 KB less, but it cannot see a label change that leaves `lastmod` unchanged |
| A sweep, plus a weekly full read | Two algorithms and two bounds for the same result |
| Pages by number for the full read | An entry removed during the read moves the next ones: one is never read, then deleted locally |
| Saving each page of the incremental read as it arrives | The pages go from new to old: an interruption would hide the older changes for ever |
| The highest `lastmod` of the table as the known maximum | A partial first synchronisation, or an edit of lot L10, would move it over changes that were not read |
| The bookkeeping in DataStore | It could not be written in the transaction of the rows |
| WorkManager, or a synchronisation at each return of the connection | Excluded by `API-SYNC-7` |
| A snackbar for a failure | Rejected by the owner (Q6): it goes away while the data stays old |
| The use case in `:domain:session` or in `:app` | Rejected by the owner (Q7) |
| Robolectric | Rejected by the owner (Q8): the instrumented tests run in CI |

## Consequences
- After a pull, the local list is exactly the list of VNDB, labels included. Between two full reads, a removed entry or an undated label change can stay visible.
- A pull costs 9 requests and 408 KB for 527 entries, against 3 requests and 69 KB for an automatic synchronisation without a full read. The owner accepts it.
- A list of 5,000 entries needs 53 requests: 10 at once, then one per 1.6 s, 69 s in all (arithmetic). The recent entries are there after the first page.
- The start of the app now waits for the first value of the session, read from an encrypted file. Lot L5 measures it.
- The guard covers the operations that go through `withToken`, and no other. A later lot that writes data of the account does it inside `withToken`.
- An earlier development build fails at its first read of the database until its data is cleared, because the schema changes and its version does not.
- This record amends ADR 0011: the full read replaces F3, F1 and F2 are completed and decided, and the start of the app is a trigger. The rest of ADR 0011 stands.
- This record amends ADR 0025: the first startup reaction is added, `/authinfo` is called at each synchronisation, and the guard surrounds the steps of a logout and of a login to another account. Its order of the steps stands.
- Rules changed with this record: `API-SYNC-2` to `API-SYNC-5`, `API-SYNC-7` and `ARCH-DATA-1` are amended, `API-PIT-23`, `API-PIT-25` and `API-PIT-28` are completed, and `API-PIT-38` and `API-PIT-39` are created.
- Documents changed with this record: [sync](../api/sync.md), [pitfalls](../api/pitfalls.md), [client rules](../api/client-rules.md), [field sets](../api/field-sets.md), [filters and sorting](../api/filters-and-sorting.md), [fixtures and tests](../api/fixtures-and-tests.md), [data layer](../architecture/data-layer.md), [modules](../architecture/modules.md), [navigation and screens](../product/navigation-and-screens.md), [UI principles](../product/ui-principles.md), [lots](../process/lots.md), [roadmap](../roadmap.md).

## Evidence summary
The prototype was a throwaway script on 2026-12-23: read-only, one run, PC to API, a list of 527 entries, uncompressed sizes. These are not device benchmarks. Details: [references of lot L5](../specs/L5/references.md#prototypes-and-measurements).
- Measured: the full read by id took 6 requests, 338.8 KB and 1,331 ms; the sweep 6 requests, 19.3 KB and 861 ms; one incremental page 65.8 KB and 244 ms.
- Measured: the strict stop on `lastmod` found every change for 0, 1, 50, 99, 100, 101 and 250 simulated changes, in 1, 1, 1, 2, 2, 2 and 3 pages.
- Measured: the pages that follow the last id return the same 527 ids as the pages by number, strictly increasing. The filter refuses `v0` with a 400.
- Measured, and read in the source code of VNDB: the label 0 counts the entries with no label or with 7 only, 9 + 13 = 22. This explains the difference that ADR 0011 left open.
- Read in the source code of VNDB (2026-12-23): which changes move `lastmod`, the answer to a token without `listread` (200 with the public entries only), and the page that edits the permissions of a token.
- Not tested live: a list that changes during a read, a token without `listread`, a list above 527 entries, and two entries that share a `lastmod` (the 527 values were distinct). The JVM tests that lot L5 plans cover them against a fake VNDB, except the size.

## Open points
- What does the banner of an expired session show above the list? Lot L7.
- What does a run do with an entry whose edit is being sent, and what happens to an edit that a logout cancels after it was sent? Lot L10.
- Which remote keys and bounds do the two ages of the synchronisation get? Telemetry lot T5.
- Are the banners and the pull gesture accessible, and is a new failure announced? Lot L16.
