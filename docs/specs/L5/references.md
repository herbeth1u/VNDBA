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

## Sources
- VNDB API documentation: https://api.vndb.org/kana
- VNDB source code (`lib/VNWeb/ULists/JS.pm`, `lib/VNWeb/ULists/Lib.pm`, `lib/VNWeb/User/Edit.pm`, commit 6b6893dd, read on 2026-12-23): https://code.blicky.net/yorhel/vndb
