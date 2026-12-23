# Synchronisation of the user's list

Purpose: specify how the VNDB list is mirrored into the local database: requests, algorithm, triggers, edge cases and costs.
Status: draft for 5.0.0, last reviewed 2026-12-23

Evidence: see "How to read the evidence" in [overview](overview.md). Sizes and times are `Live`, 2026-12-23, PC to API, an account with 527 entries. The algorithm is decided by [ADR 0027](../decisions/0027-list-synchronisation-by-a-full-read.md) and specified by [lot L5](../specs/L5/README.md). The storage side is in [data layer](../architecture/data-layer.md).

## Rules
| ID | Rule | Status |
|---|---|---|
| API-SYNC-1 | Synchronisation is one-way, from VNDB to the local database (`ARCH-DATA-1`). It never writes to VNDB. Edits are a separate, online-only path ([list editing](list-editing.md)). | Decided |
| API-SYNC-2 | The first synchronisation reads `GET /authinfo`, `GET /ulist_labels?fields=count`, one page of `POST /ulist` sorted by `lastmod` descending, then the whole list by ascending `id`, in pages of 100, each page after the last id of the one before. It resumes after an interruption, and the list is shown as incomplete until it ends. | Decided (ADR 0027) |
| API-SYNC-3 | The incremental synchronisation reads `POST /ulist` sorted by `lastmod` descending and stops at the first entry whose `lastmod` is strictly lower than the highest `lastmod` already known. The entries and the new highest `lastmod` are saved together, after the last page. | Decided (ADR 0027) |
| API-SYNC-4 | Removals are found by a full read of the list by ascending `id`: a local entry whose id is inside the range of a page and not in the page is deleted (hard delete, no tombstone, `ARCH-DATA-12`). | Decided (ADR 0027) |
| API-SYNC-5 | The full read runs at every manual refresh, and otherwise when the last one started 24 hours ago or more. | Decided (ADR 0027) |
| API-SYNC-6 | The labels are read at every synchronisation. Displayed label counters are computed from the local rows, not taken from the API. | Decided |
| API-SYNC-7 | Triggers: start of the app, login, return to the foreground, when the last success is 5 minutes old or more; and pull-to-refresh, always. There is no WorkManager and no background synchronisation. | Decided (ADR 0027) |
| API-SYNC-8 | The local database has no column that VNDB does not hold: there is no local priority, no local note, no local flag (`ARCH-DATA-1`). | Decided |
| API-SYNC-9 | A synchronisation never blocks startup. The UI reads the local database whatever the state of the synchronisation. | Decided |

## Requests
`<LIST_CARD>` is the field set of [field sets](field-sets.md). `N` is the page number. All are authenticated with the token. `user` is omitted because the token identifies the user.

| Order | Request | When |
|---|---|---|
| 1 | `GET /authinfo` | Every synchronisation that is not skipped because the list is fresh |
| 2 | `GET /ulist_labels?fields=count` | The same |
| 3 | `POST /ulist` `{"fields":"<LIST_CARD>","results":100,"page":N,"sort":"lastmod","reverse":true}` | The same |
| 4 | `POST /ulist` `{"fields":"<LIST_CARD>","results":100,"page":1,"sort":"id"}`, with no filter for the first page, then with `"filters":["id",">","v<last id>"]` | When the full read is due |

## Algorithm
The exact algorithm, with its bounds and its failures, is in the [behaviour of lot L5](../specs/L5/behaviour.md#specification). In short:
1. Refresh the stored permissions, then replace the labels.
2. Incremental read: collect the entries from the newest `lastmod`, and stop at the first one strictly lower than the highest known. Save them with the new highest `lastmod` in one transaction. Without a known `lastmod`, one page is read.
3. Full read, when it is due: read the list by ascending `id`. Each page is saved in one transaction, which also deletes the local entries of its range of ids that it does not hold, and records the last id, so that an interrupted read resumes there.
4. Record the time of the success. Until the first one, the list is incomplete and is shown as such.

- Why strict: `lastmod` is an integer unix timestamp, so two entries can share one value. An entry equal to the highest one may not have been seen yet.
- Why one save at the end of the incremental read: the pages go from new to old, so an interruption after a partial save would hide the older changes.
- Why a full read: neither a removal nor every label change moves `lastmod` (`API-PIT-38`). An entry whose VN was deleted from VNDB is absent from `/ulist` and looks like a removal: it is deleted locally too, and this is accepted.

## Edge cases
| Case | Rule |
|---|---|
| Labels that changed or disappeared | Labels are replaced from `GET /ulist_labels` at every synchronisation. The label links of an upserted entry are replaced by the labels of the received entry. Recommended |
| Private labels | They come back only with the token and the `listread` permission. A token without `listread` mirrors the public part of the list, and a banner says it (lot L5) |
| Entry with no label | Valid: the entry is shown as "No label" |
| Entry with no vote, no notes, a null image or a null `released` | Valid, see [pitfalls](pitfalls.md). The local columns are nullable |
| An edit made in the app | The edit goes to VNDB first, then the local row is updated (`PROD-3`). The next incremental sync sees the same entry with a newer `lastmod` and upserts it again, which is harmless |
| Offline | The synchronisation fails at once. The UI shows the local data, with a banner that stays until a synchronisation succeeds (lot L5) |
| A `401` during a session | The session becomes expired through `SessionRepository.withToken`, the local data is kept, and the user logs in again (lot L4, [ADR 0025](../decisions/0025-session-token-storage-and-logout.md)) |
| A `429` | See [client rules](client-rules.md), `API-CLI-4` |
| Logout | Erases the token, the list database and the details cache, and keeps the preferences (`SEC-6`) |

## Costs
| Synchronisation of 527 entries | Requests | Size |
|---|---|---|
| First synchronisation, or pull-to-refresh | 9 | 408 KB |
| Automatic, without a full read | 3 | 69 KB |

Sizes are uncompressed. The full read alone is 6 requests, 339 KB and 1,331 ms; one incremental page is 66 KB and 244 ms (one run, PC to API). The number of pages of a full read is the number of entries divided by 100, rounded up, with a minimum of one. The 200-requests-per-5-minutes budget is in [client rules](client-rules.md).

## Open points
- Whether the sustained client rate of `API-CLI-2` lets the first synchronisation go faster than one request every 1.5 seconds (the bucket capacity): lot L2.
- The first-run screens for a user who is not logged in: lots L4 and L7.
