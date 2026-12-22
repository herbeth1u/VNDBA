# Synchronisation of the user's list

Purpose: specify the algorithms that mirror the VNDB list into the local database: first sync, incremental sync, deletion sweep, triggers, edge cases and costs.
Status: draft for 5.0.0, last reviewed 2026-12-14

Evidence: see "How to read the evidence" in [overview](overview.md). Sizes and times are `Live`, 2026-12-10, PC to API, an account with 527 entries. The algorithms are Recommended and are prototyped in lot L5. The storage side is in [data layer](../architecture/data-layer.md).

## Rules
| ID | Rule | Status |
|---|---|---|
| API-SYNC-1 | Synchronisation is one-way, from VNDB to the local database (`ARCH-DATA-1`). It never writes to VNDB. Edits are a separate, online-only path ([list editing](list-editing.md)). | Decided |
| API-SYNC-2 | The first synchronisation reads `GET /authinfo`, `GET /ulist_labels?fields=count`, then `POST /ulist` in pages of 100 sorted by `id`. | Measured; Recommended |
| API-SYNC-3 | The incremental synchronisation reads `POST /ulist` sorted by `lastmod` descending and stops at the first entry whose `lastmod` is strictly lower than the highest `lastmod` already known. | Measured; Recommended |
| API-SYNC-4 | Removals are found by a deletion sweep: `POST /ulist` with `fields=id,lastmod`, compared with the local id set. An entry that disappeared remotely is deleted locally (hard delete, no tombstone, `ARCH-DATA-12`). | Measured; Decided (hard delete) |
| API-SYNC-5 | The deletion sweep runs at every manual refresh, and otherwise at most once per 24 hours. | Recommended |
| API-SYNC-6 | The labels are read at every synchronisation. Displayed label counters are computed from the local rows, not taken from the API. | Decided |
| API-SYNC-7 | Triggers: return to the foreground after at least 5 minutes, pull-to-refresh, and after login. There is no WorkManager and no background synchronisation. | Recommended |
| API-SYNC-8 | The local database has no column that VNDB does not hold: there is no local priority, no local note, no local flag (`ARCH-DATA-1`). | Decided |
| API-SYNC-9 | A synchronisation never blocks startup. The UI reads the local database whatever the state of the synchronisation. | Decided |

## Requests
`<LIST_CARD>` is the field set of [field sets](field-sets.md). `N` is the page number. All are authenticated with the token. `user` is omitted because the token identifies the user.

| Step | Request |
|---|---|
| Profile and permissions | `GET /authinfo` |
| Labels | `GET /ulist_labels?fields=count` |
| First sync page | `POST /ulist` `{"fields":"<LIST_CARD>","results":100,"page":N,"sort":"id"}` |
| Incremental page | `POST /ulist` `{"fields":"<LIST_CARD>","results":100,"page":N,"sort":"lastmod","reverse":true}` |
| Deletion sweep page | `POST /ulist` `{"fields":"id,lastmod","results":100,"page":N,"sort":"id"}` |

## First synchronisation
1. `GET /authinfo`: validate the token and store the permissions (lot L4).
2. `GET /ulist_labels?fields=count`: store the labels (id, name, privacy).
3. `POST /ulist` page 1, then the next pages while `more` is true. Upsert each entry (the VN card values, the entry values and its label links) as the page arrives.
4. Record the highest `lastmod` seen and the time of the synchronisation.

Measured cost for 527 entries: 8 requests (1 + 1 + 6 pages), 331 KB uncompressed (61 to 69 KB per page), about 95 KB on the wire with gzip, 780 ms of request time for the 6 pages, about 0.8 to 0.9 s in all. The number of list pages is the number of entries divided by 100, rounded up.

## Incremental synchronisation
1. Request page 1 sorted by `lastmod` descending.
2. Walk the entries in order. Upsert every entry whose `lastmod` is greater than or equal to the highest `lastmod` already known. Stop at the first entry whose `lastmod` is strictly lower.
3. If the whole page was newer or equal, request the next page and continue. Otherwise the synchronisation is complete.
4. Update the highest known `lastmod`.

- Why strict: `lastmod` is an integer unix timestamp (VNDB docs), so several entries can share one value. Stopping at "lower than" and not at "lower or equal" keeps an entry that has the same timestamp as the highest one and was not yet seen.
- There is no `lastmod`, `added` or `vote` filter, so a page is always fetched in full.
- Measured: the common case is 1 request, about 61 KB, about 90 ms (the card page median is 89 ms). The sort order by `lastmod` descending was verified.

## Deletion sweep
1. Request `fields=id,lastmod`, sorted by `id`, pages of 100, while `more` is true.
2. Collect the remote id set.
3. Delete locally every entry whose id is not in the remote set. Delete its label links with it.

Measured: 6 requests, 19 KB (3.5 KB per page), 467 ms for 527 entries; about 1 request per 100 entries.

Why a sweep: a removal made by the user elsewhere is not visible in `lastmod` ordering. An entry whose VN was deleted from the VNDB database is silently absent from `/ulist` and looks like a removal: it is deleted locally too, and this is accepted.

## Edge cases
| Case | Rule |
|---|---|
| Labels that changed or disappeared | Labels are replaced from `GET /ulist_labels` at every synchronisation. The label links of an upserted entry are replaced by the labels of the received entry. Recommended |
| Private labels | They come back only with the token and the `listread` permission. A token without `listread` is accepted at login (lot L4); what the synchronisation does without it is lot L5 |
| Entry with no label | Valid: the entry is shown as "No label" |
| Entry with no vote, no notes, a null image or a null `released` | Valid, see [pitfalls](pitfalls.md). The local columns are nullable |
| An edit made in the app | The edit goes to VNDB first, then the local row is updated (`PROD-3`). The next incremental sync sees the same entry with a newer `lastmod` and upserts it again, which is harmless |
| Offline | No synchronisation is attempted. The UI shows the local data with a stale-data message (lot L5) |
| A `401` during a session | The session becomes expired through `SessionRepository.withToken`, the local data is kept, and the user logs in again (lot L4, [ADR 0025](../decisions/0025-session-token-storage-and-logout.md)) |
| A `429` | See [client rules](client-rules.md), `API-CLI-4` |
| Logout | Erases the token, the list database and the details cache, and keeps the preferences (`SEC-6`) |

## Costs of the three algorithms
| Algorithm | Requests | Size | Time |
|---|---|---|---|
| First sync, 527 entries | 8 | 331 KB | about 0.8 s |
| Incremental, usual case | 1 | about 61 KB | about 90 ms |
| Deletion sweep, 527 entries | 6 | 19 KB | 467 ms |
These are request times from a PC without throttling. The 200-requests-per-5-minutes budget is in [client rules](client-rules.md).

## Open points
- Lot L5 prototypes: the strict stop on `lastmod`, the deletion sweep, and the resume after an interruption.
- What happens when the list changes while pages are being read (an entry moving between pages): not tested.
- Whether a change of labels alone updates the `lastmod` of the entry: not verified. If it does not, a label change made elsewhere would be missed by the incremental sync until the next full read. To test in lot L5.
- How an interrupted first synchronisation is marked and resumed (a partial mirror must not look complete): lot L5.
- The `SyncState` type, the distinct error states and the stale-data message: lot L5.
- Whether the sustained client rate of `API-CLI-2` lets the first synchronisation go faster than one request every 1.5 seconds (the bucket capacity): lot L2.
- The first-run screens for a user who is not logged in: lots L4 and L7.
