# ADR 0011: Offline-first one-way sync, no local-only data, hard delete, online-only edits, no priority notion

Purpose: record how the user's list is mirrored locally, why edits are online only, and why the local database holds nothing that VNDB does not hold.
Status: Accepted
Date: 2026-12-14

## Context
- The user's list lives on VNDB. The app must show it without a network, and must stay correct when the list changes on the website.
- The API has no `lastmod` filter, no way to ask for deletions, and no change feed. `/ulist` can be sorted by `lastmod`, and a request is limited to 100 results.
- The project owner does not want a local queue of edits, local-only fields or a conflict resolution layer.
- VNDB has no notion of priority: the labels Wishlist-High, Wishlist-Medium and Wishlist-Low of the test account are ordinary custom labels, and the app treats them like any other label.

## Decision
Status: Decided.
- Offline-first with one-way synchronisation, VNDB to local. No column and no table holds data that the VNDB account does not hold: no local priority, no local note, no local flag (`ARCH-DATA-1`, `PROD-1`, `PROD-2`).
- Remote entries that disappear are physically deleted locally. There is no tombstone. Label counters are computed from local rows (`ARCH-DATA-12`).
- Edits are online only, with no queue: a direct `PATCH` or `DELETE` then the local update. Edit controls are disabled offline and in read-only mode (`PROD-3`, F5).
- Sync triggers: return to foreground (after at least 5 minutes), pull-to-refresh and after login. No WorkManager and no background sync (F4).
- "My VN list" sorts and filters are 100 % local, in SQL, with eight sorts. The server is used only for Search and the rankings.
- Cache lifetimes: VN details 24 hours, characters 24 hours, releases 24 to 72 hours (fixed at lot L9), rankings 72 hours, `/stats` 72 hours, labels refreshed at every sync. Each cached screen has a targeted pull-to-refresh.

Status: Recommended (algorithms, to prototype at lot L5).
- F1 first sync: `GET /authinfo`, `GET /ulist_labels`, then `POST /ulist` in pages of 100 sorted by `id`.
- F2 incremental sync: `POST /ulist` sorted by `lastmod` descending, stopping at the first entry whose `lastmod` is strictly lower than the highest known one.
- F3 deletion sweep: `fields=id,lastmod`, at every manual refresh, otherwise at most once per 24 hours.
- Details of the algorithms and edge cases are in [sync](../api/sync.md) and [list editing](../api/list-editing.md).

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| Two-way sync with a local edit queue | The owner decided on online-only edits, with no queue (F5) |
| Local-only data (notes, a local priority, local flags) | The owner decided that nothing exists locally that the account does not hold (`ARCH-DATA-1`) |
| Tombstones for deleted entries | The owner decided on physical deletion (`ARCH-DATA-12`); the sweep finds disappearances |
| A non-strict stop (`<=`) on `lastmod` | Two entries can share a `lastmod`; a strict stop reads them again and misses none |
| Full list download at every refresh | 8 requests and 331 KB for a 527-entry list, where an incremental request is 1 request and about 61 KB |
| WorkManager background sync | Decided: no background sync (F4) |
| Server-side sort and filter of "My VN list" | `/ulist` cannot sort by length, status or a priority (`Invalid 'sort' member`), and a local database makes it work offline |
| Using the API's label counts | They over-count by 1 or 2: entries whose VN was deleted are not returned |

## Consequences
- The app never has data the user cannot see on the website. Logout can erase the token and the list database and keep the preferences (`SEC-6`).
- A user who is offline can read and filter the list, but not edit it.
- A deletion on the website is detected only by the sweep. Between sweeps a deleted entry can stay visible. The sweep frequency (24 hours, or at a manual refresh) is the trade-off.
- Local sorting is possible for length, status and vote. Length uses `length_minutes` when present and `length` otherwise, because `length_minutes` was missing for 61 % of the test list.
- A label counter shown in the app can differ by 1 or 2 from the number on the website.
- The API rate limit (200 requests per 5 minutes) is far from reached: 277 requests in the whole probe were 105 per 5 minutes at the peak, and 0 answers were HTTP 429.

## Evidence summary
Measured with the test account, PC to API, 2026-12-10 (a 527-entry list). These are not device benchmarks.
- First sync: 8 requests, 331 KB uncompressed (61 to 69 KB per page), about 0.8 s in total.
- Incremental sync: 1 request, about 61 KB, about 90 ms.
- Deletion sweep with `fields=id,lastmod`: 6 requests, 19 KB, 467 ms.
- Bundled SQLite synchronised 3,000 entries in 255.9 ms on an API 26 emulator and 278 to 332 ms on API 36 (emulator, indicative).
- No `lastmod` filter exists. `/ulist` rejects a sort by length, status or a priority.
- The API counts per label over-counted by 1 or 2 against the local rows. The count of entries with no label differed unexplained (22 against 9 rows): see [pitfalls](../api/pitfalls.md).
- No write call was made during the analysis. The `PATCH` and `DELETE` semantics are taken from the VNDB documentation only.

## Open points
- Prototypes at lot L5: strict stop on `lastmod`, deletion sweep, resume after an interruption, and whether a label-only change updates `lastmod`.
- The unexplained label count difference (22 against 9): to investigate at lot L5.
- Behaviour on a 401 during a session (token revoked): lot L4.
- The write semantics, which are verified by the list-editing lot (L10) on the test account only.
- The releases cache lifetime (24 to 72 hours): lot L9.
