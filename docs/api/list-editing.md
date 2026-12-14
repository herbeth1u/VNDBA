# List editing

Purpose: document what the API says about editing the user's list, what is not verified yet, and the rules that apply before lot L10 delivers editing.
Status: draft for 5.0.0, last reviewed 2026-12-14

Evidence: everything on this page about `PATCH` and `DELETE` comes from the VNDB documentation (read on 2026-12-10). **No write call was made during the analysis: none of this behaviour was run live.** Lot L10 must verify it on the test account. The product rules of the panel are in [navigation and screens](../product/navigation-and-screens.md).

## Rules
| ID | Rule | Status |
|---|---|---|
| API-EDIT-1 | Editing is online only. An edit is a direct `PATCH` or `DELETE`, then the local copy is updated. There is no queue and no local-only change (`PROD-3`, `ARCH-DATA-1`). | Decided |
| API-EDIT-2 | Editing needs the `listwrite` permission. When it is missing, or when the app is offline, every edit control is disabled and the panel is read-only. | Decided (online only); Recommended (read-only mode) |
| API-EDIT-3 | The virtual labels 0 ("No label") and 7 ("Voted") are never offered for editing. | Decided |
| API-EDIT-4 | Tests that write to VNDB exist only in lot L10, run on the test account, outside CI, restore the original state, delete only what they created and never empty the account (`SEC-7`). | Decided |
| API-EDIT-5 | The test token is supplied by the `VNDB_TOKEN` environment variable only, and is never printed (`SEC-8`). | Decided |
| API-EDIT-6 | The vote sent is the integer of the API, from 10 to 100. A decimal vote shown to the user, for example 8.7, is the integer 87. | VNDB docs (bounds); derived (the mapping) |

## `PATCH /ulist/<id>`: add or update a VN in the list
Needs `listwrite`. `<id>` is the VN id (`v17`). The JSON body accepts these members. All are optional and a missing member is not modified. A `null` unsets a field, except for `labels`.

| Member | Type | Meaning |
|---|---|---|
| `vote` | Integer from 10 to 100 | The vote. `null` removes it |
| `notes` | String | The notes. `null` removes them |
| `started`, `finished` | Date | Start and finish dates, `YYYY-MM-DD`. The panel of 5.0.0 does not edit them |
| `labels` | Array of label ids | Overwrites all existing labels of the VN |
| `labels_set` | Array of label ids | Adds these labels, existing labels are unaffected |
| `labels_unset` | Array of label ids | Removes these labels |

Example from the documentation, translated to the app's data: remove "Playing", add "Finished" and vote 6.0: `{"labels_unset":[1],"labels_set":[2],"vote":60}`.

What the documentation warns about:
- The call always adds the VN to the user's list if it is not already there. This includes a call that only removes a vote (`{"vote":null}`). Use `DELETE` to remove a VN.
- The virtual labels 0 and 7 cannot be set. The "Voted" label is added and removed automatically according to `vote`.
- The API does not verify label ids: it stores ids of labels that do not exist. They are not displayed and not returned by `/ulist`, but they may appear if a label with that id is created later. The documentation calls it a bug and says not to rely on it. The app only sends ids that it read from `/ulist_labels`.
- The website unsets the other labels of Playing, Finished, Stalled and Dropped when one of them is selected. The API does not enforce this: all of them can be set together. Whether the app enforces the exclusivity like the website is a lot L10 question.
- The documentation gives `204 No Content` as the successful response of `PATCH` and `DELETE`.

## `DELETE /ulist/<id>`: remove a VN from the list
Needs `listwrite`. Returns success even if the VN is not in the list. It also removes the releases of that VN from the list.

## `PATCH /rlist/<id>` and `DELETE /rlist/<id>`: the release list
- `PATCH` adds or updates a release (`status`: 0 Unknown, 1 Pending, 2 Obtained, 3 On loan, 4 Deleted; defaults to 0) and also adds all the VNs linked to the release to the VN list if they are not there.
- `DELETE` removes a release and returns success even if it is not there. It does not remove the VNs.
- No screen of 5.0.0 edits the release list. These calls are documented here only so that nobody is surprised by their side effects.

## The "Edit your lists" panel and the API
| Control | Request |
|---|---|
| Notes | `PATCH` with `notes` |
| Status (Playing, Finished, Stalled, Dropped) | `PATCH` with `labels_set` and `labels_unset` |
| Wishlist | `PATCH` with the label 5 in `labels_set` or `labels_unset` |
| Vote | `PATCH` with `vote` (10 to 100), or `null` to remove it |
| Custom labels | `PATCH` with `labels_set` and `labels_unset` |
| Remove the VN from the list | `DELETE /ulist/<id>`. Whether the panel offers it is a lot L10 question |

After a successful call, the local row is updated. Whether the local update uses the request values or a re-read of the entry (one `POST /ulist` request with a filter on the VN) is a lot L10 question.

## Read-only mode
A token without `listwrite` gives read-only mode (`SEC-5`): reading continues, all edit controls are disabled, and the Login screen explains why (lot L4). The same applies offline.

## Integration-test policy
- Integration tests of editing run in lot L10 only, never in continuous integration, with the token from `VNDB_TOKEN` (see [fixtures and tests](fixtures-and-tests.md)).
- The account is a test account. The test token has `listread` and `listwrite`, because editing is tested.
- Each test restores the state it found, deletes only the entries and labels it created, and never empties the account.
- Outside lot L10, no test writes to VNDB.

## Open points
To verify in lot L10, on the test account:
- The bounds and the format of `vote`: documented as an integer from 10 to 100; how the API answers `5` or `101` was not tested.
- The bounds of `notes` (the longest note seen on the test account has 40 characters). No limit is documented.
- The exact success status of `PATCH` and `DELETE`, and the format of an error body.
- Whether `labels_set` with an unknown id is rejected (the documentation says it is accepted).
- Whether the app enforces one status among Playing, Finished, Stalled and Dropped.
- Whether the panel offers removing a VN from the list.
- How the local row is updated after a success, and what happens on a failure after a partial change.
- Whether a successful `PATCH` changes `lastmod` as the incremental synchronisation expects ([sync](sync.md)).
